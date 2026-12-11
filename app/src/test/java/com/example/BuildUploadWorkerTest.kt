package com.example

import androidx.work.NetworkType
import androidx.work.workDataOf
import com.example.worker.BuildUploadScheduler
import com.example.worker.BuildUploadWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildUploadWorkerTest {

    @Test
    fun `upload work request requires network connectivity and preserves input data`() {
        val input = workDataOf(
            BuildUploadWorker.KEY_MODE to BuildUploadWorker.MODE_CREATE_REPO,
            BuildUploadWorker.KEY_REPO_NAME to "demo-app",
            BuildUploadWorker.KEY_STAGED_ZIP_PATH to "/tmp/upload.zip"
        )
        val request = BuildUploadScheduler.buildUploadRequest(input)
        val spec = request.workSpec

        assertEquals(NetworkType.CONNECTED, spec.constraints.requiredNetworkType)
        assertTrue(spec.expedited)
        assertEquals(
            BuildUploadWorker.MODE_CREATE_REPO,
            spec.input.getString(BuildUploadWorker.KEY_MODE)
        )
        assertEquals(
            "demo-app",
            spec.input.getString(BuildUploadWorker.KEY_REPO_NAME)
        )
    }
}
