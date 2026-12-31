package com.alinawazcode.kunmit.data.github

import com.alinawazcode.kunmit.core.ChangedFile
import com.alinawazcode.kunmit.core.CommitFacts
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DeviceAuthorization(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val intervalSeconds: Long,
    val expiresAtMillis: Long,
)

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val accessExpiresAtMillis: Long,
    val refreshExpiresAtMillis: Long,
)

sealed interface DevicePollResult {
    data object Pending : DevicePollResult
    data class SlowDown(val intervalSeconds: Long) : DevicePollResult
    data class Authorized(val tokens: TokenResponse) : DevicePollResult
    data class Failed(val reason: String) : DevicePollResult
}

data class GitHubRepositoryInfo(val fullName: String, val pushedAtMillis: Long?, val private: Boolean)
data class GitHubCommitInfo(
    val sha: String,
    val repository: String,
    val branch: String,
    val message: String,
    val authorLogin: String?,
    val committerTimeMillis: Long?,
)

class GitHubApiException(val status: Int, val retryAfterSeconds: Long?, val reason: String) : Exception(reason)

/** A small HTTPS client for GitHub's device flow and read-only REST endpoints. */
class GitHubApi(private val clientId: String) {
    suspend fun startDeviceFlow(): DeviceAuthorization = withContext(Dispatchers.IO) {
        require(clientId.isNotBlank()) { "GitHub App client ID is not configured" }
        val json = postForm("https://github.com/login/device/code", mapOf("client_id" to clientId, "scope" to "offline_access"))
        DeviceAuthorization(
            json.getString("device_code"), json.getString("user_code"), json.getString("verification_uri"),
            json.optLong("interval", 5).coerceAtLeast(5),
            System.currentTimeMillis() + json.optLong("expires_in", 900) * 1_000,
        )
    }

    suspend fun pollDeviceFlow(code: DeviceAuthorization): DevicePollResult = withContext(Dispatchers.IO) {
        val json = postForm("https://github.com/login/oauth/access_token", mapOf(
            "client_id" to clientId,
            "device_code" to code.deviceCode,
            "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
        ))
        when (val error = json.optString("error")) {
            "" -> DevicePollResult.Authorized(parseTokens(json))
            "authorization_pending" -> DevicePollResult.Pending
            "slow_down" -> DevicePollResult.SlowDown(json.optLong("interval", code.intervalSeconds + 5))
            else -> DevicePollResult.Failed(error)
        }
    }

    suspend fun refresh(refreshToken: String): TokenResponse = withContext(Dispatchers.IO) {
        val json = postForm("https://github.com/login/oauth/access_token", mapOf(
            "client_id" to clientId,
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
        ))
        if (json.has("error")) throw GitHubApiException(401, null, json.optString("error"))
        parseTokens(json)
    }

    suspend fun userLogin(accessToken: String): String = withContext(Dispatchers.IO) {
        getObject("/user", accessToken).getString("login")
    }

    suspend fun repositories(accessToken: String): List<GitHubRepositoryInfo> = withContext(Dispatchers.IO) {
        val result = linkedMapOf<String, GitHubRepositoryInfo>()
        paged("/user/installations", accessToken, "installations").forEach { installation ->
            val id = installation.getLong("id")
            paged("/user/installations/$id/repositories", accessToken, "repositories").forEach { repo ->
                val fullName = repo.getString("full_name")
                result[fullName] = GitHubRepositoryInfo(
                    fullName, parseTime(repo.optString("pushed_at")), repo.optBoolean("private"),
                )
            }
        }
        result.values.toList()
    }

    suspend fun branches(repository: String, accessToken: String): List<String> = withContext(Dispatchers.IO) {
        paged("/repos/${repositoryPath(repository)}/branches", accessToken).map { it.getString("name") }
    }

