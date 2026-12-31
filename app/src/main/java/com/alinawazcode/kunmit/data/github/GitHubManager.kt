package com.alinawazcode.kunmit.data.github

import android.content.Context
import com.alinawazcode.kunmit.BuildConfig
import com.alinawazcode.kunmit.core.CommitRejection
import com.alinawazcode.kunmit.data.local.DiscoveredCommitEntity
import com.alinawazcode.kunmit.data.local.KunmitDatabase
import com.alinawazcode.kunmit.data.local.KunmitRepository
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SyncReport(val repositoryCount: Int, val branchCount: Int, val commitCount: Int, val rewardedCount: Int)

class SignInRequired : Exception("GitHub sign-in is required")

class GitHubManager(
    context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val appContext = context.applicationContext
    private val api = GitHubApi(BuildConfig.GITHUB_CLIENT_ID)
    private val tokens = EncryptedSessionStore(appContext)
    private val local = KunmitRepository(KunmitDatabase.get(appContext), clock)
    private val settings = appContext.getSharedPreferences("github_sync", Context.MODE_PRIVATE)
    companion object { private val syncMutex = Mutex() }

    val configured: Boolean get() = BuildConfig.GITHUB_CLIENT_ID.isNotBlank()
    val installationUrl: String? get() = BuildConfig.GITHUB_APP_SLUG.takeIf { it.isNotBlank() }
        ?.let { "https://github.com/apps/$it/installations/new" }
    val discoveredCommits get() = local.discoveredCommits
    val lastSyncMillis: Long? get() = settings.getLong("last_sync", 0).takeIf { it > 0 }

    suspend fun currentLogin(): String? = withContext(Dispatchers.IO) { tokens.read()?.login }

    suspend fun startSignIn(): DeviceAuthorization = api.startDeviceFlow()

    suspend fun pollSignIn(code: DeviceAuthorization): DevicePollResult = api.pollDeviceFlow(code)

    suspend fun completeSignIn(response: TokenResponse): String = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val login = api.userLogin(response.accessToken)
            tokens.save(GitHubSession(login, response.accessToken, response.refreshToken,
                response.accessExpiresAtMillis, response.refreshExpiresAtMillis))
            GitHubSyncWorker.schedule(appContext)
            login
        }
    }

    suspend fun signOut() = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            tokens.clear()
            GitHubSyncWorker.cancel(appContext)
            local.clearDiscovered()
            settings.edit().remove("last_sync").apply()
        }
    }

    suspend fun sync(): SyncReport = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val session = authorizedSession()
            val localDay = LocalDate.now(clock)
            val start = localDay.atStartOfDay(clock.zone).toInstant()
            val end = localDay.plusDays(1).atStartOfDay(clock.zone).toInstant()
            val since = DateTimeFormatter.ISO_INSTANT.format(start)
            val until = DateTimeFormatter.ISO_INSTANT.format(end)
            try {
                val repositories = api.repositories(session.accessToken)
                val candidates = linkedMapOf<String, GitHubCommitInfo>()
                var branchCount = 0
                for (repository in repositories) {
                    if (repository.pushedAtMillis != null && repository.pushedAtMillis < start.toEpochMilli()) continue
                    for (branch in api.branches(repository.fullName, session.accessToken)) {
                        branchCount++
                        for (commit in api.commits(repository.fullName, branch, session.login,
                                since, until, session.accessToken)) {
                            candidates.putIfAbsent(commit.sha, commit)
                        }
                    }
                }
                var rewarded = 0
                for (summary in candidates.values) {
                    val facts = api.commitDetails(summary.repository, summary.sha, session.accessToken)
                    val decision = local.assessAndAward(facts, session.login, summary.repository)
                    if (decision.secondsAwarded > 0) rewarded++
                    val status = when (decision.assessment.rejection) {
                        null -> if (decision.secondsAwarded > 0) "Rewarded" else "Daily cap reached"
                        CommitRejection.SHA_ALREADY_REWARDED -> "Rewarded earlier"
                        CommitRejection.CHANGE_ALREADY_REWARDED -> "Duplicate change"
                        CommitRejection.WRONG_AUTHOR -> "Different author"
                        CommitRejection.WRONG_DAY -> "Different day"
                        CommitRejection.MERGE_OR_ROOT -> "Merge or root commit"
                        CommitRejection.TOO_SMALL -> "Fewer than 3 changed lines"
                    }
                    local.saveDiscovered(DiscoveredCommitEntity(
                        sha = summary.sha, repository = summary.repository, branch = summary.branch,
                        message = summary.message, authorLogin = summary.authorLogin,
                        committerTimeMillis = summary.committerTimeMillis,
                        rewardStatus = status, observedAt = clock.millis(),
                    ))
                }
                local.deleteOldDiscovered(clock.millis() - 30L * 86_400_000L)
                settings.edit().putLong("last_sync", clock.millis()).apply()
                SyncReport(repositories.size, branchCount, candidates.size, rewarded)
            } catch (error: GitHubApiException) {
                if (error.status == 401) tokens.clear()
                throw error
            }
        }
    }

    private suspend fun authorizedSession(): GitHubSession {
        val session = tokens.read() ?: throw SignInRequired()
        if (session.accessExpiresAt > clock.millis() + 60_000) return session
        if (session.refreshExpiresAt <= clock.millis()) {
            tokens.clear()
            throw SignInRequired()
        }
        val refreshed = try { api.refresh(session.refreshToken) }
        catch (error: GitHubApiException) {
            if (error.status == 401) tokens.clear()
            throw error
        }
        return session.copy(
            accessToken = refreshed.accessToken, refreshToken = refreshed.refreshToken,
            accessExpiresAt = refreshed.accessExpiresAtMillis,
            refreshExpiresAt = refreshed.refreshExpiresAtMillis,
        ).also(tokens::save)
    }
}
