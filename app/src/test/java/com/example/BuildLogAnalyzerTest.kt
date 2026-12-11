package com.example

import com.example.data.model.BuildErrorCategory
import com.example.data.model.BuildLogAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildLogAnalyzerTest {

    @Test
    fun `extracts kotlin unresolved reference paths and failed task name`() {
        val sampleLog = """
            [تم] Checkout
            [خطأ] Build Release APK
            --- سجل البناء الكامل ---
            2026-12-10T17:24:19.000Z e: file:///home/runner/work/BuildBox/BuildBox/app/src/main/java/com/example/ui/screens/BuildInProgressScreen.kt:286:58 Unresolved reference 'FontWeight'.
            2026-12-10T17:24:19.100Z e: file:///home/runner/work/BuildBox/BuildBox/app/src/main/java/com/example/ui/screens/BuildInProgressScreen.kt:385:58 Unresolved reference 'width'.
            2026-12-10T17:24:20.000Z FAILURE: Build failed with an exception.
            2026-12-10T17:24:20.001Z * What went wrong:
            2026-12-10T17:24:20.002Z Execution failed for task ':app:compileReleaseKotlin'.
        """.trimIndent()

        val result = BuildLogAnalyzer.analyze(
            projectName = "BuildBox",
            branch = "main",
            headline = "فشل البناء",
            detail = "تعذر البناء",
            rawLogs = sampleLog
        )

        assertTrue(result.hasFullRemoteLogs)
        assertEquals(BuildErrorCategory.COMPILE_OR_IMPORT, result.category)
        assertEquals(":app:compileReleaseKotlin", result.failedTaskName)
        assertTrue(result.errorEntries.any {
            it.filePath == "app/src/main/java/com/example/ui/screens/BuildInProgressScreen.kt" &&
                it.lineNumber == 286 &&
                it.summary.contains("Unresolved reference 'FontWeight'")
        })
        assertTrue(result.aiPromptPayload.contains(":app:compileReleaseKotlin"))
    }

    @Test
    fun `detects step-only logs as lacking full remote logs`() {
        val stepOnly = """
            [تم] Checkout
            [خطأ] Build Debug APK
        """.trimIndent()

        val result = BuildLogAnalyzer.analyze(
            projectName = "Sample",
            branch = "main",
            headline = "فشل",
            detail = "",
            rawLogs = stepOnly
        )

        assertFalse(result.hasFullRemoteLogs)
    }

    @Test
    fun `filters log lines by error only and search query`() {
        val logs = """
            2026-12-10T17:24:00Z > Task :app:preBuild UP-TO-DATE
            2026-12-10T17:24:01Z e: file:///app/src/Main.kt:10:5 Unresolved reference 'Foo'.
            2026-12-10T17:24:02Z > Task :app:lintVitalAnalyzeRelease
            2026-12-10T17:24:03Z Could not resolve com.example:missing:1.0.0
        """.trimIndent()

        val errorsOnly = BuildLogAnalyzer.filterLogLines(logs, errorsOnly = true, query = "")
        assertTrue(errorsOnly.contains("Unresolved reference"))
        assertTrue(errorsOnly.contains("Could not resolve"))
        assertFalse(errorsOnly.contains("preBuild"))

        val queried = BuildLogAnalyzer.filterLogLines(logs, errorsOnly = false, query = "missing:1.0.0")
        assertTrue(queried.contains("Could not resolve"))
        assertFalse(queried.contains("Unresolved reference"))
    }
}