    suspend fun commits(
        repository: String, branch: String, login: String, sinceIso: String, untilIso: String,
        accessToken: String,
    ): List<GitHubCommitInfo> = withContext(Dispatchers.IO) {
        val path = "/repos/${repositoryPath(repository)}/commits?sha=${encode(branch)}&author=${encode(login)}" +
            "&since=${encode(sinceIso)}&until=${encode(untilIso)}"
        paged(path, accessToken).map { json ->
            val commit = json.getJSONObject("commit")
            GitHubCommitInfo(
                sha = json.getString("sha"), repository = repository, branch = branch,
                message = commit.optString("message").lineSequence().firstOrNull().orEmpty(),
                authorLogin = json.optJSONObject("author")?.optString("login"),
                committerTimeMillis = parseTime(commit.optJSONObject("committer")?.optString("date")),
            )
        }
    }

    suspend fun commitDetails(repository: String, sha: String, accessToken: String): CommitFacts =
        withContext(Dispatchers.IO) {
            val base = "/repos/${repositoryPath(repository)}/commits/${encode(sha)}"
            val first = getObject("$base?per_page=100&page=1", accessToken)
            val files = mutableListOf<ChangedFile>()
            var page = 1
            var response = first
            while (page <= 3) {
                val fileArray = response.optJSONArray("files") ?: JSONArray()
                for (i in 0 until fileArray.length()) {
                    val file = fileArray.getJSONObject(i)
                    files += ChangedFile(
                        path = file.getString("filename"),
                        patch = if (file.has("patch")) file.optString("patch") else null,
                        additions = file.optInt("additions"), deletions = file.optInt("deletions"),
                        blobSha = file.optString("sha").takeIf { it.isNotBlank() },
                    )
                }
                if (fileArray.length() < 100) break
                if (page == 3) throw GitHubApiException(422, null, "Commit has too many files to assess safely")
                page++
                if (page <= 3) response = getObject("$base?per_page=100&page=$page", accessToken)
            }
            CommitFacts(
                sha = first.getString("sha"),
                authorLogin = first.optJSONObject("author")?.optString("login"),
                committerTimeMillis = parseTime(first.optJSONObject("commit")?.optJSONObject("committer")?.optString("date")),
                parentCount = first.optJSONArray("parents")?.length() ?: 0,
                files = files,
            )
        }

    private fun parseTokens(json: JSONObject): TokenResponse {
        val now = System.currentTimeMillis()
        return TokenResponse(
            accessToken = json.getString("access_token"),
            refreshToken = json.getString("refresh_token"),
            accessExpiresAtMillis = now + json.getLong("expires_in") * 1_000,
            refreshExpiresAtMillis = now + json.getLong("refresh_token_expires_in") * 1_000,
        )
    }

    private fun paged(path: String, token: String, arrayKey: String? = null): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        for (page in 1..50) {
            val separator = if ('?' in path) '&' else '?'
            val response = request("GET", "https://api.github.com$path${separator}per_page=100&page=$page", null, token)
            val json = if (arrayKey == null) JSONArray(response) else JSONObject(response).getJSONArray(arrayKey)
            for (i in 0 until json.length()) items += json.getJSONObject(i)
            if (json.length() < 100) break
            if (page == 50) throw GitHubApiException(422, null, "GitHub result is too large to sync completely")
        }
        return items
    }

    private fun getObject(path: String, token: String): JSONObject =
        JSONObject(request("GET", "https://api.github.com$path", null, token))

    private fun postForm(url: String, fields: Map<String, String>): JSONObject =
        JSONObject(request("POST", url, fields.entries.joinToString("&") { "${encode(it.key)}=${encode(it.value)}" }, null))

    private fun request(method: String, url: String, body: String?, token: String?): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 10_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", "Kunmit-Android")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val content = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val reason = runCatching { JSONObject(content).optString("message") }.getOrDefault("HTTP $status")
                throw GitHubApiException(status, connection.getHeaderField("Retry-After")?.toLongOrNull(), reason)
            }
            return content
        } finally {
            connection.disconnect()
        }
    }

    private fun repositoryPath(fullName: String): String = fullName.split('/').joinToString("/") { encode(it) }
    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun parseTime(value: String?): Long? = value?.takeIf { it.isNotBlank() }?.let {
        runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
    }
}
