package com.alinawazcode.kunmit.core

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommitEligibilityTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneId.of("Asia/Karachi"))
    private val patch = "@@ -1,2 +1,3 @@\n-old line\n+new line\n+another line\n+   \n"
    private fun commit(
        sha: String = "abc123",
        author: String? = "ali",
        time: String = "2026-12-28T10:00:00Z",
        parents: Int = 1,
        files: List<ChangedFile> = listOf(ChangedFile("app.kt", patch, 2, 1, "blob")),
    ) = CommitFacts(sha, author, Instant.parse(time).toEpochMilli(), parents, files)

    @Test fun threeNonBlankChangedLinesQualify() {
        val result = CommitEligibility.assess(commit(), "ali", clock)
        assertTrue(result.eligible)
        assertEquals(3, result.changedLines)
    }

    @Test fun blankLinesDoNotCount() {
        val tiny = commit(files = listOf(ChangedFile("app.kt", "@@ -1 +1 @@\n-old\n+new\n+   ", 2, 1, null)))
        assertEquals(CommitRejection.TOO_SMALL, CommitEligibility.assess(tiny, "ali", clock).rejection)
    }

    @Test fun authorLocalDayAndMergeRulesApply() {
        assertEquals(CommitRejection.WRONG_AUTHOR, CommitEligibility.assess(commit(author = "other"), "ali", clock).rejection)
        assertEquals(CommitRejection.WRONG_DAY, CommitEligibility.assess(commit(time = "2026-12-27T10:00:00Z"), "ali", clock).rejection)
        assertEquals(CommitRejection.MERGE_OR_ROOT, CommitEligibility.assess(commit(parents = 2), "ali", clock).rejection)
    }

    @Test fun sameChangesAfterRebaseDoNotPayTwice() {
        val first = CommitEligibility.assess(commit(), "ali", clock)
        val rebased = CommitEligibility.assess(commit(sha = "new-sha"), "ali", clock,
            rewardedFingerprintsToday = setOf(first.fingerprint))
        assertEquals(CommitRejection.CHANGE_ALREADY_REWARDED, rebased.rejection)
        assertFalse(rebased.eligible)
        assertEquals(CommitRejection.SHA_ALREADY_REWARDED,
            CommitEligibility.assess(commit(), "ali", clock, rewardedShas = setOf("abc123")).rejection)
    }

    @Test fun missingPatchUsesReportedLineCount() {
        val binary = commit(files = listOf(ChangedFile("diagram.png", null, 4, 0, "blob-hash")))
        assertTrue(CommitEligibility.assess(binary, "ali", clock).eligible)
    }
}
