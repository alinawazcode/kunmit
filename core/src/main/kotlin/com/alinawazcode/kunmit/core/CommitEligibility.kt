package com.alinawazcode.kunmit.core

import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

data class ChangedFile(
    val path: String,
    val patch: String?,
    val additions: Int,
    val deletions: Int,
    val blobSha: String?,
)

data class CommitFacts(
    val sha: String,
    val authorLogin: String?,
    val committerTimeMillis: Long?,
    val parentCount: Int,
    val files: List<ChangedFile>,
)

enum class CommitRejection {
    WRONG_AUTHOR, WRONG_DAY, MERGE_OR_ROOT, TOO_SMALL, SHA_ALREADY_REWARDED, CHANGE_ALREADY_REWARDED,
}

data class CommitAssessment(
    val fingerprint: String,
    val changedLines: Int,
    val rejection: CommitRejection?,
) {
    val eligible: Boolean get() = rejection == null
}

object CommitEligibility {
    fun assess(
        commit: CommitFacts,
        signedInLogin: String,
        clock: Clock,
        rewardedShas: Set<String> = emptySet(),
        rewardedFingerprintsToday: Set<String> = emptySet(),
    ): CommitAssessment {
        val (changedLines, fingerprint) = changeSignature(commit.files)
        val commitDay = commit.committerTimeMillis?.let {
            Instant.ofEpochMilli(it).atZone(clock.zone).toLocalDate()
        }
        val rejection = when {
            !commit.authorLogin.equals(signedInLogin, ignoreCase = true) -> CommitRejection.WRONG_AUTHOR
            commitDay != LocalDate.now(clock) -> CommitRejection.WRONG_DAY
            commit.parentCount != 1 -> CommitRejection.MERGE_OR_ROOT
            changedLines < 3 -> CommitRejection.TOO_SMALL
            commit.sha in rewardedShas -> CommitRejection.SHA_ALREADY_REWARDED
            fingerprint in rewardedFingerprintsToday -> CommitRejection.CHANGE_ALREADY_REWARDED
            else -> null
        }
        return CommitAssessment(fingerprint, changedLines, rejection)
    }

    private fun changeSignature(files: List<ChangedFile>): Pair<Int, String> {
        var changed = 0
        val parts = mutableListOf<String>()
        files.forEach { file ->
            val patch = file.patch
            if (patch == null) {
                // GitHub can omit patches for binary or very large files. Its line counts are the fallback.
                changed += (file.additions + file.deletions).coerceAtLeast(0)
                parts += "missing:${file.path}:${file.blobSha.orEmpty()}:${file.additions}:${file.deletions}"
            } else {
                patch.lineSequence().forEach { line ->
                    if ((line.startsWith('+') && !line.startsWith("+++")) ||
                        (line.startsWith('-') && !line.startsWith("---"))
                    ) {
                        val body = line.substring(1)
                        if (body.isNotBlank()) {
                            changed++
                            parts += line.first() + body
                        }
                    }
                }
            }
        }
        val canonical = parts.sorted().joinToString("\n")
        val bytes = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        val fingerprint = bytes.joinToString("") { "%02x".format(it) }
        return changed to fingerprint
    }
}
