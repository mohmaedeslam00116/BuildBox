package com.example

import com.example.data.zip.ZipSafetyValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipSafetyValidatorTest {

    @Test
    fun `rejects path traversal and unsafe paths`() {
        assertNull(ZipSafetyValidator.validateAndNormalizePath("../secret.txt"))
        assertNull(ZipSafetyValidator.validateAndNormalizePath("app/../../secret.txt"))
        assertNull(ZipSafetyValidator.validateAndNormalizePath("/etc/passwd"))
        assertNull(ZipSafetyValidator.validateAndNormalizePath("C:\\Windows\\System32\\cmd.exe"))
        assertNull(ZipSafetyValidator.validateAndNormalizePath("\\\\server\\share\\file"))
        assertNull(ZipSafetyValidator.validateAndNormalizePath("bad\u0000name.txt"))
    }

    @Test
    fun `preserves dotfiles and ignores git or macOS metadata`() {
        assertEquals(".github/workflows/build.yml", ZipSafetyValidator.validateAndNormalizePath("./.github/workflows/build.yml"))
        assertFalse(ZipSafetyValidator.shouldIgnoreProjectEntry(".github/workflows/build.yml"))
        assertFalse(ZipSafetyValidator.shouldIgnoreProjectEntry(".gitignore"))
        assertTrue(ZipSafetyValidator.shouldIgnoreProjectEntry(".git/HEAD"))
        assertTrue(ZipSafetyValidator.shouldIgnoreProjectEntry("__MACOSX/._app"))
        assertTrue(ZipSafetyValidator.shouldIgnoreProjectEntry("folder/.DS_Store"))
    }

    @Test
    fun `strips common root prefix only when shared by all entries`() {
        val stripped = ZipSafetyValidator.stripCommonRootPrefix(
            listOf("MyApp/build.gradle.kts", "MyApp/app/src/main/Main.kt")
        )
        assertEquals(listOf("build.gradle.kts", "app/src/main/Main.kt"), stripped)

        val unstripped = ZipSafetyValidator.stripCommonRootPrefix(
            listOf("MyApp/build.gradle.kts", "README.md")
        )
        assertEquals(listOf("MyApp/build.gradle.kts", "README.md"), unstripped)
    }

    @Test
    fun `rejects duplicate entries and oversized archives`() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("app/Main.kt"))
            zos.write("fun main() {}".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("app/Main.kt"))
            zos.write("fun duplicate() {}".toByteArray())
            zos.closeEntry()
        }
        val res = ZipSafetyValidator.readValidatedEntries(ByteArrayInputStream(baos.toByteArray()))
        assertTrue(res is ZipSafetyValidator.ValidationResult.Failure)

        val smallLimit = ZipSafetyValidator.Limits(maxTotalUncompressedBytes = 10L)
        val baos2 = ByteArrayOutputStream()
        ZipOutputStream(baos2).use { zos ->
            zos.putNextEntry(ZipEntry("big.txt"))
            zos.write("0123456789ABCDEF".toByteArray())
            zos.closeEntry()
        }
        val res2 = ZipSafetyValidator.inspectZipStream(ByteArrayInputStream(baos2.toByteArray()), smallLimit)
        assertTrue(res2 is ZipSafetyValidator.ValidationResult.Failure)
    }
}
