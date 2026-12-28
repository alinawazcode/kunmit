package com.alinawazcode.kunmit.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingPolicyTest {
    @Test fun selectedForegroundAppIsBlocked() {
        assertTrue(BlockingPolicy.shouldBlock(setOf("social.app", "other.social"), "social.app", 0, true, true))
    }

    @Test fun earnedTimeAndOtherAppsStayAvailable() {
        assertFalse(BlockingPolicy.shouldBlock(setOf("social.app"), "social.app", 600, true, true))
        assertFalse(BlockingPolicy.shouldBlock(setOf("social.app"), "launcher", 0, true, true))
        assertFalse(BlockingPolicy.shouldBlock(setOf("social.app"), "social.app", 0, true, false))
        assertFalse(BlockingPolicy.shouldBlock(setOf("social.app"), "social.app", 0, false, true))
        assertFalse(BlockingPolicy.shouldBlock(emptySet(), "social.app", 0, true, true))
    }
}
