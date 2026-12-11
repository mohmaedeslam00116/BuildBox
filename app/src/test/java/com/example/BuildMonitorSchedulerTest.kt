package com.example

import androidx.work.BackoffPolicy
import androidx.work.NetworkType
import com.example.worker.BuildMonitorScheduler
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildMonitorSchedulerTest {

    @Test
    fun `monitor work request requires network connectivity and exponential backoff`() {
        val request = BuildMonitorScheduler.buildWorkRequest()
        val spec = request.workSpec

        assertEquals(NetworkType.CONNECTED, spec.constraints.requiredNetworkType)
        assertEquals(BackoffPolicy.EXPONENTIAL, spec.backoffPolicy)
        assertEquals(90_000L, spec.initialDelay)
    }
}
