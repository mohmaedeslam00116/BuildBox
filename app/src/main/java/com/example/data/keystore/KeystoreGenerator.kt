package com.example.data.keystore

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class GeneratedKeystoreResult(
    val filePath: String,
    val sha256Fingerprint: String,
    val createdLabel: String
)

object KeystoreGenerator {
    private val secureRandom = SecureRandom()
    private const val PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#%^&*-_=+"

    fun generateStrongPassword(length: Int = 24): String {
        val len = length.coerceAtLeast(16)
        val sb = StringBuilder(len)
        repeat(len) {
            sb.append(PASSWORD_CHARS[secureRandom.nextInt(PASSWORD_CHARS.length)])
        }
        return sb.toString()
    }

    fun generatePkcs12Keystore(
        context: Context,
        fileName: String,
        alias: String,
        password: String,
        validityYears: Int
    ): GeneratedKeystoreResult {
        require(password.length >= 6) {
            "كلمة مرور مفتاح التوقيع يجب أن تكون 6 أحرف على الأقل."
        }
        val dir = File(context.filesDir, "keystores").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val outFile = File(dir, safeName)

        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048, secureRandom)
        val keyPair = keyPairGenerator.generateKeyPair()

        val cert = createSelfSignedCertificate(keyPair, alias, validityYears.coerceIn(1, 50))
        val keyStore = KeyStore.getInstance("PKCS12")
        keyStore.load(null, null)
        val passChars = password.toCharArray()
        keyStore.setKeyEntry(alias.ifBlank { "upload" }, keyPair.private, passChars, arrayOf(cert))

        FileOutputStream(outFile).use { fos ->
            keyStore.store(fos, passChars)
        }

        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        val fingerprint = digest.joinToString(":") { "%02X".format(it) }
        val createdLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())

        return GeneratedKeystoreResult(
            filePath = outFile.absolutePath,
            sha256Fingerprint = fingerprint,
            createdLabel = createdLabel
        )
    }

    fun createSelfSignedCertificate(
        keyPair: KeyPair,
        cn: String,
        validityYears: Int
    ): X509Certificate {
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 60_000L)
        val notAfter = Date(now + validityYears * 365L * 24L * 60L * 60L * 1000L)

        val serial = BigInteger(64, secureRandom).abs().let {
            if (it == BigInteger.ZERO) BigInteger.ONE else it
        }

        val sigAlgId = derSequence(
            derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11)), // sha256WithRSAEncryption
            byteArrayOf(0x05, 0x00) // NULL
        )

        val subjectDn = derSequence(
            derSet(
                derSequence(
                    derOid(intArrayOf(2, 5, 4, 3)), // commonName
                    derUtf8String(cn.ifBlank { "upload" })
                )
            )
        )

        val validity = derSequence(
            derTime(notBefore),
            derTime(notAfter)
        )

        val tbsCertificate = derSequence(
            derExplicitTag(0, derInteger(BigInteger.valueOf(2))), // v3
            derInteger(serial),
            sigAlgId,
            subjectDn, // issuer
            validity,
            subjectDn, // subject
            keyPair.public.encoded // SubjectPublicKeyInfo already DER encoded
        )

        val signature = signSha256Rsa(keyPair.private, tbsCertificate)
        val certBytes = derSequence(
            tbsCertificate,
            sigAlgId,
            derBitString(signature)
        )

        val cf = CertificateFactory.getInstance("X.509")
        return cf.generateCertificate(certBytes.inputStream()) as X509Certificate
    }

    private fun signSha256Rsa(privateKey: PrivateKey, data: ByteArray): ByteArray {
        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(privateKey)
        sig.update(data)
        return sig.sign()
    }

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            else -> {
                out.write(0x82)
                out.write((len shr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun derSequence(vararg items: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        items.forEach { out.write(it) }
        return derTag(0x30, out.toByteArray())
    }

    private fun derSet(vararg items: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        items.forEach { out.write(it) }
        return derTag(0x31, out.toByteArray())
    }

    private fun derExplicitTag(tagNumber: Int, inner: ByteArray): ByteArray =
        derTag(0xA0 or tagNumber, inner)

    private fun derInteger(value: BigInteger): ByteArray =
        derTag(0x02, value.toByteArray())

    private fun derBitString(bytes: ByteArray): ByteArray =
        derTag(0x03, byteArrayOf(0x00) + bytes)

    private fun derUtf8String(text: String): ByteArray =
        derTag(0x0C, text.toByteArray(Charsets.UTF_8))

    /**
     * RFC 5280 §4.1.2.5: Dates through 2049 MUST be encoded as UTCTime (0x17);
     * dates in 2050 or later MUST be encoded as GeneralizedTime (0x18).
     */
    private fun derTime(date: Date): ByteArray {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = date }
        val year = utcCal.get(Calendar.YEAR)
        return if (year >= 2050) {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTag(0x18, fmt.format(date).toByteArray(Charsets.US_ASCII))
        } else {
            val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTag(0x17, fmt.format(date).toByteArray(Charsets.US_ASCII))
        }
    }

    private fun derOid(arcs: IntArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val stack = ArrayList<Int>()
            stack.add(v and 0x7F)
            v = v ushr 7
            while (v > 0) {
                stack.add((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            for (j in stack.indices.reversed()) {
                out.write(stack[j])
            }
        }
        return derTag(0x06, out.toByteArray())
    }

    fun extractSha256Fingerprint(file: File, password: String): String {
        return runCatching {
            val ks = KeyStore.getInstance("PKCS12")
            file.inputStream().use { fis ->
                ks.load(fis, password.toCharArray())
            }
            val alias = ks.aliases().toList().firstOrNull() ?: return@runCatching "غير متوفر"
            val cert = ks.getCertificate(alias) as? X509Certificate ?: return@runCatching "غير متوفر"
            val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrElse { "غير متوفر" }
    }
}
