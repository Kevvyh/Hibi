package com.kevvyh.hibi.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumbersTest {
    @Test fun acceptsNormalNumbers() {
        assertEquals(5.5, "5.5".toFiniteDoubleOrNull()!!, 0.0)
        assertEquals(0.0, "0".toFiniteDoubleOrNull()!!, 0.0)
    }

    @Test fun rejectsNonFiniteAndGarbage() {
        assertNull("NaN".toFiniteDoubleOrNull())
        assertNull("Infinity".toFiniteDoubleOrNull())
        assertNull("-Infinity".toFiniteDoubleOrNull())
        assertNull("1e999".toFiniteDoubleOrNull())
        assertNull("abc".toFiniteDoubleOrNull())
        assertNull("".toFiniteDoubleOrNull())
    }
}
