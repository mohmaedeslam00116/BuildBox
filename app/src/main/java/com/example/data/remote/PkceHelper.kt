package com.example.data.remote

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Generates cryptographic OAuth state and PKCE S256 verifier/challenge pairs
 * for public native Android OAuth flows.
 */
object PkceHelper {
    private val secureRandom = SecureRandom()

    data class PkceSession(
        val state: String,
        val codeVerifier: String,
        val codeChallenge: String
    )

    fun createSession(): PkceSession {
        val state = randomUrlSafeString(24)
        val verifier = randomUrlSafeString(48)
        val challenge = sha256Base64Url(verifier)
        return PkceSession(
            state = state,
            codeVerifier = verifier,
            codeChallenge = challenge
        )
    }

    fun sha256Base64Url(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    private fun randomUrlSafeString(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
