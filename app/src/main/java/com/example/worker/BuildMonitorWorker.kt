package com.example.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.BuildBoxDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.GitHubApiService
import com.example.data.repository.BackgroundReconcileOutcome
import com.example.data.repository.BuildBoxRepository
import java.util.concurrent.TimeUnit

class BuildMonitorWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = BuildBoxDatabase.getInstance(applicationContext)
        val preferences = PreferencesManager(applicationContext)
        val repository = BuildBoxRepository(
            context = applicationContext,
            database = database,
            preferences = preferences,
            gitHubApi = GitHubApiService.create()
        )

        return when (repository.reconcileRunningBuildsInBackground()) {
            BackgroundReconcileOutcome.STILL_RUNNING -> {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    Result.success()
                }
            }
            BackgroundReconcileOutcome.IDLE,
            BackgroundReconcileOutcome.COMPLETED_ALL -> Result.success()
        }
    }

    companion object {
        const val MAX_RETRY_ATTEMPTS = 15
    }
}

object BuildMonitorScheduler {
    const val UNIQUE_WORK_NAME = "buildbox_active_builds_monitor"
    private const val INITIAL_DELAY_SECONDS = 90L
    private const val BACKOFF_DELAY_SECONDS = 45L

    fun buildWorkRequest(): OneTimeWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        return OneTimeWorkRequestBuilder<BuildMonitorWorker>()
            .setConstraints(constraints)
            .setInitialDelay(INITIAL_DELAY_SECONDS, TimeUnit.SECONDS)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_DELAY_SECONDS,
                TimeUnit.SECONDS
            )
            .build()
    }

    fun scheduleActiveBuildsCheck(context: Context) {
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            buildWorkRequest()
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
