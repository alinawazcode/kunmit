package com.alinawazcode.kunmit.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingPolicyTest {
    @Test fun selectedForegroundAppIsBlocked() {
        assertTrue(BlockingPolicy.shouldBlock("social.app", "social.app", true, true))
    }

    @Test fun otherAppsAndMissingPermissionsAreNotBlocked() {
        assertFalse(BlockingPolicy.shouldBlock("social.app", "launcher", true, true))
        assertFalse(BlockingPolicy.shouldBlock("social.app", "social.app", true, false))
        assertFalse(BlockingPolicy.shouldBlock("social.app", "social.app", false, true))
        assertFalse(BlockingPolicy.shouldBlock(null, "social.app", true, true))
    }
}
