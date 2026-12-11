package com.example.data.keystore

import org.bouncycastle.crypto.digests.Blake2bDigest
import org.bouncycastle.crypto.engines.XSalsa20Engine
import org.bouncycastle.crypto.macs.Poly1305
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.crypto.params.ParametersWithIV
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PublicKeyParameters
import org.bouncycastle.util.encoders.Base64
import java.security.SecureRandom

/**
 * LibSodium `crypto_box_seal` implementation using pure-Java BouncyCastle primitives.
 * Produces sealed boxes compatible with GitHub Actions Secrets API (`PUT /repos/{owner}/{repo}/actions/secrets/{name}`).
 *
 * Format: `ephemeral_pk (32 bytes) || poly1305_tag (16 bytes) || ciphertext (N bytes)`, Base64-encoded.
 */
object GitHubSecretsCrypto {

    private const val KEY_BYTES = 32
    private const val NONCE_BYTES = 24
    private const val MAC_BYTES = 16

    fun seal(
        plaintext: ByteArray,
        recipientPublicKeyBase64: String,
        secureRandom: SecureRandom = SecureRandom()
    ): String {
        val recipientPkBytes = Base64.decode(recipientPublicKeyBase64.trim())
        require(recipientPkBytes.size == KEY_BYTES) {
            "Invalid GitHub Actions public key length: expected $KEY_BYTES bytes, got ${recipientPkBytes.size}"
        }
        val recipientPk = X25519PublicKeyParameters(recipientPkBytes, 0)

        // 1. Ephemeral X25519 keypair
        val ephemeralSk = X25519PrivateKeyParameters(secureRandom)
        val ephemeralPkBytes = ephemeralSk.generatePublicKey().encoded

        // 2. Nonce = BLAKE2b-24(ephemeral_pk || recipient_pk)
        val nonce = computeSealNonce(ephemeralPkBytes, recipientPkBytes)

        // 3. Shared key = crypto_box_beforenm = HSalsa20(X25519(ephemeral_sk, recipient_pk), 0^16)
        val sharedSecret = ByteArray(KEY_BYTES)
        ephemeralSk.generateSecret(recipientPk, sharedSecret, 0)
        val boxKey = hsalsa20ZeroNonce(sharedSecret)

        // 4. crypto_secretbox_xsalsa20poly1305(plaintext, nonce, boxKey)
        val xsalsa20 = XSalsa20Engine()
        xsalsa20.init(true, ParametersWithIV(KeyParameter(boxKey), nonce))

        val polyKey = ByteArray(KEY_BYTES)
        xsalsa20.processBytes(ByteArray(KEY_BYTES), 0, KEY_BYTES, polyKey, 0)

        val ciphertext = ByteArray(plaintext.size)
        if (plaintext.isNotEmpty()) {
            xsalsa20.processBytes(plaintext, 0, plaintext.size, ciphertext, 0)
        }

        val poly1305 = Poly1305()
        poly1305.init(KeyParameter(polyKey))
        if (ciphertext.isNotEmpty()) {
            poly1305.update(ciphertext, 0, ciphertext.size)
        }
        val tag = ByteArray(MAC_BYTES)
        poly1305.doFinal(tag, 0)

        // Wipe sensitive ephemeral buffers
        sharedSecret.fill(0)
        boxKey.fill(0)
        polyKey.fill(0)

        val sealed = ByteArray(KEY_BYTES + MAC_BYTES + ciphertext.size)
        System.arraycopy(ephemeralPkBytes, 0, sealed, 0, KEY_BYTES)
        System.arraycopy(tag, 0, sealed, KEY_BYTES, MAC_BYTES)
        System.arraycopy(ciphertext, 0, sealed, KEY_BYTES + MAC_BYTES, ciphertext.size)

        return Base64.toBase64String(sealed)
    }

    /**
     * Opens a sealed box given the recipient's X25519 private key (used for unit-test verification).
     */
    internal fun openForVerification(
        sealedBase64: String,
        recipientPrivateKeyBytes: ByteArray
    ): ByteArray {
        require(recipientPrivateKeyBytes.size == KEY_BYTES) {
            "Invalid private key length: ${recipientPrivateKeyBytes.size}"
        }
        val sealed = Base64.decode(sealedBase64.trim())
        require(sealed.size >= KEY_BYTES + MAC_BYTES) {
            "Sealed box too short: ${sealed.size}"
        }

        val ephemeralPkBytes = sealed.copyOfRange(0, KEY_BYTES)
        val tag = sealed.copyOfRange(KEY_BYTES, KEY_BYTES + MAC_BYTES)
        val ciphertext = sealed.copyOfRange(KEY_BYTES + MAC_BYTES, sealed.size)

        val recipientSk = X25519PrivateKeyParameters(recipientPrivateKeyBytes, 0)
        val recipientPkBytes = recipientSk.generatePublicKey().encoded
        val ephemeralPk = X25519PublicKeyParameters(ephemeralPkBytes, 0)

        val nonce = computeSealNonce(ephemeralPkBytes, recipientPkBytes)
        val sharedSecret = ByteArray(KEY_BYTES)
        recipientSk.generateSecret(ephemeralPk, sharedSecret, 0)
        val boxKey = hsalsa20ZeroNonce(sharedSecret)

        val xsalsa20 = XSalsa20Engine()
        xsalsa20.init(false, ParametersWithIV(KeyParameter(boxKey), nonce))

        val polyKey = ByteArray(KEY_BYTES)
        xsalsa20.processBytes(ByteArray(KEY_BYTES), 0, KEY_BYTES, polyKey, 0)

        val poly1305 = Poly1305()
        poly1305.init(KeyParameter(polyKey))
        if (ciphertext.isNotEmpty()) {
            poly1305.update(ciphertext, 0, ciphertext.size)
        }
        val computedTag = ByteArray(MAC_BYTES)
        poly1305.doFinal(computedTag, 0)
        require(computedTag.contentEquals(tag)) { "Poly1305 MAC verification failed" }

        val plaintext = ByteArray(ciphertext.size)
        if (ciphertext.isNotEmpty()) {
            xsalsa20.processBytes(ciphertext, 0, ciphertext.size, plaintext, 0)
        }
        return plaintext
    }

