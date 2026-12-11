package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.local.BuildBoxDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.BuildOutputType
import com.example.data.model.ProjectFramework
import com.example.data.remote.GitHubApiService
import com.example.data.repository.BuildBoxRepository
import java.io.File

class BuildUploadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val stagedPath = inputData.getString(KEY_STAGED_ZIP_PATH)
        val zipUriStr = inputData.getString(KEY_ZIP_URI)
        val stagedFile = stagedPath?.let { File(it) }?.takeIf { it.exists() }
        val zipUri = when {
            stagedFile != null -> Uri.fromFile(stagedFile)
            !zipUriStr.isNullOrBlank() -> Uri.parse(zipUriStr)
            else -> return Result.failure(workDataOf(KEY_ERROR to "تعذّر الوصول إلى ملف الـ ZIP."))
        }

        val mode = inputData.getString(KEY_MODE) ?: MODE_CREATE_REPO
        val buildType = runCatching {
            BuildOutputType.valueOf(inputData.getString(KEY_BUILD_TYPE) ?: BuildOutputType.DEBUG_APK.name)
        }.getOrDefault(BuildOutputType.DEBUG_APK)
        val enableReleases = inputData.getBoolean(KEY_ENABLE_RELEASES, false)
        val autoBump = inputData.getBoolean(KEY_AUTO_BUMP, false)
        val releaseNotes = inputData.getString(KEY_RELEASE_NOTES).orEmpty()

        runCatching {
            setForeground(createForegroundInfo("جاري تجهيز ورفع ملفات المشروع إلى GitHub..."))
        }

        val database = BuildBoxDatabase.getInstance(applicationContext)
        val preferences = PreferencesManager(applicationContext)
        val repository = BuildBoxRepository(
            context = applicationContext,
            database = database,
            preferences = preferences,
            gitHubApi = GitHubApiService.create()
        )

        val progressCallback: (String) -> Unit = { msg ->
            setProgressAsync(workDataOf(KEY_PROGRESS to msg))
            runCatching { setForegroundAsync(createForegroundInfo(msg)) }
        }

        try {
            return if (mode == MODE_CREATE_REPO) {
                val repoName = inputData.getString(KEY_REPO_NAME).orEmpty()
                val description = inputData.getString(KEY_DESCRIPTION).orEmpty()
                val isPrivate = inputData.getBoolean(KEY_IS_PRIVATE, true)
                val framework = runCatching {
                    ProjectFramework.valueOf(inputData.getString(KEY_FRAMEWORK) ?: ProjectFramework.ANDROID_KOTLIN.name)
                }.getOrDefault(ProjectFramework.ANDROID_KOTLIN)
                val useExistingWorkflow = inputData.getBoolean(KEY_USE_EXISTING_WORKFLOW, true)

                val res = repository.createRepoUploadAndBuild(
                    zipUri = zipUri,
                    repoName = repoName,
                    description = description,
                    isPrivate = isPrivate,
                    framework = framework,
                    buildType = buildType,
                    useExistingWorkflowIfPresent = useExistingWorkflow,
                    enableGitHubReleases = enableReleases,
                    autoBumpVersion = autoBump,
                    releaseNotes = releaseNotes,
                    onStepProgress = progressCallback
                )
                res.fold(
                    onSuccess = { run ->
                        Result.success(
                            workDataOf(
                                KEY_RESULT_RUN_ID to run.id,
                                KEY_RESULT_PROJECT_ID to run.projectId
                            )
                        )
                    },
                    onFailure = { err ->
                        Result.failure(workDataOf(KEY_ERROR to (err.message ?: "فشل إنشاء المستودع وبدء البناء.")))
                    }
                )
            } else {
                val projectId = inputData.getString(KEY_PROJECT_ID).orEmpty()
                val pushCodeOnly = inputData.getBoolean(KEY_PUSH_CODE_ONLY, false)
                val project = database.projectDao().getById(projectId)
                    ?: return Result.failure(workDataOf(KEY_ERROR to "تعذّر العثور على المشروع المحدد."))

                val res = repository.updateExistingRepoFromZip(
                    project = project,
                    zipUri = zipUri,
                    buildType = buildType,
                    enableGitHubReleases = enableReleases,
                    autoBumpVersion = autoBump,
                    pushCodeOnly = pushCodeOnly,
                    releaseNotes = releaseNotes,
                    onStepProgress = progressCallback
                )
                res.fold(
                    onSuccess = { run ->
                        Result.success(
                            workDataOf(
                                KEY_RESULT_RUN_ID to (run?.id ?: ""),
                                KEY_RESULT_PROJECT_ID to project.id
                            )
                        )
                    },
                    onFailure = { err ->
                        Result.failure(workDataOf(KEY_ERROR to (err.message ?: "فشل رفع التحديث.")))
                    }
                )
            }
        } finally {
            runCatching { stagedFile?.delete() }
        }
    }

    private fun createForegroundInfo(message: String): ForegroundInfo {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "رفع المشاريع إلى GitHub",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("جاري رفع المشروع إلى GitHub")
            .setContentText(message)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "buildbox_project_upload"
        const val CHANNEL_ID = "buildbox_uploads"
        const val NOTIFICATION_ID = 4402

        const val MODE_CREATE_REPO = "create_repo"
        const val MODE_UPDATE_REPO = "update_repo"

        const val KEY_MODE = "mode"
        const val KEY_STAGED_ZIP_PATH = "staged_zip_path"
        const val KEY_ZIP_URI = "zip_uri"
        const val KEY_REPO_NAME = "repo_name"
        const val KEY_DESCRIPTION = "description"
        const val KEY_IS_PRIVATE = "is_private"
        const val KEY_FRAMEWORK = "framework"
        const val KEY_BUILD_TYPE = "build_type"
        const val KEY_USE_EXISTING_WORKFLOW = "use_existing_workflow"
        const val KEY_ENABLE_RELEASES = "enable_releases"
        const val KEY_AUTO_BUMP = "auto_bump"
        const val KEY_RELEASE_NOTES = "release_notes"
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_PUSH_CODE_ONLY = "push_code_only"

        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"
        const val KEY_RESULT_RUN_ID = "result_run_id"
        const val KEY_RESULT_PROJECT_ID = "result_project_id"
    }
}

object BuildUploadScheduler {
    fun buildUploadRequest(inputData: Data): OneTimeWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        return OneTimeWorkRequestBuilder<BuildUploadWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(inputData)
            .build()
    }

    fun enqueueUpload(context: Context, inputData: Data): OneTimeWorkRequest {
        val request = buildUploadRequest(inputData)
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            BuildUploadWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
        return request
    }
}
