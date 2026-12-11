package com.anox.ai.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiKeyMaskingTest {

    @Test
    fun `null and blank keys mask to empty`() {
        assertEquals("", ApiKeyMasking.mask(null))
        assertEquals("", ApiKeyMasking.mask(""))
        assertEquals("", ApiKeyMasking.mask("   "))
    }

    @Test
    fun `short keys are fully masked`() {
        val masked = ApiKeyMasking.mask("short123")
        assertEquals(8, masked.length)
        assertEquals("•".repeat(8), masked)
        assertEquals("•••", ApiKeyMasking.mask("abc"))
    }

    @Test
    fun `long keys keep only the last four characters`() {
        val masked = ApiKeyMasking.mask("arena_abcdefghijklmnopqrstuvwxyz1234")
        assertEquals("••••••••1234", masked)
        assertEquals(false, masked.contains("arena"))
    }

    @Test
    fun `fingerprint is stable and non-reversible`() {
        val a = ApiKeyMasking.fingerprint("key-one")
        val b = ApiKeyMasking.fingerprint("key-one")
        assertEquals(a, b)
        assertNull(ApiKeyMasking.fingerprint(null))
        assertNotEquals(ApiKeyMasking.fingerprint("key-one"), ApiKeyMasking.fingerprint("key-two"))
    }
}
