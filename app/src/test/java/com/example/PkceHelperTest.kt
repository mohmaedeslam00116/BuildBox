package com.example

import com.example.data.remote.PkceHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PkceHelperTest {

    @Test
    fun `creates unique sessions with valid S256 challenge`() {
        val s1 = PkceHelper.createSession()
        val s2 = PkceHelper.createSession()

        assertNotEquals(s1.state, s2.state)
        assertNotEquals(s1.codeVerifier, s2.codeVerifier)
        assertTrue(s1.codeVerifier.length >= 43)
        assertEquals(PkceHelper.sha256Base64Url(s1.codeVerifier), s1.codeChallenge)
    }
}
