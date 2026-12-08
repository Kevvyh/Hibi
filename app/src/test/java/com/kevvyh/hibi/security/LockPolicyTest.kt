package com.kevvyh.hibi.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPolicyTest {
    @Test fun neverLocksWhenDisabledOrFirstStart() {
        assertFalse(LockPolicy.shouldLock(false, 0, 1_000, 9_000))
        assertFalse(LockPolicy.shouldLock(true, 60, null, 9_000))
    }

    @Test fun immediateTimeoutAlwaysLocks() {
        assertTrue(LockPolicy.shouldLock(true, 0, 1_000, 1_001))
    }

    @Test fun locksOnlyAfterTimeout() {
        assertFalse(LockPolicy.shouldLock(true, 60, 10_000, 69_999))
        assertTrue(LockPolicy.shouldLock(true, 60, 10_000, 70_000))
    }

    @Test fun clockGoingBackwardsLocks() {
        assertTrue(LockPolicy.shouldLock(true, 300, 50_000, 1_000))
    }

    @Test fun sanitizesUnknownTimeouts() {
        assertEquals(LockPolicy.DEFAULT_TIMEOUT_SECONDS, LockPolicy.sanitizeTimeout(7))
        assertEquals(300, LockPolicy.sanitizeTimeout(300))
    }
}
