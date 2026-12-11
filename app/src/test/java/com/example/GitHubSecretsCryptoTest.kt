package com.example

import com.example.data.keystore.GitHubSecretsCrypto
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.util.encoders.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.SecureRandom

class GitHubSecretsCryptoTest {

    @Test
    fun sealAndOpenRoundTrip_matchesExpectedSealedBoxLengthAndPlaintext() {
        val recipientSk = X25519PrivateKeyParameters(SecureRandom())
        val recipientPkBase64 = Base64.toBase64String(recipientSk.generatePublicKey().encoded)
        val secretPayload = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCtest-keystore-base64".toByteArray(Charsets.UTF_8)

        val sealedBase64 = GitHubSecretsCrypto.seal(secretPayload, recipientPkBase64)
        val sealedBytes = Base64.decode(sealedBase64)

        // LibSodium sealed box overhead is 32 (ephemeral pk) + 16 (Poly1305 MAC) = 48 bytes
        assertEquals(secretPayload.size + 48, sealedBytes.size)

        val decrypted = GitHubSecretsCrypto.openForVerification(sealedBase64, recipientSk.encoded)
        assertArrayEquals(secretPayload, decrypted)
    }

    @Test(expected = IllegalArgumentException::class)
    fun seal_rejectsInvalidPublicKeyLength() {
        val shortKeyBase64 = Base64.toBase64String(ByteArray(16))
        GitHubSecretsCrypto.seal("hello".toByteArray(), shortKeyBase64)
    }
}
