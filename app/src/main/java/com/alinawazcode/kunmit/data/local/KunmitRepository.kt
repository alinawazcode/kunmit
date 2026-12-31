package com.alinawazcode.kunmit.data.local

import androidx.room.withTransaction
import com.alinawazcode.kunmit.core.DayLedger
import com.alinawazcode.kunmit.core.CommitAssessment
import com.alinawazcode.kunmit.core.CommitEligibility
import com.alinawazcode.kunmit.core.CommitFacts
import com.alinawazcode.kunmit.core.LedgerRules
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KunmitRepository(
    private val database: KunmitDatabase,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val dao = database.dao()

    val blockedApps: Flow<List<BlockedAppEntity>> = dao.observeBlockedApps()
    val discoveredCommits: Flow<List<DiscoveredCommitEntity>> = dao.observeDiscoveredCommits()

    fun observeDay(day: LocalDate): Flow<DayLedger> =
        dao.observeDay(day.toString()).map { it?.toModel() ?: DayLedger(day) }

    suspend fun blockedPackages(): Set<String> = dao.blockedApps().map { it.packageName }.toSet()

    suspend fun addBlockedApp(packageName: String, label: String) {
        dao.saveBlockedApp(BlockedAppEntity(packageName, label))
    }

    suspend fun removeBlockedApp(packageName: String) {
        dao.deleteBlockedApp(packageName)
    }

    suspend fun awardDebugCommit(): DayLedger {
        check(com.alinawazcode.kunmit.BuildConfig.DEBUG)
        val id = "debug-${UUID.randomUUID()}"
        return awardCommit(id, id, "debug")
    }

    suspend fun awardCommit(sha: String, fingerprint: String, repo: String): DayLedger =
        database.withTransaction {
            val current = currentDay()
            val inserted = dao.insertReward(
                RewardedCommitEntity(
                    sha = sha,
                    fingerprint = fingerprint,
                    repo = repo,
                    rewardedAt = clock.millis(),
                    day = current.day.toString(),
                )
            )
            val updated = if (inserted != -1L) LedgerRules.awardCommit(current) else current
            dao.updateDay(updated.toEntity())
            updated
        }

    suspend fun assessAndAward(commit: CommitFacts, signedInLogin: String, repo: String): AwardDecision =
        database.withTransaction {
            val current = currentDay()
            val initial = CommitEligibility.assess(commit, signedInLogin, clock)
            val shaRewarded = dao.hasRewardSha(commit.sha)
            val changeRewarded = dao.hasRewardFingerprint(current.day.toString(), initial.fingerprint)
            val assessment = CommitEligibility.assess(
                commit, signedInLogin, clock,
                rewardedShas = if (shaRewarded) setOf(commit.sha) else emptySet(),
                rewardedFingerprintsToday = if (changeRewarded) setOf(initial.fingerprint) else emptySet(),
            )
            var secondsAwarded = 0
            if (assessment.eligible) {
                val inserted = dao.insertReward(RewardedCommitEntity(
                    sha = commit.sha, fingerprint = assessment.fingerprint, repo = repo,
                    rewardedAt = clock.millis(), day = current.day.toString(),
                ))
                if (inserted != -1L) {
                    val updated = LedgerRules.awardCommit(current)
                    secondsAwarded = updated.earnedSeconds - current.earnedSeconds
                    dao.updateDay(updated.toEntity())
                }
            }
            AwardDecision(assessment, secondsAwarded)
        }

    suspend fun saveDiscovered(commit: DiscoveredCommitEntity) {
        dao.saveDiscoveredCommit(commit)
    }

    suspend fun deleteOldDiscovered(beforeMillis: Long) {
        dao.deleteOldDiscoveredCommits(beforeMillis)
    }

    suspend fun clearDiscovered() {
        dao.clearDiscoveredCommits()
    }

    suspend fun useEmergency(): DayLedger = database.withTransaction {
        val updated = LedgerRules.activateEmergency(currentDay())
        dao.updateDay(updated.toEntity())
        updated
    }

    suspend fun spendMillis(elapsedMillis: Long): DayLedger = database.withTransaction {
        val updated = LedgerRules.spendMillis(currentDay(), elapsedMillis)
        dao.updateDay(updated.toEntity())
        updated
    }

    suspend fun today(): DayLedger = database.withTransaction { currentDay() }

    private suspend fun currentDay(): DayLedger {
        val date = LocalDate.now(clock)
        val existing = dao.day(date.toString())
        if (existing != null) return existing.toModel()
        val created = LedgerRules.forToday(null, clock)
        dao.insertDay(created.toEntity())
        return created
    }
}

data class AwardDecision(val assessment: CommitAssessment, val secondsAwarded: Int)

private fun DayLedgerEntity.toModel() = DayLedger(
    day = LocalDate.parse(day),
    earnedSeconds = earnedSeconds,
    usedSeconds = usedSeconds,
    emergencyUsed = emergencyUsed,
    emergencyRemainingSeconds = emergencyRemainingSeconds,
    pendingMillis = pendingMillis,
)

private fun DayLedger.toEntity() = DayLedgerEntity(
    day = day.toString(),
    earnedSeconds = earnedSeconds,
    usedSeconds = usedSeconds,
    emergencyUsed = emergencyUsed,
    emergencyRemainingSeconds = emergencyRemainingSeconds,
    pendingMillis = pendingMillis,
)
