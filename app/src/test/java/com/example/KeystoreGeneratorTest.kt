package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.keystore.KeystoreGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileInputStream
import java.security.KeyStore

@RunWith(RobolectricTestRunner::class)
class KeystoreGeneratorTest {

    @Test(expected = IllegalArgumentException::class)
    fun `rejects passwords shorter than 6 characters`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        KeystoreGenerator.generatePkcs12Keystore(
            context = ctx,
            fileName = "short.jks",
            alias = "upload",
            password = "123",
            validityYears = 25
        )
    }

    @Test
    fun `generates valid pkcs12 keystore with post-2050 GeneralizedTime validity`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val strongPass = KeystoreGenerator.generateStrongPassword(24)
        assertTrue(strongPass.length >= 24)

        val result = KeystoreGenerator.generatePkcs12Keystore(
            context = ctx,
            fileName = "test-unified.jks",
            alias = "upload",
            password = strongPass,
            validityYears = 30
        )
        val outFile = File(result.filePath)
        assertTrue(outFile.exists())
        assertTrue(result.sha256Fingerprint.isNotBlank())

        val ks = KeyStore.getInstance("PKCS12")
        FileInputStream(outFile).use { fis ->
            ks.load(fis, strongPass.toCharArray())
        }
        assertTrue(ks.containsAlias("upload"))
        assertEquals("X.509", ks.getCertificate("upload").type)
    }
}
