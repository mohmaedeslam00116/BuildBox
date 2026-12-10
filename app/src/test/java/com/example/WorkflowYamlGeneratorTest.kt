package com.example

import com.example.data.local.ProjectEntity
import com.example.data.model.BuildOutputType
import com.example.data.model.ProjectType
import com.example.data.workflow.WorkflowYamlGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkflowYamlGeneratorTest {

    @Test
    fun `sanitizes branch names against yaml injection`() {
        assertEquals("main", WorkflowYamlGenerator.sanitizeBranchName("main\n  pull_request:"))
        assertEquals("feature/test-1", WorkflowYamlGenerator.sanitizeBranchName("feature/test-1"))
    }

    @Test
    fun `validates env keys and neutralizes unapproved expression injection`() {
        val parsed = WorkflowYamlGenerator.parseSafeEnvEntries(
            "API_URL=https://example.com\nBAD KEY=123\nTOKEN=\${{ secrets.API_TOKEN }}\nINJECT=\${{ github.token }}"
        )
        assertEquals(3, parsed.size)
        assertEquals("API_URL" to "https://example.com", parsed[0])
        assertEquals("TOKEN" to "\${{ secrets.API_TOKEN }}", parsed[1])
        assertFalse(parsed[2].second.contains("\${{"))
    }

    @Test
    fun `generated workflow enforces least privilege contents read permission`() {
        val project = ProjectEntity(
            id = "p1",
            name = "Sample",
            repoFullName = "user/sample",
            defaultBranch = "main",
            projectType = ProjectType.ANDROID_KOTLIN,
            packageName = "com.example.sample",
            versionName = "1.0.0",
            versionCode = 1,
            buildType = BuildOutputType.RELEASE_APK,
            signApp = true,
            sdkVersion = "35",
            envVars = "APP_ENV=prod",
            iconKey = "android",
            lastBuildStatus = null,
            lastBuildDurationSeconds = null,
            lastBuildAt = null
        )
        val yaml = WorkflowYamlGenerator.generate(project)
        assertTrue(yaml.contains("permissions:\n  contents: read"))
        assertTrue(yaml.contains("APP_ENV: \"prod\""))
        assertTrue(yaml.contains("assembleRelease"))
    }
}