    private fun computeSealNonce(ephemeralPk: ByteArray, recipientPk: ByteArray): ByteArray {
        val blake2b = Blake2bDigest(NONCE_BYTES * 8)
        blake2b.update(ephemeralPk, 0, ephemeralPk.size)
        blake2b.update(recipientPk, 0, recipientPk.size)
        return ByteArray(NONCE_BYTES).also { blake2b.doFinal(it, 0) }
    }

    private fun hsalsa20ZeroNonce(key: ByteArray): ByteArray {
        val x = IntArray(16)
        x[0] = 0x61707865
        x[1] = loadLe32(key, 0)
        x[2] = loadLe32(key, 4)
        x[3] = loadLe32(key, 8)
        x[4] = loadLe32(key, 12)
        x[5] = 0x3320646e
        x[6] = 0
        x[7] = 0
        x[8] = 0
        x[9] = 0
        x[10] = 0x79622d32
        x[11] = loadLe32(key, 16)
        x[12] = loadLe32(key, 20)
        x[13] = loadLe32(key, 24)
        x[14] = loadLe32(key, 28)
        x[15] = 0x6b206574

        for (i in 0 until 10) {
            // Column rounds
            x[4] = x[4] xor rotl(x[0] + x[12], 7)
            x[8] = x[8] xor rotl(x[4] + x[0], 9)
            x[12] = x[12] xor rotl(x[8] + x[4], 13)
            x[0] = x[0] xor rotl(x[12] + x[8], 18)

            x[9] = x[9] xor rotl(x[5] + x[1], 7)
            x[13] = x[13] xor rotl(x[9] + x[5], 9)
            x[1] = x[1] xor rotl(x[13] + x[9], 13)
            x[5] = x[5] xor rotl(x[1] + x[13], 18)

            x[14] = x[14] xor rotl(x[10] + x[6], 7)
            x[2] = x[2] xor rotl(x[14] + x[10], 9)
            x[6] = x[6] xor rotl(x[2] + x[14], 13)
            x[10] = x[10] xor rotl(x[6] + x[2], 18)

            x[3] = x[3] xor rotl(x[15] + x[11], 7)
            x[7] = x[7] xor rotl(x[3] + x[15], 9)
            x[11] = x[11] xor rotl(x[7] + x[3], 13)
            x[15] = x[15] xor rotl(x[11] + x[7], 18)

            // Row rounds
            x[1] = x[1] xor rotl(x[0] + x[3], 7)
            x[2] = x[2] xor rotl(x[1] + x[0], 9)
            x[3] = x[3] xor rotl(x[2] + x[1], 13)
            x[0] = x[0] xor rotl(x[3] + x[2], 18)

            x[6] = x[6] xor rotl(x[5] + x[4], 7)
            x[7] = x[7] xor rotl(x[6] + x[5], 9)
            x[4] = x[4] xor rotl(x[7] + x[6], 13)
            x[5] = x[5] xor rotl(x[4] + x[7], 18)

            x[11] = x[11] xor rotl(x[10] + x[9], 7)
            x[8] = x[8] xor rotl(x[11] + x[10], 9)
            x[9] = x[9] xor rotl(x[8] + x[11], 13)
            x[10] = x[10] xor rotl(x[9] + x[8], 18)

            x[12] = x[12] xor rotl(x[15] + x[14], 7)
            x[13] = x[13] xor rotl(x[12] + x[15], 9)
            x[14] = x[14] xor rotl(x[13] + x[12], 13)
            x[15] = x[15] xor rotl(x[14] + x[13], 18)
        }

        val out = ByteArray(32)
        storeLe32(x[0], out, 0)
        storeLe32(x[5], out, 4)
        storeLe32(x[10], out, 8)
        storeLe32(x[15], out, 12)
        storeLe32(x[6], out, 16)
        storeLe32(x[7], out, 20)
        storeLe32(x[8], out, 24)
        storeLe32(x[9], out, 28)
        return out
    }

    private fun rotl(value: Int, shift: Int): Int = (value shl shift) or (value ushr (32 - shift))

    private fun loadLe32(src: ByteArray, offset: Int): Int {
        return (src[offset].toInt() and 0xFF) or
            ((src[offset + 1].toInt() and 0xFF) shl 8) or
            ((src[offset + 2].toInt() and 0xFF) shl 16) or
            ((src[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun storeLe32(value: Int, dst: ByteArray, offset: Int) {
        dst[offset] = (value and 0xFF).toByte()
        dst[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        dst[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        dst[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
