package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.keystore.GitHubSecretsCrypto
import com.example.data.keystore.KeystoreGenerator
import com.example.data.local.BuildBoxDatabase
import com.example.data.local.BuildRunEntity
import com.example.data.local.KeystoreEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ProjectEntity
import com.example.data.model.BuildOutputType
import com.example.data.model.BuildStatus
import com.example.data.model.GitHubRepoItem
import com.example.data.model.GitHubSecretSyncResult
import com.example.data.model.RepoSigningSecretStatus
import com.example.data.model.GitHubUserProfile
import com.example.data.model.LocalProjectZipInfo
import com.example.data.model.OAuthDeviceFlowPrompt
import com.example.data.model.ProjectFramework
import com.example.data.remote.CreateBlobRequestDto
import com.example.data.remote.CreateCommitRequestDto
import com.example.data.remote.CreateGitHubPagesRequestDto
import com.example.data.remote.GitHubPagesInfoDto
import com.example.data.remote.GitHubPagesSourceDto
import com.example.data.remote.CreateRefRequestDto
import com.example.data.remote.CreateRepoRequestDto
import com.example.data.remote.CreateTreeRequestDto
import com.example.data.remote.DeleteFileRequestDto
import com.example.data.remote.GitTreeItemDto
import com.example.data.remote.GitHubApiService
import com.example.data.remote.PutGitHubActionsSecretRequestDto
import com.example.worker.BuildMonitorScheduler
import com.example.data.remote.GitHubOAuthService
import com.example.data.remote.GitTreeEntryDto
import com.example.data.remote.PutFileRequestDto
import com.example.data.remote.UpdateRefRequestDto
import com.example.data.remote.UpdateRepoVisibilityRequestDto
import com.example.data.remote.WorkflowDispatchRequestDto
import com.example.data.remote.WorkflowRunDto
import com.example.data.remote.GitHubErrorMapper
import com.example.data.workflow.WorkflowYamlGenerator
import com.example.data.zip.ZipSafetyValidator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

data class AppUpdateInfo(
    val latestTag: String,
    val releaseNotes: String,
    val assetName: String,
    val assetSizeBytes: Long,
    val assetApiUrl: String,
    val isNewerAvailable: Boolean
)

enum class BackgroundReconcileOutcome {
    IDLE,
    STILL_RUNNING,
    COMPLETED_ALL
}

class BuildBoxRepository(
    private val context: Context,
    private val database: BuildBoxDatabase,
    val preferences: PreferencesManager,
    private val gitHubApi: GitHubApiService,
    private val gitHubOAuth: GitHubOAuthService = GitHubOAuthService.create()
) {
    private val projectDao = database.projectDao()
    private val buildRunDao = database.buildRunDao()
    private val keystoreDao = database.keystoreDao()

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeMonitorJobs = mutableMapOf<String, Job>()
    private val downloadClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val noRedirectClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    val projectsFlow: Flow<List<ProjectEntity>> = projectDao.observeAll()
    val buildRunsFlow: Flow<List<BuildRunEntity>> = buildRunDao.observeAll()
    val keystoresFlow: Flow<List<KeystoreEntity>> = keystoreDao.observeAll()

    fun observeProject(projectId: String): Flow<ProjectEntity?> = projectDao.observeById(projectId)
    fun observeBuildsForProject(projectId: String): Flow<List<BuildRunEntity>> = buildRunDao.observeForProject(projectId)
    fun observeBuildRun(runId: String): Flow<BuildRunEntity?> = buildRunDao.observeById(runId)

    suspend fun startOAuthDeviceFlow(clientId: String): Result<OAuthDeviceFlowPrompt> = withContext(Dispatchers.IO) {
        val cleanId = clientId.trim()
        if (cleanId.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى إدخال معرف تطبيق GitHub OAuth (Client ID) أولاً.")
            )
        }
        runCatching {
            val response = gitHubOAuth.requestDeviceCode(
                clientId = cleanId,
                scope = "repo workflow user"
            )
            if (!response.isSuccessful) {
                throw IllegalStateException("فشل بدء مصادقة GitHub OAuth (${response.code()}): تأكد من تفعيل Device Flow في إعدادات تطبيق OAuth.")
            }
            val body = response.body() ?: throw IllegalStateException("استجابة فارغة من GitHub OAuth")
            if (body.deviceCode.isBlank() || body.userCode.isBlank()) {
                throw IllegalStateException("لم يرجع GitHub رمز التحقق. تأكد من صحة Client ID وتفعيل Device Flow.")
            }
            preferences.saveOAuthClientId(cleanId)
            OAuthDeviceFlowPrompt(
                clientId = cleanId,
                deviceCode = body.deviceCode,
                userCode = body.userCode,
                verificationUri = body.verificationUri.ifBlank { "https://github.com/login/device" },
                expiresInSeconds = body.expiresIn,
                intervalSeconds = body.interval.coerceAtLeast(5)
            )
        }
    }

    suspend fun checkOAuthDeviceTokenOnce(prompt: OAuthDeviceFlowPrompt): Result<GitHubUserProfile?> = withContext(Dispatchers.IO) {
        runCatching {
            val tokenResp = gitHubOAuth.pollAccessToken(
                clientId = prompt.clientId,
                deviceCode = prompt.deviceCode
            )
            val body = tokenResp.body()
            val accessToken = body?.accessToken
            if (!accessToken.isNullOrBlank()) {
                val userResp = gitHubApi.getAuthenticatedUser("Bearer $accessToken")
                if (!userResp.isSuccessful) {
                    throw IllegalStateException("تعذّر جلب بيانات حساب GitHub (${userResp.code()})")
                }
                val userDto = userResp.body() ?: throw IllegalStateException("بيانات الحساب غير متوفرة")
                val scopesHeader = userResp.headers()["X-OAuth-Scopes"]
                    ?: body.scope
                    ?: "repo, workflow, user"
                val profile = GitHubUserProfile(
                    login = userDto.login,
                    name = userDto.name?.takeIf { it.isNotBlank() } ?: userDto.login,
                    avatarUrl = userDto.avatarUrl ?: "",
                    isDemo = false
                )
                preferences.saveGitHubSession(accessToken, profile, scopesHeader)
                ensureDefaultKeystoresExist()
                return@runCatching profile
            }
            when (body?.error) {
                "expired_token" -> throw IllegalStateException("انتهت صلاحية رمز التحقق. يرجى المحاولة مرة أخرى.")
                "access_denied" -> throw IllegalStateException("تم رفض الصلاحيات من المستخدم.")
                "slow_down" -> throw IllegalStateException("SLOW_DOWN")
                "authorization_pending", null -> null
                else -> throw IllegalStateException(body.errorDescription ?: body.error)
            }
        }
    }

    suspend fun exchangeWebOAuthCode(clientId: String, code: String, codeVerifier: String? = null): Result<GitHubUserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val tokenResp = gitHubOAuth.exchangeCodeForToken(
                clientId = clientId,
                code = code,
                codeVerifier = codeVerifier
            )
            val body = tokenResp.body()
            val accessToken = body?.accessToken
                ?: throw IllegalStateException(body?.errorDescription ?: body?.error ?: "فشل الحصول على رمز الدخول من GitHub")
            val userResp = gitHubApi.getAuthenticatedUser("Bearer $accessToken")
            if (!userResp.isSuccessful) {
                throw IllegalStateException("تعذّر جلب بيانات حساب GitHub (${userResp.code()})")
            }
            val userDto = userResp.body() ?: throw IllegalStateException("بيانات الحساب غير متوفرة")
            val scopesHeader = userResp.headers()["X-OAuth-Scopes"] ?: body.scope ?: "repo, workflow, user"
            val profile = GitHubUserProfile(
                login = userDto.login,
                name = userDto.name?.takeIf { it.isNotBlank() } ?: userDto.login,
                avatarUrl = userDto.avatarUrl ?: "",
                isDemo = false
            )
            preferences.saveGitHubSession(accessToken, profile, scopesHeader)
            ensureDefaultKeystoresExist()
            profile
        }
    }

    suspend fun pollOAuthDeviceToken(prompt: OAuthDeviceFlowPrompt): Result<GitHubUserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            var intervalMs = prompt.intervalSeconds * 1000L
            val deadline = System.currentTimeMillis() + (prompt.expiresInSeconds * 1000L)
            while (System.currentTimeMillis() < deadline) {
                delay(intervalMs)
                val check = checkOAuthDeviceTokenOnce(prompt)
                if (check.isSuccess) {
                    val profile = check.getOrNull()
                    if (profile != null) return@runCatching profile
                } else {
                    val msg = check.exceptionOrNull()?.message.orEmpty()
                    if (msg == "SLOW_DOWN") {
                        intervalMs += 5000L
                    } else if (msg.contains("انتهت صلاحية") || msg.contains("تم رفض")) {
                        throw IllegalStateException(msg)
                    }
                    // Transient network/DNS errors while browser is in foreground: keep retrying!
                }
            }
            throw IllegalStateException("انتهى وقت انتظار تسجيل الدخول عبر GitHub.")
        }
    }

    suspend fun connectWithToken(rawToken: String): Result<GitHubUserProfile> = withContext(Dispatchers.IO) {
        val token = rawToken.trim()
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال رمز الوصول الشخصي (Token)."))
        }
        runCatching {
            val response = gitHubApi.getAuthenticatedUser("Bearer $token")
            if (!response.isSuccessful) {
                val msg = when (response.code()) {
                    401 -> "الرمز غير صالح أو منتهي الصلاحية (401). يرجى إنشاء رمز جديد بصلاحيات repo و workflow."
                    403 -> "تم رفض الوصول (403). تحقق من صلاحيات الرمز."
                    else -> "خطأ من GitHub (${response.code()}): ${response.message()}"
                }
                throw IllegalStateException(msg)
            }
            val dto = response.body() ?: throw IllegalStateException("استجابة فارغة من GitHub")
            val scopesHeader = response.headers()["X-OAuth-Scopes"] ?: if (token.startsWith("github_pat_")) "fine-grained-pat" else "repo, workflow, user"
            val profile = GitHubUserProfile(
                login = dto.login,
                name = dto.name?.takeIf { it.isNotBlank() } ?: dto.login,
                avatarUrl = dto.avatarUrl ?: "",
                isDemo = false
            )
            preferences.saveGitHubSession(token, profile, scopesHeader)
            ensureDefaultKeystoresExist()
            profile
        }
    }

    suspend fun disconnectGitHub() = withContext(Dispatchers.IO) {
        activeMonitorJobs.values.forEach { it.cancel() }
        activeMonitorJobs.clear()
        preferences.clearSession()
    }

    suspend fun fetchRepositories(): Result<List<GitHubRepoItem>> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("TOKEN_EXPIRED"))
        }
        runCatching {
            val response = gitHubApi.getUserRepos("Bearer $token")
            if (!response.isSuccessful) {
                if (response.code() == 401) {
                    throw IllegalStateException("TOKEN_EXPIRED")
                }
                throw IllegalStateException("فشل جلب المستودعات (${response.code()})")
            }
            val repos = response.body().orEmpty()
            repos.map { dto ->
                GitHubRepoItem(
                    fullName = dto.fullName,
                    name = dto.name,
                    isPrivate = dto.private,
                    language = dto.language ?: "Kotlin",
                    updatedLabel = formatIsoRelative(dto.updatedAt),
                    defaultBranch = dto.defaultBranch,
                    branches = listOf(dto.defaultBranch)
                )
            }
        }
    }

    suspend fun fetchBranches(repoFullName: String): List<String> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first() ?: return@withContext listOf("main")
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext listOf("main")
        runCatching {
            val response = gitHubApi.getRepoBranches("Bearer $token", parts[0], parts[1])
            if (response.isSuccessful) {
                response.body().orEmpty().map { it.name }.ifEmpty { listOf("main") }
            } else {
                listOf("main")
            }
        }.getOrDefault(listOf("main"))
    }

    suspend fun inspectProjectZip(uri: Uri): Result<LocalProjectZipInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(uri) ?: "project.zip"
            val summary = context.contentResolver.openInputStream(uri)?.use { input ->
                when (val res = ZipSafetyValidator.inspectZipStream(input)) {
                    is ZipSafetyValidator.ValidationResult.Success -> res.value
                    is ZipSafetyValidator.ValidationResult.Failure -> throw IllegalStateException(res.message)
                }
            } ?: throw IllegalStateException("تعذّر فتح الملف المحدد من الهاتف.")

            val strippedPaths = summary.paths
            val totalSize = summary.totalUncompressedBytes
            val workflowPath = strippedPaths.firstOrNull {
                it.startsWith(".github/workflows/") && (it.endsWith(".yml") || it.endsWith(".yaml"))
            }
            val detectedFramework = when {
                strippedPaths.any { it == "pubspec.yaml" } -> ProjectFramework.FLUTTER
                strippedPaths.any { it == "capacitor.config.json" || it == "capacitor.config.ts" } -> ProjectFramework.CAPACITOR
                strippedPaths.any { it == "package.json" } -> ProjectFramework.REACT_NATIVE
                strippedPaths.any { it == "build.gradle.kts" || it == "build.gradle" || it == "app/build.gradle.kts" || it == "app/build.gradle" } -> ProjectFramework.KOTLIN_NATIVE
                else -> ProjectFramework.FLUTTER
            }
            val suggestedRepo = rawName.substringBeforeLast(".")
                .lowercase()
                .replace(Regex("[^a-z0-9-]+"), "-")
                .trim('-')
                .ifBlank { "buildbox-app" }

            LocalProjectZipInfo(
                uriString = uri.toString(),
                fileName = rawName,
                fileCount = strippedPaths.size,
                totalSizeBytes = totalSize,
                detectedFramework = detectedFramework,
                hasExistingWorkflow = workflowPath != null,
                existingWorkflowPath = workflowPath,
                suggestedRepoName = suggestedRepo
            )
        }
    }

    suspend fun createRepoUploadAndBuild(
        zipUri: Uri,
        repoName: String,
        description: String,
        isPrivate: Boolean,
        framework: ProjectFramework,
        buildType: BuildOutputType,
        useExistingWorkflowIfPresent: Boolean,
        enableGitHubReleases: Boolean = false,
        autoBumpVersion: Boolean = false,
        releaseNotes: String = "",
        onStepProgress: (String) -> Unit
    ): Result<BuildRunEntity> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        }
        val cleanRepoName = repoName.trim()
            .replace(Regex("\\s+"), "-")
            .replace(Regex("[^a-zA-Z0-9._-]"), "-")
            .trim('-')
        if (cleanRepoName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال اسم صالح للمستودع."))
        }

        runCatching {
            val auth = "Bearer $token"

            onStepProgress("جاري إنشاء المستودع '$cleanRepoName' على GitHub...")
            val createRepoResp = gitHubApi.createRepository(
                authHeader = auth,
                body = CreateRepoRequestDto(
                    name = cleanRepoName,
                    description = description.ifBlank { "Created with BuildBox Android" },
                    private = isPrivate,
                    autoInit = true
                )
            )
            if (!createRepoResp.isSuccessful) {
                val errBody = createRepoResp.errorBody()?.string().orEmpty()
                throw IllegalStateException("فشل إنشاء المستودع (${createRepoResp.code()}): ${errBody.ifBlank { createRepoResp.message() }}")
            }
            val createdRepo = createRepoResp.body()
                ?: throw IllegalStateException("لم يرجع GitHub تفاصيل المستودع الجديد.")
            val owner = createdRepo.fullName.substringBefore("/")
            val repo = createdRepo.name
            val branch = createdRepo.defaultBranch.ifBlank { "main" }

            onStepProgress("جاري قراءة وفحص ملفات المشروع من الهاتف...")
            val rawFiles = readZipEntries(zipUri)
            if (rawFiles.isEmpty()) {
                throw IllegalStateException("ملف الـ ZIP لا يحتوي على ملفات قابلة للرفع.")
            }

            // Wait briefly for GitHub to initialize the default branch ref after auto_init
            var refResp = gitHubApi.getBranchRef(auth, owner, repo, branch)
            var retries = 0
            while (!refResp.isSuccessful && retries < 5) {
                delay(1000L)
                refResp = gitHubApi.getBranchRef(auth, owner, repo, branch)
                retries++
            }
            val headCommitSha = refResp.body()?.obj?.sha
                ?: throw IllegalStateException("تعذّر الحصول على الفرع الافتراضي ($branch) للمستودع الجديد.")
            val commitObjResp = gitHubApi.getGitCommit(auth, owner, repo, headCommitSha)
            val baseTreeSha = commitObjResp.body()?.tree?.sha

            val projectId = UUID.randomUUID().toString()
            val project = ProjectEntity(
                id = projectId,
                name = cleanRepoName,
                repoFullName = createdRepo.fullName,
                branch = branch,
                framework = framework,
                packageName = "com.${owner.lowercase().replace(Regex("[^a-z0-9]"), "")}.${cleanRepoName.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                versionName = "1.0.0",
                versionCode = 1,
                buildType = buildType,
                signApp = false,
                keystoreName = keystoresFlow.first().firstOrNull { it.isSelected }?.fileName ?: "buildbox-upload.jks",
                sdkVersion = framework.defaultSdk,
                envVars = "",
                autoBuildOnPush = true,
                autoGenerateWorkflow = true,
                customWorkflowYaml = null,
                iconKey = framework.iconKey,
                updatedAtMillis = System.currentTimeMillis()
            )
            projectDao.upsert(project)

            val filesToUpload = rawFiles.toMutableMap()
            if (enableGitHubReleases) {
                if (releaseNotes.isNotBlank()) {
                    filesToUpload[".github/RELEASE_NOTES.md"] = releaseNotes.trim().toByteArray(Charsets.UTF_8)
                } else {
                    filesToUpload.remove(".github/RELEASE_NOTES.md")
                }
            }
            var existingWorkflowKey = selectWorkflowKey(filesToUpload.keys, buildType)
            if (existingWorkflowKey == null && buildType == BuildOutputType.WINDOWS_APP) {
                existingWorkflowKey = ".github/workflows/build-windows.yml"
                filesToUpload[existingWorkflowKey] = com.example.data.workflow.WorkflowYamlGenerator.generate(project).toByteArray(Charsets.UTF_8)
            }
            if (existingWorkflowKey == null) {
                throw IllegalStateException("لم يتم العثور على ملف Workflow داخل الـ ZIP (.github/workflows/build.yml).")
            }
            val activeWorkflowFileName = existingWorkflowKey.substringAfterLast("/")

            if (isPrivate && buildType != BuildOutputType.WINDOWS_APP) {
                onStepProgress("جاري مزامنة مفتاح التوقيع الموحّد للحساب...")
                val unifiedKs = runCatching { ensureAccountUnifiedKeystore().getOrNull() }.getOrNull()
                val ksFile = unifiedKs?.filePath?.let { File(it) }?.takeIf { it.exists() }
                if (ksFile != null) {
                    filesToUpload[".buildbox/debug.keystore"] = ksFile.readBytes()
                    val origYaml = filesToUpload[existingWorkflowKey]?.toString(Charsets.UTF_8)
                    if (origYaml != null) {
                        var patched = injectUnifiedSigningStep(origYaml)
                        if (buildType == BuildOutputType.RELEASE_APK) {
                            patched = injectReleaseBuildMode(patched)
                        }
                        if (autoBumpVersion) {
                            patched = injectAutoVersionBumpStep(patched)
                        }
                        if (enableGitHubReleases) {
                            patched = injectGitHubReleaseStep(patched)
                        }
                        filesToUpload[existingWorkflowKey] = patched.toByteArray(Charsets.UTF_8)
                    }
                }
            } else if (enableGitHubReleases || autoBumpVersion || buildType == BuildOutputType.RELEASE_APK) {
                val origYaml = filesToUpload[existingWorkflowKey]?.toString(Charsets.UTF_8)
                if (origYaml != null) {
                    var patched = origYaml
                    if (buildType == BuildOutputType.RELEASE_APK) patched = injectReleaseBuildMode(patched)
                    if (autoBumpVersion) patched = injectAutoVersionBumpStep(patched)
                    if (enableGitHubReleases) patched = injectGitHubReleaseStep(patched)
                    filesToUpload[existingWorkflowKey] = patched.toByteArray(Charsets.UTF_8)
                }
            }

            val newTreeSha = uploadFilesFastAndCreateTree(
                auth = auth,
                owner = owner,
                repo = repo,
                baseTreeSha = baseTreeSha,
                filesToUpload = filesToUpload,
                progressPrefix = "جاري رفع الملفات بسرعة",
                onStepProgress = onStepProgress
            )
            onStepProgress("جاري إنشاء حزمة التغييرات (Commit) وتشغيل البناء...")

            val commitResp = gitHubApi.createCommit(
                authHeader = auth,
                owner = owner,
                repo = repo,
                body = CreateCommitRequestDto(
                    message = "feat: initial project upload via BuildBox",
                    tree = newTreeSha,
                    parents = listOf(headCommitSha)
                )
            )
            val newCommitSha = commitResp.body()?.sha
                ?: throw IllegalStateException("فشل إنشاء الـ Commit (${commitResp.code()})")

            val updateRefResp = gitHubApi.updateBranchRef(
                authHeader = auth,
                owner = owner,
                repo = repo,
                branch = branch,
                body = UpdateRefRequestDto(sha = newCommitSha, force = false)
            )
            if (!updateRefResp.isSuccessful) {
                val mapped = GitHubErrorMapper.mapResponse(updateRefResp, "تحديث الفرع $branch")
                throw IllegalStateException(mapped.userMessage)
            }

            // Only dispatch manually if the push trigger did not already start a run for this commit
            delay(2500L)
            val pushStartedRun = runCatching {
                gitHubApi.listWorkflowRuns(auth, owner, repo, perPage = 8)
                    .body()?.workflowRuns.orEmpty()
                    .any { run ->
                        run.headSha == newCommitSha && !isPagesWorkflowRun(run) &&
                            (buildType != BuildOutputType.WINDOWS_APP || isWindowsWorkflowRun(run))
                    }
            }.getOrDefault(false)
            if (!pushStartedRun) {
                runCatching {
                    gitHubApi.dispatchWorkflow(
                        authHeader = auth,
                        owner = owner,
                        repo = repo,
                        workflowId = activeWorkflowFileName,
                        body = WorkflowDispatchRequestDto(ref = branch)
                    )
                }
            }

            val nextRunNumber = (buildRunDao.observeAll().first().maxOfOrNull { it.runNumber } ?: 0) + 1
            val runId = UUID.randomUUID().toString()
            val artifactName = "${cleanRepoName.lowercase()}-v1.0.0-${buildType.extension}.${buildType.extension}"
            val newRun = BuildRunEntity(
                id = runId,
                projectId = project.id,
                projectName = project.name,
                repoFullName = project.repoFullName,
                branch = branch,
                versionName = project.versionName,
                versionCode = project.versionCode,
                buildType = buildType,
                status = BuildStatus.RUNNING,
                runNumber = nextRunNumber,
                githubRunId = null,
                commitSha = newCommitSha.take(7),
                elapsedSeconds = 2,
                progressPercent = 10,
                currentStepIndex = 0,
                artifactName = artifactName,
                artifactSizeMb = "قيد الانتظار",
                artifactDownloadUrl = null,
                errorHeadline = null,
                errorDetail = null,
                errorSuggestion = null,
                logsText = "[00:01] تم إنشاء المستودع ${createdRepo.fullName} ورفع ${filesToUpload.size} ملفاً.\n[00:02] تم تشغيل Workflow: .github/workflows/$activeWorkflowFileName\n[00:03] بانتظار خادم GitHub Actions...",
                startedAtMillis = System.currentTimeMillis(),
                finishedAtMillis = null,
                iconKey = project.iconKey
            )
            buildRunDao.upsert(newRun)
            startRealGitHubPolling(newRun, auth, owner, repo)
            newRun
        }
    }

    private fun isPagesWorkflowRun(run: WorkflowRunDto): Boolean {
        return run.path.endsWith("deploy-pages.yml") ||
            run.path.contains("pages-build-deployment", ignoreCase = true) ||
            run.name.equals("pages-build-deployment", ignoreCase = true) ||
            run.name.contains("Deploy to GitHub Pages", ignoreCase = true) ||
            run.headBranch == "gh-pages" ||
            run.headBranch == "gh-pages-site"
    }

    private fun isWindowsWorkflowRun(run: WorkflowRunDto): Boolean {
        return run.path.endsWith("build-windows.yml", ignoreCase = true) ||
            run.path.endsWith("build-windows.yaml", ignoreCase = true) ||
            run.name.contains("Windows", ignoreCase = true)
    }

    private fun selectWorkflowKey(keys: Set<String>, buildType: BuildOutputType): String? {
        val workflows = keys.filter {
            it.startsWith(".github/workflows/") && (it.endsWith(".yml") || it.endsWith(".yaml"))
        }
        if (workflows.isEmpty()) return null
        return if (buildType == BuildOutputType.WINDOWS_APP) {
            workflows.firstOrNull { it.endsWith("build-windows.yml", ignoreCase = true) }
                ?: workflows.firstOrNull { it.contains("windows", ignoreCase = true) }
                ?: workflows.firstOrNull()
        } else {
            workflows.firstOrNull { it.endsWith("build.yml", ignoreCase = true) }
                ?: workflows.firstOrNull { it.endsWith("buildbox.yml", ignoreCase = true) }
                ?: workflows.firstOrNull {
                    !it.contains("windows", ignoreCase = true) && !it.contains("pages", ignoreCase = true)
                }
                ?: workflows.firstOrNull()
        }
    }

    suspend fun syncRepoRunsFromGitHub(project: ProjectEntity): Result<List<BuildRunEntity>> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = project.repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        val owner = parts[0]
        val repo = parts[1]
        val auth = "Bearer $token"

        runCatching {
            val resp = gitHubApi.listWorkflowRuns(auth, owner, repo, 15)
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذّر جلب سجل التشغيلات (${resp.code()})")
            }
            // Clean up any previously cached gh-pages runs for this project
            val existingRuns = buildRunDao.observeAll().first().filter { it.projectId == project.id }
            existingRuns.filter { it.branch == "gh-pages" || it.branch == "gh-pages-site" }
                .forEach { buildRunDao.deleteById(it.id) }

            val baseSyncNow = System.currentTimeMillis()
            val ghRuns = resp.body()?.workflowRuns.orEmpty().filterNot { isPagesWorkflowRun(it) }
            val mapped = ghRuns.mapIndexed { index, ghRun ->
                val status = when {
                    ghRun.status != "completed" -> BuildStatus.RUNNING
                    ghRun.conclusion == "success" -> BuildStatus.SUCCESS
                    ghRun.conclusion == "cancelled" -> BuildStatus.CANCELLED
                    else -> BuildStatus.FAILED
                }
                val runBuildType = if (isWindowsWorkflowRun(ghRun)) {
                    BuildOutputType.WINDOWS_APP
                } else {
                    project.buildType.takeIf { it != BuildOutputType.WINDOWS_APP } ?: BuildOutputType.DEBUG_APK
                }
                val jobsResp = runCatching { gitHubApi.listWorkflowRunJobs(auth, owner, repo, ghRun.id) }.getOrNull()
                val steps = jobsResp?.body()?.jobs?.firstOrNull()?.steps.orEmpty()
                val completedSteps = steps.count { it.status == "completed" }
                val totalSteps = steps.size.coerceAtLeast(1)
                val pct = if (ghRun.status == "completed") 100 else ((completedSteps.toFloat() / totalSteps) * 95f).toInt().coerceIn(5, 95)

                var downloadUrl: String? = null
                val defaultExt = if (runBuildType == BuildOutputType.WINDOWS_APP) "zip" else "apk"
                var artifactName = "${project.name}-#${ghRun.runNumber}.$defaultExt"
                var artifactSize = if (status == BuildStatus.SUCCESS) "جاهز" else "-"
                if (status == BuildStatus.SUCCESS) {
                    val artResp = runCatching { gitHubApi.listRunArtifacts(auth, owner, repo, ghRun.id) }.getOrNull()
                    val firstArt = artResp?.body()?.artifacts?.firstOrNull { !it.name.equals("github-pages", ignoreCase = true) }
                    if (firstArt != null) {
                        downloadUrl = firstArt.archiveDownloadUrl
                        artifactName = "${firstArt.name}.$defaultExt"
                        val mb = firstArt.sizeInBytes / (1024.0 * 1024.0)
                        artifactSize = String.format(java.util.Locale.US, "%.1f MB", mb.coerceAtLeast(0.1))
                    }
                }

                val stepLines = steps.joinToString("\n") { step ->
                    val tag = when (step.conclusion) {
                        "success" -> "تم"
                        "failure" -> "خطأ"
                        "skipped" -> "تخطي"
                        else -> if (step.status == "in_progress") "جاري" else "انتظار"
                    }
                    "[$tag] ${step.name}"
                }
                val logs = if (status == BuildStatus.FAILED) {
                    val failedJobId = jobsResp?.body()?.jobs?.let { jobs -> jobs.firstOrNull { it.conclusion == "failure" } ?: jobs.firstOrNull() }?.id
                    val full = if (failedJobId != null) fetchFullJobLogs(auth, owner, repo, failedJobId) else null
                    if (!full.isNullOrBlank()) stepLines + "\n--- سجل البناء الكامل ---\n" + full else stepLines
                } else {
                    stepLines
                }

                val entity = BuildRunEntity(
                    id = "gh-${project.id}-${ghRun.id}",
                    projectId = project.id,
                    projectName = project.name,
                    repoFullName = project.repoFullName,
                    branch = ghRun.headBranch.ifBlank { project.branch },
                    versionName = project.versionName,
                    versionCode = project.versionCode,
                    buildType = runBuildType,
                    status = status,
                    runNumber = ghRun.runNumber,
                    githubRunId = ghRun.id,
                    commitSha = ghRun.headSha.take(7).ifBlank { "HEAD" },
                    elapsedSeconds = 0,
                    progressPercent = pct,
                    currentStepIndex = completedSteps,
                    artifactName = artifactName,
                    artifactSizeMb = artifactSize,
                    artifactDownloadUrl = downloadUrl,
                    errorHeadline = if (status == BuildStatus.FAILED) "فشل البناء في المحاولة #${ghRun.runNumber}" else null,
                    errorDetail = if (status == BuildStatus.FAILED) "انتهت المحاولة بالحالة: ${ghRun.conclusion ?: "failure"}" else null,
                    errorSuggestion = null,
                    logsText = logs,
                    startedAtMillis = runCatching {
                        if (ghRun.createdAt.isNotBlank()) java.time.Instant.parse(ghRun.createdAt).toEpochMilli() else null
                    }.getOrNull() ?: (baseSyncNow - index * 60_000L),
                    finishedAtMillis = if (status != BuildStatus.RUNNING) {
                        runCatching {
                            if (ghRun.createdAt.isNotBlank()) java.time.Instant.parse(ghRun.createdAt).toEpochMilli() else null
                        }.getOrNull() ?: (baseSyncNow - index * 60_000L)
                    } else null,
                    iconKey = project.iconKey
                )
                buildRunDao.upsert(entity)
                if (status == BuildStatus.RUNNING && activeMonitorJobs[entity.id]?.isActive != true) {
                    startRealGitHubPolling(entity, auth, owner, repo)
                }
                entity
            }
            mapped
        }
    }

    suspend fun fetchRepoFiles(repoFullName: String, branch: String): Result<List<GitTreeItemDto>> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        runCatching {
            val resp = gitHubApi.getGitTreeRecursive("Bearer $token", parts[0], parts[1], branch, 1)
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذّر جلب ملفات المستودع (${resp.code()})")
            }
            resp.body()?.tree.orEmpty()
                .filter { it.type == "blob" }
                .sortedBy { it.path }
        }
    }

    suspend fun readRepoFileText(repoFullName: String, branch: String, path: String): Result<Pair<String, String?>> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        runCatching {
            val resp = gitHubApi.getFileContent("Bearer $token", parts[0], parts[1], path, branch)
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذّر قراءة الملف (${resp.code()})")
            }
            val dto = resp.body() ?: throw IllegalStateException("استجابة فارغة للملف")
            val rawB64 = dto.content.orEmpty().replace("\n", "").replace("\r", "")
            val decoded = if (rawB64.isNotBlank()) String(Base64.decode(rawB64, Base64.DEFAULT), Charsets.UTF_8) else ""
            decoded to dto.sha
        }
    }

    suspend fun saveRepoFile(
        repoFullName: String,
        branch: String,
        path: String,
        content: String,
        commitMessage: String,
        existingSha: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        val cleanPath = path.trim().trimStart('/')
        if (cleanPath.isBlank()) return@withContext Result.failure(IllegalArgumentException("يرجى إدخال مسار صالح للملف."))
        runCatching {
            val auth = "Bearer $token"
            val shaToUse = existingSha ?: runCatching {
                val getResp = gitHubApi.getFileContent(auth, parts[0], parts[1], cleanPath, branch)
                if (getResp.isSuccessful) getResp.body()?.sha else null
            }.getOrNull()
            val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val resp = gitHubApi.putFileContent(
                authHeader = auth,
                owner = parts[0],
                repo = parts[1],
                path = cleanPath,
                body = PutFileRequestDto(
                    message = commitMessage.ifBlank { "update: $cleanPath" },
                    content = encoded,
                    branch = branch,
                    sha = shaToUse
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException("فشل حفظ الملف (${resp.code()}): ${resp.message()}")
            }
        }
    }

    suspend fun deleteRepoFile(
        repoFullName: String,
        branch: String,
        path: String,
        sha: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        runCatching {
            val resp = gitHubApi.deleteFileContent(
                authHeader = "Bearer $token",
                owner = parts[0],
                repo = parts[1],
                path = path,
                body = DeleteFileRequestDto(
                    message = "delete: $path",
                    sha = sha,
                    branch = branch
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException("فشل حذف الملف (${resp.code()})")
            }
        }
    }

    suspend fun deleteMultipleRepoPaths(
        repoFullName: String,
        branch: String,
        pathsToDelete: Set<String>
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (pathsToDelete.isEmpty()) return@withContext Result.success(0)
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        val owner = parts[0]
        val repo = parts[1]
        val auth = "Bearer $token"

        runCatching {
            val refResp = gitHubApi.getBranchRef(auth, owner, repo, branch)
            val headCommitSha = refResp.body()?.obj?.sha
                ?: throw IllegalStateException("تعذّر الوصول إلى الفرع $branch")
            val baseTreeSha = gitHubApi.getGitCommit(auth, owner, repo, headCommitSha).body()?.tree?.sha
                ?: throw IllegalStateException("تعذّر قراءة شجرة الملفات الحالية")

            val treeResp = gitHubApi.getGitTreeRecursive(auth, owner, repo, baseTreeSha, recursive = 1)
            val allBlobs = treeResp.body()?.tree?.filter { it.type == "blob" } ?: emptyList()

            val remaining = allBlobs
                .filter { it.path !in pathsToDelete }
                .map {
                    GitTreeEntryDto(
                        path = it.path,
                        mode = it.mode.ifBlank { "100644" },
                        type = "blob",
                        sha = it.sha
                    )
                }.toMutableList()

            val deletedCount = (allBlobs.size - remaining.size).coerceAtLeast(pathsToDelete.size)

            if (remaining.isEmpty()) {
                val keepBlob = gitHubApi.createBlob(
                    auth, owner, repo,
                    CreateBlobRequestDto(content = "", encoding = "utf-8")
                ).body()?.sha ?: throw IllegalStateException("تعذّر تفريغ المستودع")
                remaining.add(GitTreeEntryDto(path = ".gitkeep", mode = "100644", type = "blob", sha = keepBlob))
            }

            val newTreeSha = gitHubApi.createTree(
                auth, owner, repo,
                CreateTreeRequestDto(baseTree = null, tree = remaining)
            ).body()?.sha ?: throw IllegalStateException("فشل إنشاء شجرة الحذف")

            val commitMsg = if (deletedCount == allBlobs.size) {
                "chore: clear all repository files via BuildBox"
            } else {
                "chore: delete $deletedCount file(s) via BuildBox"
            }

            val newCommitSha = gitHubApi.createCommit(
                auth, owner, repo,
                CreateCommitRequestDto(
                    message = commitMsg,
                    tree = newTreeSha,
                    parents = listOf(headCommitSha)
                )
            ).body()?.sha ?: throw IllegalStateException("فشل إنشاء التعديل")

            val updateResp = gitHubApi.updateBranchRef(
                auth, owner, repo, branch,
                UpdateRefRequestDto(sha = newCommitSha, force = false)
            )
            if (!updateResp.isSuccessful) {
                val mapped = GitHubErrorMapper.mapResponse(updateResp, "تحديث الفرع $branch")
                throw IllegalStateException(mapped.userMessage)
            }
            deletedCount
        }
    }

    suspend fun deleteAllRepoFiles(
        repoFullName: String,
        branch: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        val owner = parts[0]
        val repo = parts[1]
        val auth = "Bearer $token"

        runCatching {
            val refResp = gitHubApi.getBranchRef(auth, owner, repo, branch)
            val headCommitSha = refResp.body()?.obj?.sha
                ?: throw IllegalStateException("تعذّر الوصول إلى الفرع $branch")
            val baseTreeSha = gitHubApi.getGitCommit(auth, owner, repo, headCommitSha).body()?.tree?.sha
                ?: throw IllegalStateException("تعذّر قراءة شجرة الملفات الحالية")
            val treeResp = gitHubApi.getGitTreeRecursive(auth, owner, repo, baseTreeSha, recursive = 1)
            val allBlobs = treeResp.body()?.tree?.filter { it.type == "blob" } ?: emptyList()

            val keepBlob = gitHubApi.createBlob(
                auth, owner, repo,
                CreateBlobRequestDto(content = "", encoding = "utf-8")
            ).body()?.sha ?: throw IllegalStateException("تعذّر تفريغ المستودع")

            val newTreeSha = gitHubApi.createTree(
                auth, owner, repo,
                CreateTreeRequestDto(
                    baseTree = null,
                    tree = listOf(GitTreeEntryDto(path = ".gitkeep", mode = "100644", type = "blob", sha = keepBlob))
                )
            ).body()?.sha ?: throw IllegalStateException("فشل إنشاء شجرة التفريغ")

            val newCommitSha = gitHubApi.createCommit(
                auth, owner, repo,
                CreateCommitRequestDto(
                    message = "chore: clear all repository files via BuildBox",
                    tree = newTreeSha,
                    parents = listOf(headCommitSha)
                )
            ).body()?.sha ?: throw IllegalStateException("فشل حفظ التعديل")

            val updateResp = gitHubApi.updateBranchRef(
                auth, owner, repo, branch,
                UpdateRefRequestDto(sha = newCommitSha, force = false)
            )
            if (!updateResp.isSuccessful) {
                val mapped = GitHubErrorMapper.mapResponse(updateResp, "تحديث الفرع $branch")
                throw IllegalStateException(mapped.userMessage)
            }
            allBlobs.size
        }
    }

    suspend fun updateExistingRepoFromZip(
        project: ProjectEntity,
        zipUri: Uri,
        buildType: BuildOutputType = project.buildType,
        enableGitHubReleases: Boolean = false,
        autoBumpVersion: Boolean = false,
        pushCodeOnly: Boolean = false,
        releaseNotes: String = "",
        onStepProgress: (String) -> Unit
    ): Result<BuildRunEntity?> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = project.repoFullName.split("/")
        if (parts.size != 2) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        }
        val owner = parts[0]
        val repo = parts[1]
        val branch = project.branch.ifBlank { "main" }
        val auth = "Bearer $token"

        runCatching {
            onStepProgress("جاري قراءة ملفات التحديث من الهاتف...")
            val rawFiles = readZipEntries(zipUri)
            if (rawFiles.isEmpty()) {
                throw IllegalStateException("ملف الـ ZIP فارغ أو لا يحتوي على ملفات صالحة.")
            }

            val refResp = gitHubApi.getBranchRef(auth, owner, repo, branch)
            val headCommitSha = refResp.body()?.obj?.sha
                ?: throw IllegalStateException("تعذّر الوصول إلى الفرع $branch")
            val baseTreeSha = gitHubApi.getGitCommit(auth, owner, repo, headCommitSha).body()?.tree?.sha

            val filesToUpload = rawFiles.toMutableMap()
            if (!pushCodeOnly && enableGitHubReleases) {
                if (releaseNotes.isNotBlank()) {
                    filesToUpload[".github/RELEASE_NOTES.md"] = releaseNotes.trim().toByteArray(Charsets.UTF_8)
                } else {
                    filesToUpload.remove(".github/RELEASE_NOTES.md")
                }
            }
            val isRepoPrivate = if (pushCodeOnly) false else runCatching {
                gitHubApi.getRepository(auth, owner, repo).body()?.private == true
            }.getOrDefault(false)
            if (!pushCodeOnly && isRepoPrivate && buildType != BuildOutputType.WINDOWS_APP) {
                onStepProgress("جاري تطبيق مفتاح التوقيع الموحّد للحساب...")
                val unifiedKs = runCatching { ensureAccountUnifiedKeystore().getOrNull() }.getOrNull()
                val ksFile = unifiedKs?.filePath?.let { File(it) }?.takeIf { it.exists() }
                if (ksFile != null) {
                    filesToUpload[".buildbox/debug.keystore"] = ksFile.readBytes()
                    filesToUpload.keys.filter {
                        it.startsWith(".github/workflows/") && (it.endsWith(".yml") || it.endsWith(".yaml")) &&
                            !it.contains("windows", ignoreCase = true) && !it.contains("pages", ignoreCase = true)
                    }.forEach { wfKey ->
                        val origYaml = filesToUpload[wfKey]?.toString(Charsets.UTF_8)
                        if (origYaml != null && !origYaml.contains("windows-latest", ignoreCase = true)) {
                            var patched = injectUnifiedSigningStep(origYaml)
                            if (buildType == BuildOutputType.RELEASE_APK) patched = injectReleaseBuildMode(patched)
                            if (autoBumpVersion) patched = injectAutoVersionBumpStep(patched)
                            if (enableGitHubReleases) patched = injectGitHubReleaseStep(patched)
                            filesToUpload[wfKey] = patched.toByteArray(Charsets.UTF_8)
                        }
                    }
                }
            } else if (!pushCodeOnly && buildType != BuildOutputType.WINDOWS_APP && (enableGitHubReleases || autoBumpVersion || buildType == BuildOutputType.RELEASE_APK)) {
                filesToUpload.keys.filter {
                    it.startsWith(".github/workflows/") && (it.endsWith(".yml") || it.endsWith(".yaml")) &&
                        !it.contains("windows", ignoreCase = true) && !it.contains("pages", ignoreCase = true)
                }.forEach { wfKey ->
                    val origYaml = filesToUpload[wfKey]?.toString(Charsets.UTF_8)
                    if (origYaml != null && !origYaml.contains("windows-latest", ignoreCase = true)) {
                        var patched = origYaml
                        if (buildType == BuildOutputType.RELEASE_APK) patched = injectReleaseBuildMode(patched)
                        if (autoBumpVersion) patched = injectAutoVersionBumpStep(patched)
                        if (enableGitHubReleases) patched = injectGitHubReleaseStep(patched)
                        filesToUpload[wfKey] = patched.toByteArray(Charsets.UTF_8)
                    }
                }
            }

            val newTreeSha = uploadFilesFastAndCreateTree(
                auth = auth,
                owner = owner,
                repo = repo,
                baseTreeSha = baseTreeSha,
                filesToUpload = filesToUpload,
                progressPrefix = "جاري رفع التحديثات بسرعة",
                onStepProgress = onStepProgress
            )
            onStepProgress("جاري حفظ التحديث وتشغيل البناء...")
            val newCommitSha = gitHubApi.createCommit(
                auth, owner, repo,
                CreateCommitRequestDto(
                    message = when {
                        pushCodeOnly -> "chore: sync project code via BuildBox [skip ci]"
                        buildType == BuildOutputType.WINDOWS_APP -> "update: project files uploaded via BuildBox [build-windows]"
                        else -> "update: project files uploaded via BuildBox [build-android]"
                    },
                    tree = newTreeSha,
                    parents = listOf(headCommitSha)
                )
            ).body()?.sha ?: throw IllegalStateException("فشل إنشاء الـ Commit")

            val updateRefResp = gitHubApi.updateBranchRef(auth, owner, repo, branch, UpdateRefRequestDto(sha = newCommitSha, force = true))
            if (!updateRefResp.isSuccessful) {
                throw IllegalStateException("فشل تحديث الفرع $branch (${updateRefResp.code()})")
            }

            projectDao.upsert(project.copy(updatedAtMillis = System.currentTimeMillis()))
            if (pushCodeOnly) {
                return@runCatching null
            }

            val workflowKey = selectWorkflowKey(rawFiles.keys, buildType)?.substringAfterLast("/")
                ?: if (buildType == BuildOutputType.WINDOWS_APP) "build-windows.yml" else "build.yml"

            delay(2500L)
            val pushStartedRun = runCatching {
                gitHubApi.listWorkflowRuns(auth, owner, repo, perPage = 8)
                    .body()?.workflowRuns.orEmpty()
                    .any { run ->
                        run.headSha == newCommitSha && !isPagesWorkflowRun(run) &&
                            (buildType != BuildOutputType.WINDOWS_APP || isWindowsWorkflowRun(run))
                    }
            }.getOrDefault(false)
            if (!pushStartedRun) {
                runCatching {
                    gitHubApi.dispatchWorkflow(auth, owner, repo, workflowKey, WorkflowDispatchRequestDto(ref = branch))
                }
            }
            val nextRunNumber = (buildRunDao.observeAll().first().maxOfOrNull { it.runNumber } ?: 0) + 1
            val runId = UUID.randomUUID().toString()
            val newRun = BuildRunEntity(
                id = runId,
                projectId = project.id,
                projectName = project.name,
                repoFullName = project.repoFullName,
                branch = branch,
                versionName = project.versionName,
                versionCode = project.versionCode,
                buildType = project.buildType,
                status = BuildStatus.RUNNING,
                runNumber = nextRunNumber,
                githubRunId = null,
                commitSha = newCommitSha.take(7),
                elapsedSeconds = 2,
                progressPercent = 10,
                currentStepIndex = 0,
                artifactName = "${project.name.lowercase()}-update.apk",
                artifactSizeMb = "قيد الانتظار",
                artifactDownloadUrl = null,
                errorHeadline = null,
                errorDetail = null,
                errorSuggestion = null,
                logsText = "[00:01] تم رفع ${filesToUpload.size} ملفاً محدثاً إلى ${project.repoFullName}\n[00:02] بانتظار خادم GitHub Actions...",
                startedAtMillis = System.currentTimeMillis(),
                finishedAtMillis = null,
                iconKey = project.iconKey
            )
            buildRunDao.upsert(newRun)
            startRealGitHubPolling(newRun, auth, owner, repo)
            newRun
        }
    }

    suspend fun saveProject(project: ProjectEntity) = withContext(Dispatchers.IO) {
        projectDao.upsert(project)
    }

    suspend fun toggleAutoBuildOnPush(projectId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        val existing = projectDao.getById(projectId) ?: return@withContext
        projectDao.upsert(existing.copy(autoBuildOnPush = enabled, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun startBuild(
        project: ProjectEntity,
        commitWorkflowFirst: Boolean = true,
        overrideYaml: String? = null
    ): Result<BuildRunEntity> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        }
        val parts = project.repoFullName.split("/")
        if (parts.size != 2) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح: ${project.repoFullName}"))
        }

        projectDao.upsert(project.copy(updatedAtMillis = System.currentTimeMillis()))
        val yaml = overrideYaml ?: project.customWorkflowYaml ?: WorkflowYamlGenerator.generate(project)
        val nextRunNumber = (buildRunDao.observeAll().first().maxOfOrNull { it.runNumber } ?: 0) + 1
        val runId = UUID.randomUUID().toString()
        val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "app" }
        val artifactName = "$slug-v${project.versionName}-${project.buildType.extension}.${project.buildType.extension}"

        val owner = parts[0]
        val repo = parts[1]
        val auth = "Bearer $token"

        if (commitWorkflowFirst) {
            val path = if (project.buildType == BuildOutputType.WINDOWS_APP) {
                ".github/workflows/build-windows.yml"
            } else {
                ".github/workflows/build.yml"
            }
            val existingSha = runCatching {
                val getResp = gitHubApi.getFileContent(auth, owner, repo, path, project.branch)
                if (getResp.isSuccessful) getResp.body()?.sha else null
            }.getOrNull()

            val encodedContent = Base64.encodeToString(yaml.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val putResp = gitHubApi.putFileContent(
                authHeader = auth,
                owner = owner,
                repo = repo,
                path = path,
                body = PutFileRequestDto(
                    message = "ci: تحديث ملف بناء BuildBox (${project.buildType.label})",
                    content = encodedContent,
                    branch = project.branch,
                    sha = existingSha
                )
            )
            if (!putResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("تعذّر رفع ملف الـ Workflow (${putResp.code()}): ${putResp.message()}")
                )
            }
        }

        val primaryWf = if (project.buildType == BuildOutputType.WINDOWS_APP) "build-windows.yml" else "build.yml"
        val fallbackWf = if (project.buildType == BuildOutputType.WINDOWS_APP) "build.yml" else "buildbox.yml"
        var dispatchResp = gitHubApi.dispatchWorkflow(
            authHeader = auth,
            owner = owner,
            repo = repo,
            workflowId = primaryWf,
            body = WorkflowDispatchRequestDto(ref = project.branch)
        )
        if (!dispatchResp.isSuccessful) {
            dispatchResp = gitHubApi.dispatchWorkflow(
                authHeader = auth,
                owner = owner,
                repo = repo,
                workflowId = fallbackWf,
                body = WorkflowDispatchRequestDto(ref = project.branch)
            )
        }
        if (!dispatchResp.isSuccessful && !commitWorkflowFirst) {
            return@withContext Result.failure(
                IllegalStateException("تعذّر تشغيل البناء (${dispatchResp.code()}). تأكد من وجود ملف .github/workflows/build.yml في المستودع.")
            )
        }

        val newRun = BuildRunEntity(
            id = runId,
            projectId = project.id,
            projectName = project.name,
            repoFullName = project.repoFullName,
            branch = project.branch,
            versionName = project.versionName,
            versionCode = project.versionCode,
            buildType = project.buildType,
            status = BuildStatus.RUNNING,
            runNumber = nextRunNumber,
            githubRunId = null,
            commitSha = "HEAD",
            elapsedSeconds = 2,
            progressPercent = 8,
            currentStepIndex = 0,
            artifactName = artifactName,
            artifactSizeMb = "قيد الانتظار",
            artifactDownloadUrl = null,
            errorHeadline = null,
            errorDetail = null,
            errorSuggestion = null,
            logsText = "[00:01] تم إرسال طلب البناء على الفرع ${project.branch}\n[00:02] بانتظار خادم GitHub Actions...",
            startedAtMillis = System.currentTimeMillis(),
            finishedAtMillis = null,
            iconKey = project.iconKey
        )
        buildRunDao.upsert(newRun)
        startRealGitHubPolling(newRun, auth, owner, repo)
        Result.success(newRun)
    }

    suspend fun reconcileActiveBuilds() = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
        if (token.isNullOrBlank()) return@withContext
        val auth = "Bearer $token"
        val running = buildRunDao.observeAll().first().filter { it.status == BuildStatus.RUNNING }
        for (run in running) {
            if (activeMonitorJobs[run.id]?.isActive == true) continue
            val parts = run.repoFullName.split("/")
            if (parts.size == 2) {
                startRealGitHubPolling(run, auth, parts[0], parts[1])
            }
        }
    }

    private fun selectCorrelatedRun(
        current: BuildRunEntity,
        runs: List<WorkflowRunDto>
    ): WorkflowRunDto? {
        val nonPages = runs.filterNot { isPagesWorkflowRun(it) }
        if (current.githubRunId != null) {
            nonPages.firstOrNull { it.id == current.githubRunId }?.let { return it }
        }
        val typeFiltered = if (current.buildType == BuildOutputType.WINDOWS_APP) {
            nonPages.filter { isWindowsWorkflowRun(it) }
        } else {
            nonPages.filterNot { isWindowsWorkflowRun(it) }
        }.ifEmpty { nonPages }

        if (current.commitSha.isNotBlank() && current.commitSha != "HEAD") {
            typeFiltered.firstOrNull {
                it.headSha.startsWith(current.commitSha, ignoreCase = true)
            }?.let { return it }
        }

        val minCreatedMillis = current.startedAtMillis - 60_000L
        return typeFiltered.firstOrNull { run ->
            val createdMs = runCatching {
                if (run.createdAt.isNotBlank()) java.time.Instant.parse(run.createdAt).toEpochMilli() else 0L
            }.getOrDefault(0L)
            run.headBranch == current.branch && (createdMs == 0L || createdMs >= minCreatedMillis)
        }
    }

    private fun startRealGitHubPolling(
        initialRun: BuildRunEntity,
        auth: String,
        owner: String,
        repo: String
    ) {
        runCatching { BuildMonitorScheduler.scheduleActiveBuildsCheck(context) }
        activeMonitorJobs[initialRun.id]?.cancel()
        activeMonitorJobs[initialRun.id] = repoScope.launch {
            var current = initialRun
            var elapsed = current.elapsedSeconds
            for (cycle in 0 until 120) {
                val intervalMs = when {
                    cycle < 10 -> 6_000L
                    cycle < 30 -> 10_000L
                    else -> 15_000L
                }
                delay(intervalMs)
                elapsed += (intervalMs / 1000L).toInt()
                val latestInDb = buildRunDao.getById(current.id)
                if (latestInDb == null || latestInDb.status == BuildStatus.CANCELLED) return@launch

                val runsResp = runCatching { gitHubApi.listWorkflowRuns(auth, owner, repo, 10) }.getOrNull()
                if (runsResp != null && (runsResp.code() == 403 || runsResp.code() == 429)) {
                    val retryAfter = runsResp.headers()["Retry-After"]?.toLongOrNull() ?: 30L
                    delay((retryAfter * 1000L).coerceIn(10_000L, 120_000L))
                    continue
                }
                if (runsResp != null && runsResp.code() == 401) {
                    return@launch
                }
                val ghRun = selectCorrelatedRun(current, runsResp?.body()?.workflowRuns.orEmpty())
                if (ghRun != null) {
                    val jobsResp = runCatching {
                        gitHubApi.listWorkflowRunJobs(auth, owner, repo, ghRun.id)
                    }.getOrNull()
                    val steps = jobsResp?.body()?.jobs?.firstOrNull()?.steps.orEmpty()
                    val completedSteps = steps.count { it.status == "completed" }
                    val totalSteps = steps.size.coerceAtLeast(6)
                    val pct = if (ghRun.status == "completed") 100 else ((completedSteps.toFloat() / totalSteps) * 95f).toInt().coerceIn(10, 95)
                    val stepIndex = completedSteps.coerceIn(0, 5)
                    val logLines = steps.joinToString("\n") { step ->
                        val tag = when (step.conclusion) {
                            "success" -> "تم"
                            "failure" -> "خطأ"
                            else -> if (step.status == "in_progress") "جاري" else "انتظار"
                        }
                        "[${formatElapsed(elapsed)}] [$tag] ${step.name}"
                    }.ifBlank { current.logsText }

                    val mappedStatus = when {
                        ghRun.status != "completed" -> BuildStatus.RUNNING
                        ghRun.conclusion == "success" -> BuildStatus.SUCCESS
                        ghRun.conclusion == "cancelled" -> BuildStatus.CANCELLED
                        else -> BuildStatus.FAILED
                    }

                    var downloadUrl: String? = current.artifactDownloadUrl
                    var artifactSize = current.artifactSizeMb
                    var detailedLogs = logLines
                    if (mappedStatus == BuildStatus.FAILED) {
                        val failedJobId = jobsResp?.body()?.jobs?.let { jobs -> jobs.firstOrNull { it.conclusion == "failure" } ?: jobs.firstOrNull() }?.id
                        if (failedJobId != null) {
                            val fullLogs = fetchFullJobLogs(auth, owner, repo, failedJobId)
                            if (!fullLogs.isNullOrBlank()) {
                                detailedLogs = logLines + "\n--- سجل البناء الكامل ---\n" + fullLogs
                            }
                        }
                    }
                    if (mappedStatus == BuildStatus.SUCCESS) {
                        val artResp = runCatching { gitHubApi.listRunArtifacts(auth, owner, repo, ghRun.id) }.getOrNull()
                        val firstArt = artResp?.body()?.artifacts?.firstOrNull()
                        if (firstArt != null) {
                            downloadUrl = firstArt.archiveDownloadUrl
                            val mb = firstArt.sizeInBytes / (1024.0 * 1024.0)
                            artifactSize = String.format(java.util.Locale.US, "%.1f MB", mb.coerceAtLeast(0.1))
                        }
                    }

                    current = current.copy(
                        githubRunId = ghRun.id,
                        runNumber = ghRun.runNumber,
                        commitSha = ghRun.headSha.take(7).ifEmpty { current.commitSha },
                        status = mappedStatus,
                        elapsedSeconds = elapsed,
                        progressPercent = pct,
                        currentStepIndex = stepIndex,
                        artifactDownloadUrl = downloadUrl,
                        artifactSizeMb = artifactSize,
                        logsText = detailedLogs,
                        finishedAtMillis = if (mappedStatus != BuildStatus.RUNNING) System.currentTimeMillis() else null,
                        errorHeadline = if (mappedStatus == BuildStatus.FAILED) "فشل البناء على GitHub Actions" else null,
                        errorDetail = if (mappedStatus == BuildStatus.FAILED) "انتهت المحاولة رقم #${ghRun.runNumber} بالحالة '${ghRun.conclusion}'." else null,
                        errorSuggestion = if (mappedStatus == BuildStatus.FAILED) "افحص سجل الخطوات أو تأكد من توافق إعدادات Gradle/Flutter في المشروع." else null
                    )
                    buildRunDao.upsert(current)
                    if (mappedStatus == BuildStatus.SUCCESS && preferences.notifyBuildFinished.first()) {
                        showBuildResultNotification(
                            context = context,
                            projectName = current.projectName,
                            success = true,
                            runNumber = current.runNumber
                        )
                    } else if (mappedStatus == BuildStatus.FAILED && preferences.notifyBuildFailed.first()) {
                        showBuildResultNotification(
                            context = context,
                            projectName = current.projectName,
                            success = false,
                            runNumber = current.runNumber
                        )
                    }
                    if (mappedStatus != BuildStatus.RUNNING) return@launch
                } else {
                    current = current.copy(elapsedSeconds = elapsed)
                    buildRunDao.upsert(current)
                }
            }
        }
    }

    suspend fun downloadAndExtractArtifact(
        buildRun: BuildRunEntity,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.filesDir, "artifacts").apply { mkdirs() }
            val runPrefix = "run-${buildRun.githubRunId ?: buildRun.id.take(8)}-"
            val cachedMatch = outDir.listFiles()?.firstOrNull {
                it.isFile && it.name.startsWith(runPrefix) && it.length() > 1024L
            }
            if (cachedMatch != null) {
                onProgress(cachedMatch.length(), cachedMatch.length())
                return@runCatching cachedMatch
            }

            val url = buildRun.artifactDownloadUrl
                ?: throw IllegalStateException("رابط تحميل الحزمة غير متوفر لهذا البناء.")
            val token = preferences.tokenFlow.first()
                ?: throw IllegalStateException("يرجى تسجيل الدخول إلى GitHub لتحميل الملف.")

            // Step 1: Request GitHub artifact download endpoint without auto-redirect so bearer token is never leaked to CDN
            val apiRequest = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .build()

            val tempZip = File.createTempFile("artifact_", ".zip", context.cacheDir)
            try {
                val streamResponse = noRedirectClient.newCall(apiRequest).execute().use { initialResp ->
                    if (initialResp.code in 300..399) {
                        val location = initialResp.header("Location")
                            ?: throw IllegalStateException("لم يرجع GitHub رابط تنزيل صالح.")
                        val signedReq = Request.Builder().url(location).build()
                        downloadClient.newCall(signedReq).execute()
                    } else if (initialResp.isSuccessful) {
                        // Direct body without redirect
                        val body = initialResp.body ?: throw IllegalStateException("ملف الحزمة المستلم فارغ.")
                        val totalLen = body.contentLength()
                        tempZip.outputStream().use { fos ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(16 * 1024)
                                var totalRead = 0L
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    totalRead += read
                                    onProgress(totalRead, totalLen)
                                }
                            }
                        }
                        null
                    } else {
                        val mapped = GitHubErrorMapper.mapHttpFailure(initialResp.code, "تنزيل الحزمة", initialResp.headers)
                        throw IllegalStateException(mapped.userMessage)
                    }
                }

                if (streamResponse != null) {
                    streamResponse.use { resp ->
                        if (!resp.isSuccessful) {
                            val mapped = GitHubErrorMapper.mapHttpFailure(resp.code, "تنزيل الحزمة", resp.headers)
                            throw IllegalStateException(mapped.userMessage)
                        }
                        val body = resp.body ?: throw IllegalStateException("ملف الحزمة المستلم فارغ.")
                        val totalLen = body.contentLength()
                        tempZip.outputStream().use { fos ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(16 * 1024)
                                var totalRead = 0L
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    totalRead += read
                                    onProgress(totalRead, totalLen)
                                }
                            }
                        }
                    }
                }

                var extractedFile: File? = null
                tempZip.inputStream().use { fis ->
                    ZipInputStream(fis).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                val safeEntryPath = ZipSafetyValidator.validateAndNormalizePath(entry.name)
                                if (safeEntryPath != null && (
                                        safeEntryPath.endsWith(".apk", ignoreCase = true) ||
                                        safeEntryPath.endsWith(".aab", ignoreCase = true) ||
                                        safeEntryPath.endsWith(".exe", ignoreCase = true) ||
                                        safeEntryPath.endsWith(".msix", ignoreCase = true)
                                    )
                                ) {
                                    val baseName = File(safeEntryPath).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                    val outFile = File(outDir, "$runPrefix$baseName")
                                    val tmpOut = File(outDir, "$runPrefix$baseName.part")
                                    tmpOut.outputStream().use { fos -> zis.copyTo(fos) }
                                    if (!tmpOut.renameTo(outFile)) {
                                        tmpOut.copyTo(outFile, overwrite = true)
                                        tmpOut.delete()
                                    }
                                    extractedFile = outFile
                                    break
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }

                extractedFile ?: run {
                    val safeRaw = buildRun.artifactName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val rawZip = File(outDir, "$runPrefix$safeRaw.zip")
                    tempZip.copyTo(rawZip, overwrite = true)
                    rawZip
                }
            } finally {
                tempZip.delete()
            }
        }
    }

    suspend fun checkBuildBoxSelfUpdate(repoFullName: String): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
        val authHeader = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
        val parts = repoFullName.trim().split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("صيغة المستودع غير صالحة (owner/repo)."))
        runCatching {
            val resp = gitHubApi.getLatestRelease(authHeader, parts[0], parts[1])
            if (resp.code() == 404) {
                throw IllegalStateException("لا توجد إصدارات منشورة (Releases) في $repoFullName بعد.")
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذّر التحقق من التحديثات (${resp.code()})")
            }
            val rel = resp.body() ?: throw IllegalStateException("لم يرجع GitHub بيانات الإصدار.")
            val apkAsset = rel.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: throw IllegalStateException("الإصدار ${rel.tagName} لا يحتوي على ملف APK مرفق.")
            val currentTag = "v${com.example.BuildConfig.VERSION_NAME}"
            val isNewer = rel.tagName.trim() != currentTag
            AppUpdateInfo(
                latestTag = rel.tagName,
                releaseNotes = rel.body?.takeIf { it.isNotBlank() } ?: (rel.name ?: "تحديث جديد متاح"),
                assetName = apkAsset.name,
                assetSizeBytes = apkAsset.size,
                assetApiUrl = apkAsset.url.ifBlank { apkAsset.browserDownloadUrl },
                isNewerAvailable = isNewer
            )
        }
    }

    fun isNewerAppVersion(remoteVersion: String, currentVersion: String = com.example.BuildConfig.VERSION_NAME): Boolean {
        val rParts = remoteVersion.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = currentVersion.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    suspend fun fetchReleaseByVersion(
        repoFullName: String,
        versionName: String = com.example.BuildConfig.VERSION_NAME
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
        val authHeader = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
        val parts = repoFullName.trim().split("/")
        if (parts.size != 2) return@withContext Result.success(null)
        runCatching {
            val clean = versionName.trim().removePrefix("v").removePrefix("V")
            val candidates = listOf("v$clean", clean).distinct()
            for (tag in candidates) {
                val resp = gitHubApi.getReleaseByTag(authHeader, parts[0], parts[1], tag)
                if (resp.isSuccessful) {
                    val rel = resp.body()
                    if (rel != null) {
                        val apkAsset = rel.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                        return@runCatching AppUpdateInfo(
                            latestTag = rel.tagName,
                            releaseNotes = rel.body?.takeIf { it.isNotBlank() } ?: (rel.name ?: ""),
                            assetName = apkAsset?.name.orEmpty(),
                            assetSizeBytes = apkAsset?.size ?: 0L,
                            assetApiUrl = apkAsset?.url?.ifBlank { apkAsset.browserDownloadUrl }.orEmpty(),
                            isNewerAvailable = false
                        )
                    }
                }
            }
            null
        }
    }

    suspend fun downloadReleaseApkAsset(
        assetApiUrl: String,
        fileName: String,
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()
                ?: throw IllegalStateException("يرجى تسجيل الدخول إلى GitHub لتنزيل التحديث.")
            val outDir = File(context.filesDir, "artifacts").apply { mkdirs() }
            val outFile = File(outDir, fileName.ifBlank { "BuildBox-update.apk" })
            val request = Request.Builder()
                .url(assetApiUrl)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/octet-stream")
                .build()
            val response = downloadClient.newCall(request).execute()
            if (!response.isSuccessful) {
                throw IllegalStateException("فشل تنزيل التحديث (${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("ملف التحديث فارغ.")
            val totalLen = body.contentLength()
            outFile.outputStream().use { fos ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(16 * 1024)
                    var totalRead = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        fos.write(buffer, 0, read)
                        totalRead += read
                        onProgress(totalRead, totalLen)
                    }
                }
            }
            outFile
        }
    }

    suspend fun updateRepoVisibility(repoFullName: String, makePrivate: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        runCatching {
            val resp = gitHubApi.updateRepositoryVisibility(
                authHeader = "Bearer $token",
                owner = parts[0],
                repo = parts[1],
                body = UpdateRepoVisibilityRequestDto(private = makePrivate)
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذّر تغيير خصوصية المستودع (${resp.code()})")
            }
            val updatedPrivate = resp.body()?.private ?: makePrivate
            val existingProj = projectDao.observeAll().first().firstOrNull {
                it.repoFullName.equals(repoFullName, ignoreCase = true)
            }
            if (existingProj != null) {
                projectDao.upsert(
                    existingProj.copy(
                        iconKey = if (updatedPrivate) "lock" else "cloud_download",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            updatedPrivate
        }
    }

    suspend fun cancelBuild(runId: String) = withContext(Dispatchers.IO) {
        activeMonitorJobs[runId]?.cancel()
        activeMonitorJobs.remove(runId)
        val run = buildRunDao.getById(runId) ?: return@withContext
        val token = preferences.tokenFlow.first()
        if (!token.isNullOrBlank() && run.githubRunId != null) {
            val parts = run.repoFullName.split("/")
            if (parts.size == 2) {
                runCatching { gitHubApi.cancelWorkflowRun("Bearer $token", parts[0], parts[1], run.githubRunId) }
            }
        }
        buildRunDao.upsert(
            run.copy(
                status = BuildStatus.CANCELLED,
                finishedAtMillis = System.currentTimeMillis(),
                logsText = run.logsText + "\n[ملغى] تم إيقاف البناء بواسطة المستخدم."
            )
        )
    }

    suspend fun deleteBuildRun(runId: String) = withContext(Dispatchers.IO) {
        activeMonitorJobs[runId]?.cancel()
        buildRunDao.deleteById(runId)
    }

    suspend fun createKeystore(
        alias: String,
        password: String,
        validityYears: Int
    ): Result<KeystoreEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAlias = alias.trim().ifEmpty { "upload" }
            val fileName = "${cleanAlias.lowercase().replace(Regex("[^a-z0-9]"), "-")}-release.jks"
            val generated = KeystoreGenerator.generatePkcs12Keystore(
                context = context,
                fileName = fileName,
                alias = cleanAlias,
                password = password,
                validityYears = validityYears
            )
            val entity = KeystoreEntity(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                alias = cleanAlias,
                validityYears = validityYears.coerceIn(1, 50),
                createdAtLabel = generated.createdLabel,
                filePath = generated.filePath,
                sha256Fingerprint = generated.sha256Fingerprint,
                isSelected = true
            )
            keystoreDao.upsert(entity)
            keystoreDao.selectKeystore(entity.id)
            entity
        }
    }

    suspend fun selectKeystore(id: String) = withContext(Dispatchers.IO) {
        keystoreDao.selectKeystore(id)
    }

    suspend fun ensureAccountUnifiedKeystore(forceSync: Boolean = false): Result<KeystoreEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()
                ?: throw IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً.")
            val auth = "Bearer $token"
            val cachedLogin = preferences.userProfile.first()?.login
            val login = (cachedLogin ?: gitHubApi.getAuthenticatedUser(auth).body()?.login)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("تعذّر قراءة بيانات حساب GitHub.")
            val safeLogin = login.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
            val fileName = "account-$safeLogin-unified.jks"
            val dir = File(context.filesDir, "keystores").apply { mkdirs() }
            val localFile = File(dir, fileName)
            val ksId = "ks-account-$safeLogin"

            if (!forceSync && localFile.exists() && localFile.length() > 256L) {
                val existingEntity = keystoreDao.observeAll().first().firstOrNull { it.id == ksId }
                if (existingEntity != null) {
                    keystoreDao.selectKeystore(existingEntity.id)
                    return@runCatching existingEntity.copy(isSelected = true)
                }
            }

            val repoName = "buildbox-signing-key"
            val repoResp = gitHubApi.getRepository(auth, login, repoName)
            var sha256 = ""

            if (repoResp.isSuccessful) {
                val defaultBranch = repoResp.body()?.defaultBranch?.ifBlank { "main" } ?: "main"
                val fileResp = gitHubApi.getFileContent(auth, login, repoName, "buildbox-debug.keystore", defaultBranch)
                val b64 = fileResp.body()?.content?.replace("\n", "")?.replace("\r", "")
                if (fileResp.isSuccessful && !b64.isNullOrBlank()) {
                    val decoded = Base64.decode(b64, Base64.DEFAULT)
                    localFile.writeBytes(decoded)
                    sha256 = KeystoreGenerator.extractSha256Fingerprint(localFile, "android")
                }
            }

            if (!localFile.exists() || localFile.length() <= 256L) {
                val generated = KeystoreGenerator.generatePkcs12Keystore(
                    context = context,
                    fileName = fileName,
                    alias = "androiddebugkey",
                    password = "android",
                    validityYears = 30
                )
                sha256 = generated.sha256Fingerprint

                if (!repoResp.isSuccessful) {
                    val createResp = gitHubApi.createRepository(
                        authHeader = auth,
                        body = CreateRepoRequestDto(
                            name = repoName,
                            description = "BuildBox Unified Account Signing Key (Private)",
                            private = true,
                            autoInit = true
                        )
                    )
                    if (createResp.isSuccessful) {
                        delay(1200L)
                    }
                }
                val ksB64 = Base64.encodeToString(localFile.readBytes(), Base64.NO_WRAP)
                val existingSha = runCatching {
                    gitHubApi.getFileContent(auth, login, repoName, "buildbox-debug.keystore", "main").body()?.sha
                }.getOrNull()
                runCatching {
                    gitHubApi.putFileContent(
                        authHeader = auth,
                        owner = login,
                        repo = repoName,
                        path = "buildbox-debug.keystore",
                        body = PutFileRequestDto(
                            message = "chore: save BuildBox unified account keystore",
                            content = ksB64,
                            branch = "main",
                            sha = existingSha
                        )
                    )
                }
                val fpText = "Account: @$login\nAlias: androiddebugkey\nSHA-256: $sha256\n"
                val fpB64 = Base64.encodeToString(fpText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                runCatching {
                    gitHubApi.putFileContent(
                        authHeader = auth,
                        owner = login,
                        repo = repoName,
                        path = "fingerprint.txt",
                        body = PutFileRequestDto(
                            message = "docs: record SHA-256 fingerprint",
                            content = fpB64,
                            branch = "main"
                        )
                    )
                }
            }

            if (sha256.isBlank()) {
                sha256 = KeystoreGenerator.extractSha256Fingerprint(localFile, "android")
            }

            val entity = KeystoreEntity(
                id = ksId,
                fileName = fileName,
                alias = "androiddebugkey",
                validityYears = 30,
                createdAtLabel = "موحّد للحساب (@$login)",
                filePath = localFile.absolutePath,
                sha256Fingerprint = sha256,
                isSelected = true
            )
            keystoreDao.upsert(entity)
            keystoreDao.selectKeystore(entity.id)
            entity
        }
    }

    private fun injectUnifiedSigningStep(yamlText: String): String {
        if (yamlText.contains("Setup BuildBox Unified Signing Key")) return yamlText
        val lines = yamlText.lines().toMutableList()
        val stepsIdx = lines.indexOfFirst { it.trim() == "steps:" }
        if (stepsIdx == -1) return yamlText

        var firstStepIdx = -1
        var stepIndent = "      "
        for (i in (stepsIdx + 1) until lines.size) {
            val trimmed = lines[i].trimStart()
            if (trimmed.startsWith("- ")) {
                firstStepIdx = i
                stepIndent = lines[i].substring(0, lines[i].length - trimmed.length)
                break
            }
        }
        if (firstStepIdx == -1) return yamlText

        // Find end of checkout step if present so .buildbox/debug.keystore is already checked out
        var insertIdx = firstStepIdx
        val checkoutIdx = (firstStepIdx until lines.size).firstOrNull {
            lines[it].contains("actions/checkout")
        }
        if (checkoutIdx != null) {
            insertIdx = checkoutIdx + 1
            while (insertIdx < lines.size) {
                val l = lines[insertIdx]
                val trimmed = l.trimStart()
                val leading = l.length - trimmed.length
                if (trimmed.startsWith("- ") && leading <= stepIndent.length) {
                    break
                }
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && leading < stepIndent.length) {
                    break
                }
                insertIdx++
            }
        }

        val stepLines = listOf(
            "${stepIndent}- name: Setup BuildBox Unified Signing Key",
            "${stepIndent}  run: |",
            "${stepIndent}    mkdir -p ~/.android",
            "${stepIndent}    if [ -f .buildbox/debug.keystore ]; then",
            "${stepIndent}      cp .buildbox/debug.keystore ~/.android/debug.keystore",
            "${stepIndent}      echo \"KEYSTORE_PATH=\$PWD/.buildbox/debug.keystore\" >> \$GITHUB_ENV",
            "${stepIndent}      echo \"STORE_PASSWORD=android\" >> \$GITHUB_ENV",
            "${stepIndent}      echo \"KEY_ALIAS=androiddebugkey\" >> \$GITHUB_ENV",
            "${stepIndent}      echo \"KEY_PASSWORD=android\" >> \$GITHUB_ENV",
            "${stepIndent}    fi"
        )
        lines.addAll(insertIdx, stepLines)
        return lines.joinToString("\n")
    }

    private fun injectReleaseBuildMode(yamlText: String): String {
        return yamlText
            .replace("assembleDebug", "assembleRelease")
            .replace("flutter build apk --debug", "flutter build apk --release")
            .replace("outputs/apk/debug", "outputs/apk/release")
    }

    private fun injectAutoVersionBumpStep(yamlText: String): String {
        if (yamlText.contains("Auto Bump Version (+0.0.1)")) return yamlText
        val lines = yamlText.lines().toMutableList()

        ensureContentsWritePermission(lines)

        val stepsIdx = lines.indexOfFirst { it.trim() == "steps:" }
        if (stepsIdx == -1) return lines.joinToString("\n")

        var firstStepIdx = -1
        var stepIndent = "      "
        for (i in (stepsIdx + 1) until lines.size) {
            val trimmed = lines[i].trimStart()
            if (trimmed.startsWith("- ")) {
                firstStepIdx = i
                stepIndent = lines[i].substring(0, lines[i].length - trimmed.length)
                break
            }
        }
        if (firstStepIdx == -1) return lines.joinToString("\n")

        var insertIdx = firstStepIdx
        val checkoutIdx = (firstStepIdx until lines.size).firstOrNull {
            lines[it].contains("actions/checkout")
        }
        if (checkoutIdx != null) {
            insertIdx = checkoutIdx + 1
            while (insertIdx < lines.size) {
                val l = lines[insertIdx]
                val trimmed = l.trimStart()
                val leading = l.length - trimmed.length
                if (trimmed.startsWith("- ") && leading <= stepIndent.length) break
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && leading < stepIndent.length) break
                insertIdx++
            }
        }

        val q = "\""
        val bumpStep = listOf(
            "${stepIndent}- name: Auto Bump Version (+0.0.1)",
            "${stepIndent}  run: |",
            "${stepIndent}    python3 - << 'PY'",
            "${stepIndent}    import os, re",
            "${stepIndent}    def bump_ver(v):",
            "${stepIndent}        parts = [int(x) for x in v.split('.')]",
            "${stepIndent}        while len(parts) < 3: parts.append(0)",
            "${stepIndent}        parts[-1] += 1",
            "${stepIndent}        return '.'.join(str(x) for x in parts)",
            "${stepIndent}    for p in ['app/build.gradle.kts', 'app/build.gradle']:",
            "${stepIndent}        if os.path.exists(p):",
            "${stepIndent}            t = open(p).read()",
            "${stepIndent}            t = re.sub(r'(versionCode\\s*=?\\s*)(\\d+)', lambda m: m.group(1) + str(int(m.group(2)) + 1), t, count=1)",
            "${stepIndent}            t = re.sub(r'(versionName\\s*=?\\s*[\\x22\\x27])([0-9]+(?:\\.[0-9]+)*)([\\x22\\x27])', lambda m: m.group(1) + bump_ver(m.group(2)) + m.group(3), t, count=1)",
            "${stepIndent}            open(p, 'w').write(t)",
            "${stepIndent}    if os.path.exists('pubspec.yaml'):",
            "${stepIndent}        t = open('pubspec.yaml').read()",
            "${stepIndent}        t = re.sub(r'^(version:\\s*)([0-9]+(?:\\.[0-9]+)*)\\+(\\d+)', lambda m: m.group(1) + bump_ver(m.group(2)) + '+' + str(int(m.group(3)) + 1), t, count=1, flags=re.M)",
            "${stepIndent}        open('pubspec.yaml', 'w').write(t)",
            "${stepIndent}    PY",
            "${stepIndent}    git config user.name ${q}BuildBox${q} && git config user.email ${q}buildbox@users.noreply.github.com${q}",
            "${stepIndent}    git add -A && (git commit -m ${q}chore: bump version (+0.0.1) [skip ci]${q} && git push || true)"
        )
        lines.addAll(insertIdx, bumpStep)
        return lines.joinToString("\n")
    }

    private fun ensureContentsWritePermission(lines: MutableList<String>) {
        val permIdx = lines.indexOfFirst { it.trimStart().startsWith("permissions:") }
        if (permIdx == -1) {
            val jobsIdx = lines.indexOfFirst { it.trim() == "jobs:" }
            val permLines = listOf("permissions:", "  contents: write", "")
            if (jobsIdx != -1) {
                lines.addAll(jobsIdx, permLines)
            } else {
                lines.addAll(0, permLines)
            }
            return
        }
        val contentsReadIdx = lines.indexOfFirst {
            it.trim().matches(Regex("^contents:\\s*read$"))
        }
        if (contentsReadIdx != -1) {
            lines[contentsReadIdx] = lines[contentsReadIdx].replace(Regex("contents:\\s*read"), "contents: write")
        } else if (lines.none { it.trim().startsWith("contents:") }) {
            val indent = lines[permIdx].takeWhile { it == ' ' || it == '\t' } + "  "
            lines.add(permIdx + 1, "${indent}contents: write")
        }
    }

    private fun injectGitHubReleaseStep(yamlText: String): String {
        val lines = yamlText.lines().toMutableList()
        ensureContentsWritePermission(lines)
        val normalizedYaml = lines.joinToString("\n")
        if (normalizedYaml.contains("Publish APK to GitHub Releases")) {
            return normalizedYaml.replace(
                "gh release create \"\$TAG\" \"\$APK_FILE\" --title \"BuildBox \$TAG\" --notes \"تم النشر تلقائياً عبر BuildBox\" || true",
                "if [ -s .github/RELEASE_NOTES.md ]; then gh release create \"\$TAG\" \"\$APK_FILE\" --title \"BuildBox \$TAG\" --notes-file .github/RELEASE_NOTES.md || true; else gh release create \"\$TAG\" \"\$APK_FILE\" --title \"BuildBox \$TAG\" --generate-notes || gh release create \"\$TAG\" \"\$APK_FILE\" --title \"BuildBox \$TAG\" --notes \"تم النشر تلقائياً عبر BuildBox\" || true; fi"
            )
        }

        val stepsIdx = lines.indexOfFirst { it.trim() == "steps:" }
        if (stepsIdx == -1) return lines.joinToString("\n")

        var stepIndent = "      "
        for (i in (stepsIdx + 1) until lines.size) {
            val trimmed = lines[i].trimStart()
            if (trimmed.startsWith("- ")) {
                stepIndent = lines[i].substring(0, lines[i].length - trimmed.length)
                break
            }
        }

        val q = "\""
        val releaseStep = listOf(
            "${stepIndent}- name: Publish APK to GitHub Releases",
            "${stepIndent}  if: success()",
            "${stepIndent}  env:",
            "${stepIndent}    GH_TOKEN: \${{ github.token }}",
            "${stepIndent}  run: |",
            "${stepIndent}    APK_FILE=\$(find . -type f -name '*.apk' \\( -path '*/outputs/apk/*' -o -path '*/outputs/flutter-apk/*' \\) | head -n 1)",
            "${stepIndent}    if [ -n ${q}\$APK_FILE${q} ]; then",
            "${stepIndent}      TAG=${q}v1.0.\${{ github.run_number }}${q}",
            "${stepIndent}      if [ -s .github/RELEASE_NOTES.md ]; then",
            "${stepIndent}        gh release create ${q}\$TAG${q} ${q}\$APK_FILE${q} --title ${q}BuildBox \$TAG${q} --notes-file .github/RELEASE_NOTES.md || true",
            "${stepIndent}      else",
            "${stepIndent}        gh release create ${q}\$TAG${q} ${q}\$APK_FILE${q} --title ${q}BuildBox \$TAG${q} --generate-notes || gh release create ${q}\$TAG${q} ${q}\$APK_FILE${q} --title ${q}BuildBox \$TAG${q} --notes ${q}تم النشر تلقائياً عبر BuildBox${q} || true",
            "${stepIndent}      fi",
            "${stepIndent}    fi"
        )
        lines.addAll(releaseStep)
        return lines.joinToString("\n")
    }

    private suspend fun ensureDefaultKeystoresExist() {
        val existing = keystoreDao.observeAll().first()
        if (existing.isEmpty()) {
            val generatedPass = preferences.getOrCreateDefaultKeystorePassword {
                KeystoreGenerator.generateStrongPassword()
            }
            val generated = KeystoreGenerator.generatePkcs12Keystore(
                context = context,
                fileName = "buildbox-upload.jks",
                alias = "upload",
                password = generatedPass,
                validityYears = 25
            )
            keystoreDao.upsert(
                KeystoreEntity(
                    id = "ks-default",
                    fileName = "buildbox-upload.jks",
                    alias = "upload",
                    validityYears = 25,
                    createdAtLabel = generated.createdLabel,
                    filePath = generated.filePath,
                    sha256Fingerprint = generated.sha256Fingerprint,
                    isSelected = true
                )
            )
        }
    }

    private fun readZipEntries(uri: Uri): Map<String, ByteArray> {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            when (val res = ZipSafetyValidator.readValidatedEntries(input)) {
                is ZipSafetyValidator.ValidationResult.Success -> res.value
                is ZipSafetyValidator.ValidationResult.Failure -> throw IllegalStateException(res.message)
            }
        } ?: throw IllegalStateException("تعذّر قراءة ملف الـ ZIP المحدد.")
    }

    private fun stripCommonRootPrefix(paths: List<String>): List<String> {
        if (paths.isEmpty()) return paths
        val firstSegments = paths.map { it.substringBefore("/", "") }
        val candidate = firstSegments.first()
        if (candidate.isNotBlank() && paths.all { it.startsWith("$candidate/") }) {
            return paths.map { it.removePrefix("$candidate/") }
        }
        return paths
    }

    private fun shouldIgnoreZipEntry(path: String): Boolean {
        return path.isBlank() ||
            path.startsWith(".git/") ||
            path.contains("/.git/") ||
            path.startsWith("__MACOSX/") ||
            path.startsWith("build/") ||
            path.startsWith(".dart_tool/") ||
            path.startsWith(".gradle/") ||
            path.startsWith("node_modules/")
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }

    private fun mapRepoDtoToExploreItem(dto: com.example.data.remote.GitHubRepoDto): GitHubRepoItem {
        val rawLicense = dto.license?.spdxId?.takeIf { it.isNotBlank() && it != "NOASSERTION" }
            ?: dto.license?.name?.takeIf { it.isNotBlank() && it != "Other" }
            ?: ""
        return GitHubRepoItem(
            fullName = dto.fullName,
            name = dto.name,
            isPrivate = dto.private,
            language = dto.language ?: "Code",
            updatedLabel = formatIsoRelative(dto.updatedAt),
            defaultBranch = dto.defaultBranch,
            branches = listOf(dto.defaultBranch),
            description = dto.description.orEmpty(),
            starsCount = dto.stargazersCount,
            forksCount = dto.forksCount,
            licenseName = rawLicense,
            topics = dto.topics.take(5),
            archived = dto.archived,
            htmlUrl = dto.htmlUrl.ifBlank { "https://github.com/${dto.fullName}" }
        )
    }

    suspend fun exploreGitHubRepositories(
        query: String,
        filterKey: String,
        sortBy: String,
        page: Int = 1
    ): Result<Pair<List<GitHubRepoItem>, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
            val authHeader = token?.let { "Bearer $it" }

            if (filterKey == "MY_REPOS") {
                if (authHeader == null) {
                    error("سجّل دخولك إلى GitHub لعرض مستودعاتك الخاصة.")
                }
                val resp = gitHubApi.getUserRepos(authHeader = authHeader, perPage = 80)
                if (!resp.isSuccessful) {
                    error(GitHubErrorMapper.mapHttpFailure(resp.code(), "جلب مستودعاتك", resp.headers()).userMessage)
                }
                val q = query.trim()
                val items = resp.body().orEmpty()
                    .filter { dto ->
                        q.isBlank() ||
                            dto.fullName.contains(q, ignoreCase = true) ||
                            dto.description.orEmpty().contains(q, ignoreCase = true) ||
                            dto.language.orEmpty().contains(q, ignoreCase = true)
                    }
                    .let { list ->
                        if (sortBy == "stars") list.sortedByDescending { it.stargazersCount }
                        else list.sortedByDescending { it.updatedAt.orEmpty() }
                    }
                    .map(::mapRepoDtoToExploreItem)
                return@runCatching Pair(items, false)
            }

            val trimmed = query.trim()
            val qualifier = when (filterKey) {
                "ANDROID" -> "topic:android"
                "FLUTTER" -> "topic:flutter"
                "KOTLIN" -> "language:kotlin"
                "PYTHON" -> "language:python"
                "WEB" -> "language:typescript OR language:javascript"
                else -> "stars:>200"
            }
            val finalQuery = when {
                trimmed.isNotBlank() && filterKey != "TRENDING" && filterKey != "ALL" -> "$trimmed $qualifier"
                trimmed.isNotBlank() -> trimmed
                filterKey == "TRENDING" -> "stars:>500"
                else -> qualifier
            }

            val perPage = 25
            val resp = gitHubApi.searchRepositories(
                authHeader = authHeader,
                query = finalQuery,
                sort = if (sortBy == "updated") "updated" else "stars",
                order = "desc",
                perPage = perPage,
                page = page.coerceAtLeast(1)
            )
            if (!resp.isSuccessful) {
                error(GitHubErrorMapper.mapHttpFailure(resp.code(), "البحث في GitHub", resp.headers()).userMessage)
            }
            val body = resp.body()
            val items = body?.items.orEmpty().map(::mapRepoDtoToExploreItem)
            val totalCount = body?.totalCount ?: items.size
            val hasMore = items.size >= perPage && (page * perPage) < totalCount && page < 10
            Pair(items, hasMore)
        }
    }

    suspend fun fetchRepoReadme(
        repoFullName: String,
        branch: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val parts = repoFullName.split("/")
            if (parts.size != 2) error("اسم المستودع غير صالح.")
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
            val authHeader = token?.let { "Bearer $it" }
            val resp = gitHubApi.getRepoReadme(
                authHeader = authHeader,
                owner = parts[0],
                repo = parts[1],
                ref = branch.ifBlank { "main" }
            )
            if (resp.code() == 404) return@runCatching ""
            if (!resp.isSuccessful) {
                error(GitHubErrorMapper.mapHttpFailure(resp.code(), "قراءة README", resp.headers()).userMessage)
            }
            val rawBase64 = resp.body()?.content.orEmpty().replace("\n", "").replace("\r", "")
            if (rawBase64.isBlank()) return@runCatching ""
            val decoded = String(android.util.Base64.decode(rawBase64, android.util.Base64.DEFAULT), Charsets.UTF_8)
            if (decoded.length > 24000) decoded.take(24000) + "\n\n... (تم اختصار المعاينة)" else decoded
        }
    }


    suspend fun fetchRepoFileText(
        repoFullName: String,
        path: String,
        branch: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val parts = repoFullName.split("/")
            if (parts.size != 2) error("اسم المستودع غير صالح.")
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
            val authHeader = token?.let { "Bearer $it" }
            val cleanPath = path.trim().trimStart('/')
            val resp = gitHubApi.getFileContent(
                authHeader = authHeader,
                owner = parts[0],
                repo = parts[1],
                path = cleanPath,
                ref = branch.ifBlank { "main" }
            )
            if (!resp.isSuccessful) {
                error(GitHubErrorMapper.mapHttpFailure(resp.code(), "قراءة الملف", resp.headers()).userMessage)
            }
            val rawBase64 = resp.body()?.content.orEmpty().replace("\n", "").replace("\r", "")
            if (rawBase64.isBlank()) return@runCatching ""
            val decoded = String(android.util.Base64.decode(rawBase64, android.util.Base64.DEFAULT), Charsets.UTF_8)
            if (decoded.length > 30000) decoded.take(30000) + "\n\n... (تم اختصار المعاينة)" else decoded
        }
    }

    suspend fun listRepoDirectory(
        repoFullName: String,
        path: String,
        branch: String
    ): Result<List<com.example.data.model.GitHubRepoTreeEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val parts = repoFullName.split("/")
            if (parts.size != 2) error("اسم المستودع غير صالح.")
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
            val authHeader = token?.let { "Bearer $it" }
            val cleanPath = path.trim().trim('/')
            val resp = gitHubApi.listRepoContents(
                authHeader = authHeader,
                owner = parts[0],
                repo = parts[1],
                path = cleanPath,
                ref = branch.ifBlank { "main" }
            )
            if (!resp.isSuccessful) {
                error(GitHubErrorMapper.mapHttpFailure(resp.code(), "تصفح ملفات المستودع", resp.headers()).userMessage)
            }
            resp.body().orEmpty()
                .map { entry ->
                    com.example.data.model.GitHubRepoTreeEntry(
                        name = entry.name,
                        path = entry.path,
                        type = entry.type,
                        sizeBytes = entry.size
                    )
                }
                .sortedWith(compareBy<com.example.data.model.GitHubRepoTreeEntry> { it.type != "dir" }.thenBy { it.name.lowercase() })
        }
    }

    suspend fun downloadRepoZipToDownloads(
        repoFullName: String,
        branch: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
            val parts = repoFullName.split("/")
            if (parts.size != 2) error("اسم المستودع غير صالح.")
            val safeBranch = branch.ifBlank { "main" }
            val safeName = parts[1].replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = "${safeName}-${safeBranch.replace("/", "_")}.zip"

            val reqBuilder = Request.Builder()
                .url("https://api.github.com/repos/${parts[0]}/${parts[1]}/zipball/$safeBranch")
                .header("Accept", "application/vnd.github+json")
            if (token != null) {
                reqBuilder.header("Authorization", "Bearer $token")
            }

            // Follow redirect without leaking Authorization header to CDN
            val initialResp = noRedirectClient.newCall(reqBuilder.build()).execute()
            val streamResp = initialResp.use { resp ->
                if (resp.code in 300..399) {
                    val loc = resp.header("Location") ?: error("رابط التنزيل غير متاح.")
                    val cdnReq = Request.Builder().url(loc).build()
                    downloadClient.newCall(cdnReq).execute()
                } else if (resp.isSuccessful) {
                    val tempBytes = resp.body?.bytes() ?: error("ملف التنزيل فارغ.")
                    return@runCatching saveZipBytesToDownloads(fileName, tempBytes)
                } else {
                    error(GitHubErrorMapper.mapHttpFailure(resp.code, "تنزيل المشروع", resp.headers).userMessage)
                }
            }

            streamResp.use { resp ->
                if (!resp.isSuccessful) {
                    error("تعذّر تنزيل أرشيف المشروع (${resp.code}).")
                }
                val body = resp.body ?: error("ملف التنزيل فارغ.")
                saveZipStreamToDownloads(fileName, body.byteStream())
            }
        }
    }

    private fun saveZipBytesToDownloads(fileName: String, bytes: ByteArray): String {
        return saveZipStreamToDownloads(fileName, bytes.inputStream())
    }

    private fun saveZipStreamToDownloads(fileName: String, input: java.io.InputStream): String {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/BuildBox")
            }
            val uri = context.contentResolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                values
            ) ?: error("تعذّر إنشاء الملف في مجلد التنزيلات.")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                input.use { it.copyTo(out, bufferSize = 32 * 1024) }
            } ?: error("تعذّر الكتابة في مجلد التنزيلات.")
            return "Downloads/BuildBox/$fileName"
        } else {
            val dir = java.io.File(
                context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS),
                "BuildBox"
            ).apply { mkdirs() }
            val outFile = java.io.File(dir, fileName)
            outFile.outputStream().use { out ->
                input.use { it.copyTo(out, bufferSize = 32 * 1024) }
            }
            return outFile.absolutePath
        }
    }

    suspend fun getBuildRunById(id: String): BuildRunEntity? = withContext(Dispatchers.IO) {
        buildRunDao.getById(id)
    }

    suspend fun stageZipToCache(zipUri: Uri): Result<java.io.File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = java.io.File(context.cacheDir, "pending_uploads").apply { mkdirs() }
            val target = java.io.File(dir, "upload_${java.util.UUID.randomUUID()}.zip")
            context.contentResolver.openInputStream(zipUri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: error("تعذّر فتح ملف الـ ZIP المحدد.")
            if (target.length() <= 0L) {
                target.delete()
                error("ملف الـ ZIP فارغ.")
            }
            target
        }
    }

    suspend fun reconcileRunningBuildsInBackground(): BackgroundReconcileOutcome = withContext(Dispatchers.IO) {
        val runningRuns = buildRunDao.getByStatus(BuildStatus.RUNNING).take(5)
        if (runningRuns.isEmpty()) {
            runCatching { BuildMonitorScheduler.cancel(context) }
            return@withContext BackgroundReconcileOutcome.IDLE
        }

        val auth = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }?.let { "Bearer $it" } ?: return@withContext BackgroundReconcileOutcome.STILL_RUNNING
        var anyStillRunning = false

        for (current in runningRuns) {
            val parts = current.repoFullName.split("/")
            if (parts.size != 2) continue
            val (owner, repoName) = parts[0] to parts[1]

            val runsResp = runCatching { gitHubApi.listWorkflowRuns(auth, owner, repoName, 10) }.getOrNull()
            if (runsResp == null) {
                anyStillRunning = true
                continue
            }
            if (runsResp.code() == 401) {
                return@withContext BackgroundReconcileOutcome.IDLE
            }
            if (runsResp.code() == 403 || runsResp.code() == 429) {
                anyStillRunning = true
                continue
            }

            val ghRun = selectCorrelatedRun(current, runsResp.body()?.workflowRuns.orEmpty())
            if (ghRun == null) {
                anyStillRunning = true
                continue
            }

            val jobsResp = runCatching {
                gitHubApi.listWorkflowRunJobs(auth, owner, repoName, ghRun.id)
            }.getOrNull()
            val jobs = jobsResp?.body()?.jobs.orEmpty()
            val targetJob = jobs.firstOrNull { it.conclusion == "failure" } ?: jobs.firstOrNull()
            val steps = targetJob?.steps.orEmpty()
            val completedSteps = steps.count { it.status == "completed" }
            val totalSteps = steps.size.coerceAtLeast(6)
            val pct = if (ghRun.status == "completed") 100 else ((completedSteps.toFloat() / totalSteps) * 95f).toInt().coerceIn(10, 95)

            val mappedStatus = when {
                ghRun.status != "completed" -> BuildStatus.RUNNING
                ghRun.conclusion == "success" -> BuildStatus.SUCCESS
                ghRun.conclusion == "cancelled" -> BuildStatus.CANCELLED
                else -> BuildStatus.FAILED
            }

            if (mappedStatus == BuildStatus.RUNNING) {
                anyStillRunning = true
                buildRunDao.upsert(
                    current.copy(
                        githubRunId = ghRun.id,
                        runNumber = ghRun.runNumber,
                        commitSha = ghRun.headSha.take(7).ifEmpty { current.commitSha },
                        progressPercent = pct,
                        currentStepIndex = completedSteps.coerceIn(0, 5)
                    )
                )
                continue
            }

            val stepLines = steps.joinToString("\n") { step ->
                val tag = when (step.conclusion) {
                    "success" -> "تم"
                    "failure" -> "خطأ"
                    else -> if (step.status == "in_progress") "جاري" else "انتظار"
                }
                "[$tag] ${step.name}"
            }.ifBlank { current.logsText }

            var detailedLogs = stepLines
            if (mappedStatus == BuildStatus.FAILED && targetJob != null) {
                val fullLogs = fetchFullJobLogs(auth, owner, repoName, targetJob.id)
                if (!fullLogs.isNullOrBlank()) {
                    detailedLogs = stepLines + "\n--- سجل البناء الكامل ---\n" + fullLogs
                }
            }

            var downloadUrl = current.artifactDownloadUrl
            var artifactSize = current.artifactSizeMb
            if (mappedStatus == BuildStatus.SUCCESS) {
                val artResp = runCatching { gitHubApi.listRunArtifacts(auth, owner, repoName, ghRun.id) }.getOrNull()
                val firstArt = artResp?.body()?.artifacts?.firstOrNull()
                if (firstArt != null) {
                    downloadUrl = firstArt.archiveDownloadUrl
                    val mb = firstArt.sizeInBytes / (1024.0 * 1024.0)
                    artifactSize = String.format(java.util.Locale.US, "%.1f MB", mb.coerceAtLeast(0.1))
                }
            }

            val updated = current.copy(
                githubRunId = ghRun.id,
                runNumber = ghRun.runNumber,
                commitSha = ghRun.headSha.take(7).ifEmpty { current.commitSha },
                status = mappedStatus,
                progressPercent = 100,
                currentStepIndex = completedSteps.coerceIn(0, 5),
                artifactDownloadUrl = downloadUrl,
                artifactSizeMb = artifactSize,
                logsText = detailedLogs,
                finishedAtMillis = System.currentTimeMillis(),
                errorHeadline = if (mappedStatus == BuildStatus.FAILED) "فشل البناء على GitHub Actions" else null,
                errorDetail = if (mappedStatus == BuildStatus.FAILED) "انتهت المحاولة رقم #${ghRun.runNumber} بالحالة '${ghRun.conclusion}'." else null,
                errorSuggestion = if (mappedStatus == BuildStatus.FAILED) "افحص سجل الخطوات أو تأكد من توافق إعدادات Gradle/Flutter في المشروع." else null
            )
            buildRunDao.upsert(updated)

            if (mappedStatus == BuildStatus.SUCCESS && preferences.notifyBuildFinished.first()) {
                showBuildResultNotification(context, updated.projectName, success = true, runNumber = updated.runNumber)
            } else if (mappedStatus == BuildStatus.FAILED && preferences.notifyBuildFailed.first()) {
                showBuildResultNotification(context, updated.projectName, success = false, runNumber = updated.runNumber)
            }
        }

        if (anyStillRunning) {
            BackgroundReconcileOutcome.STILL_RUNNING
        } else {
            runCatching { BuildMonitorScheduler.cancel(context) }
            BackgroundReconcileOutcome.COMPLETED_ALL
        }
    }

    private fun fetchFullJobLogs(auth: String, owner: String, repo: String, jobId: Long): String? {
        return runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$owner/$repo/actions/jobs/$jobId/logs")
                .header("Authorization", auth)
                .header("Accept", "application/vnd.github+json")
                .build()
            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body ?: return@runCatching null
                val maxKeepBytes = 256 * 1024
                val maxReadBytes = 2 * 1024 * 1024
                val buffer = ByteArray(8192)
                var totalRead = 0
                val ring = java.io.ByteArrayOutputStream()
                body.byteStream().use { input ->
                    while (totalRead < maxReadBytes) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalRead += read
                        ring.write(buffer, 0, read)
                        if (ring.size() > maxKeepBytes * 2) {
                            val current = ring.toByteArray()
                            ring.reset()
                            ring.write(current, current.size - maxKeepBytes, maxKeepBytes)
                        }
                    }
                }
                val rawBytes = ring.toByteArray()
                val text = if (rawBytes.size > maxKeepBytes) {
                    String(rawBytes, rawBytes.size - maxKeepBytes, maxKeepBytes, Charsets.UTF_8)
                } else {
                    String(rawBytes, Charsets.UTF_8)
                }
                if (text.length > 120_000) text.takeLast(120_000) else text
            }
        }.getOrNull()
    }

    suspend fun refreshFailedRunLogs(run: BuildRunEntity): Result<BuildRunEntity> = withContext(Dispatchers.IO) {
        val runId = run.githubRunId
            ?: return@withContext Result.failure(IllegalStateException("لا يوجد معرف تشغيل GitHub لهذه المحاولة."))
        val parts = run.repoFullName.split("/")
        if (parts.size != 2) {
            return@withContext Result.failure(IllegalStateException("اسم المستودع غير صالح."))
        }
        val auth = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))

        val (owner, repoName) = parts[0] to parts[1]
        val jobsResp = runCatching { gitHubApi.listWorkflowRunJobs(auth, owner, repoName, runId) }.getOrNull()
        val jobs = jobsResp?.body()?.jobs.orEmpty()
        val failedJob = jobs.firstOrNull { it.conclusion == "failure" } ?: jobs.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("تعذّر العثور على سجل الوظيفة في GitHub Actions."))

        val stepLines = failedJob.steps.joinToString("\n") { step ->
            val tag = when (step.conclusion) {
                "success" -> "تم"
                "failure" -> "خطأ"
                "skipped" -> "تخطي"
                else -> if (step.status == "in_progress") "جاري" else "انتظار"
            }
            "[$tag] ${step.name}"
        }

        val fullLogs = fetchFullJobLogs(auth, owner, repoName, failedJob.id)
            ?: return@withContext Result.failure(IllegalStateException("السجل الكامل غير متاح أو انتهت صلاحيته على GitHub."))

        val mergedLogs = if (stepLines.isNotBlank()) {
            "$stepLines\n--- سجل البناء الكامل ---\n$fullLogs"
        } else {
            fullLogs
        }

        val updated = run.copy(logsText = mergedLogs)
        buildRunDao.upsert(updated)
        Result.success(updated)
    }

    private fun showBuildResultNotification(
        context: Context,
        projectName: String,
        success: Boolean,
        runNumber: Int
    ) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager ?: return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "buildbox_builds",
                "تنبيهات البناء",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        val intent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context,
            runNumber,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (success) "اكتمل بناء $projectName ✅" else "فشل بناء $projectName ❌"
        val body = if (success) "المحاولة #$runNumber جاهزة للتنزيل والتثبيت." else "المحاولة #$runNumber فشلت. افتح التطبيق لعرض السجل الكامل."
        val notification = androidx.core.app.NotificationCompat.Builder(context, "buildbox_builds")
            .setSmallIcon(com.example.R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        runCatching {
            androidx.core.app.NotificationManagerCompat.from(context).notify(runNumber, notification)
        }
    }

    fun showAppUpdateNotification(latestTag: String, releaseTitle: String) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager ?: return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "buildbox_updates",
                "تحديثات BuildBox",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pendingIntent = if (launchIntent != null) {
            android.app.PendingIntent.getActivity(
                context,
                9901,
                launchIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        val notification = androidx.core.app.NotificationCompat.Builder(context, "buildbox_updates")
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("تحديث جديد متاح لـ BuildBox ($latestTag)")
            .setContentText(releaseTitle.ifBlank { "اضغط لفتح التطبيق وتثبيت الإصدار الجديد من GitHub Releases." })
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
            .build()

        runCatching {
            androidx.core.app.NotificationManagerCompat.from(context).notify(9901, notification)
        }
    }

    private fun formatIsoRelative(iso: String?): String {
        if (iso.isNullOrBlank()) return "محدّث مؤخراً"
        return "آخر تحديث ${iso.take(10)}"
    }

    private fun formatElapsed(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }

    enum class PagesBuildMode { AUTO, STATIC_HTML, NODE_BUILD }

    data class GitHubPagesDeployResult(
        val repoFullName: String,
        val pagesUrl: String,
        val status: String,
        val runId: Long?,
        val workflowHtmlUrl: String?
    )

    data class PagesLiveStatus(
        val pagesUrl: String?,
        val status: String,
        val workflowHtmlUrl: String?,
        val runId: Long?
    )

    suspend fun getGitHubPagesStatus(repoFullName: String, runId: Long? = null): Result<PagesLiveStatus> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val parts = repoFullName.split("/")
        if (parts.size != 2) return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صالح."))
        val owner = parts[0]
        val repo = parts[1]
        val auth = "Bearer $token"
        runCatching {
            val pagesInfo = runCatching { gitHubApi.getGitHubPagesInfo(auth, owner, repo).body() }.getOrNull()
            val runs = runCatching {
                gitHubApi.listWorkflowRuns(auth, owner, repo, perPage = 8).body()?.workflowRuns.orEmpty()
            }.getOrDefault(emptyList())

            val matchedRun = (if (runId != null) runs.firstOrNull { it.id == runId } else null)
                ?: runs.firstOrNull {
                    it.path.endsWith("deploy-pages.yml") ||
                        it.name.contains("Pages", ignoreCase = true) ||
                        it.headBranch == "gh-pages"
                }

            val computedStatus = when {
                matchedRun != null && matchedRun.status == "completed" && matchedRun.conclusion == "success" -> "deployed"
                matchedRun != null && matchedRun.status == "completed" -> "failed"
                matchedRun != null -> matchedRun.status
                pagesInfo?.status == "built" -> "deployed"
                pagesInfo?.status == "errored" -> "failed"
                pagesInfo?.status == "building" -> "in_progress"
                pagesInfo?.status != null -> pagesInfo.status
                else -> "queued"
            }

            PagesLiveStatus(
                pagesUrl = pagesInfo?.htmlUrl?.takeIf { it.isNotBlank() },
                status = computedStatus,
                workflowHtmlUrl = matchedRun?.htmlUrl?.takeIf { it.isNotBlank() },
                runId = matchedRun?.id ?: runId
            )
        }
    }

    suspend fun deployGitHubPagesSite(
        fileUri: Uri,
        fileName: String,
        createNewRepo: Boolean,
        newRepoName: String,
        existingRepoFullName: String,
        isPrivate: Boolean,
        buildMode: PagesBuildMode,
        onStepProgress: (String) -> Unit
    ): Result<GitHubPagesDeployResult> = withContext(Dispatchers.IO) {
        val token = preferences.tokenFlow.first()
            ?: return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول إلى GitHub أولاً."))
        val auth = "Bearer $token"

        runCatching {
            onStepProgress("جاري قراءة ملفات الموقع من الهاتف...")
            val lowerName = fileName.lowercase()
            val filesToUpload: MutableMap<String, ByteArray> = if (lowerName.endsWith(".html") || lowerName.endsWith(".htm")) {
                val bytes = context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("تعذّر قراءة ملف HTML المختار.")
                mutableMapOf("index.html" to bytes)
            } else {
                val entries = readZipEntries(fileUri)
                if (entries.isEmpty()) {
                    throw IllegalStateException("ملف الـ ZIP فارغ أو لا يحتوي على ملفات موقع صالحة.")
                }
                entries.toMutableMap()
            }

            val isStaticSite = buildMode == PagesBuildMode.STATIC_HTML ||
                (buildMode == PagesBuildMode.AUTO && !filesToUpload.containsKey("package.json"))
            val useLegacyBranchMode = !createNewRepo && isStaticSite
            if (!filesToUpload.containsKey(".nojekyll")) {
                filesToUpload[".nojekyll"] = ByteArray(0)
            }
            if (!useLegacyBranchMode) {
                filesToUpload[".github/workflows/deploy-pages.yml"] = generatePagesWorkflowYaml(
                    mode = buildMode,
                    pushToBranchInsteadOfEnv = !createNewRepo
                ).toByteArray(Charsets.UTF_8)
            }

            val owner: String
            val repo: String
            val targetBranch: String
            val baseCommitSha: String
            val useBaseTree: String?

            if (createNewRepo) {
                val cleanName = newRepoName.trim()
                    .replace(Regex("[^a-zA-Z0-9._-]"), "-")
                    .trim('-')
                    .ifBlank { "buildbox-site-${System.currentTimeMillis() % 10000}" }
                onStepProgress("جاري إنشاء المستودع $cleanName على GitHub...")
                val createResp = gitHubApi.createRepository(
                    authHeader = auth,
                    body = CreateRepoRequestDto(
                        name = cleanName,
                        description = "Static/Web site built & deployed with BuildBox Pages",
                        private = isPrivate,
                        autoInit = true
                    )
                )
                if (!createResp.isSuccessful) {
                    val err = createResp.errorBody()?.string().orEmpty()
                    throw IllegalStateException("فشل إنشاء المستودع (${createResp.code()}): $err")
                }
                val created = createResp.body() ?: throw IllegalStateException("لم يرجع GitHub بيانات المستودع الجديد.")
                val fullParts = created.fullName.split("/")
                owner = fullParts[0]
                repo = fullParts[1]
                targetBranch = created.defaultBranch.ifBlank { "main" }
                delay(1500L)
                val refResp = gitHubApi.getBranchRef(auth, owner, repo, targetBranch)
                baseCommitSha = refResp.body()?.obj?.sha
                    ?: throw IllegalStateException("تعذّر الوصول إلى الفرع $targetBranch")
                useBaseTree = gitHubApi.getGitCommit(auth, owner, repo, baseCommitSha).body()?.tree?.sha
            } else {
                val parts = existingRepoFullName.split("/")
                if (parts.size != 2) throw IllegalArgumentException("يرجى اختيار مستودع صالح.")
                owner = parts[0]
                repo = parts[1]
                val repoInfo = gitHubApi.getRepository(auth, owner, repo).body()
                val defaultBranch = repoInfo?.defaultBranch?.ifBlank { "main" } ?: "main"
                targetBranch = "gh-pages"
                useBaseTree = null // Clean isolated tree for website so Android workflows on main never mix or trigger

                onStepProgress("جاري تجهيز فرع الموقع المعزول (gh-pages)...")
                val ghPagesRef = gitHubApi.getBranchRef(auth, owner, repo, targetBranch)
                if (ghPagesRef.isSuccessful && ghPagesRef.body()?.obj?.sha != null) {
                    baseCommitSha = ghPagesRef.body()!!.obj.sha
                } else {
                    val mainRef = gitHubApi.getBranchRef(auth, owner, repo, defaultBranch)
                    val mainSha = mainRef.body()?.obj?.sha
                        ?: throw IllegalStateException("تعذّر الوصول إلى الفرع الرئيسي $defaultBranch")
                    val createRefResp = gitHubApi.createGitRef(
                        authHeader = auth,
                        owner = owner,
                        repo = repo,
                        body = CreateRefRequestDto(ref = "refs/heads/$targetBranch", sha = mainSha)
                    )
                    if (!createRefResp.isSuccessful) {
                        throw IllegalStateException("فشل إنشاء فرع gh-pages (${createRefResp.code()})")
                    }
                    baseCommitSha = mainSha
                }
            }

            val newTreeSha = uploadFilesFastAndCreateTree(
                auth = auth,
                owner = owner,
                repo = repo,
                baseTreeSha = useBaseTree,
                filesToUpload = filesToUpload,
                progressPrefix = "جاري رفع ملفات الموقع بسرعة",
                onStepProgress = onStepProgress
            )
            onStepProgress("جاري حفظ ملفات الموقع في الفرع $targetBranch...")

            val commitResp = gitHubApi.createCommit(
                authHeader = auth,
                owner = owner,
                repo = repo,
                body = CreateCommitRequestDto(
                    message = "deploy: publish website to GitHub Pages via BuildBox",
                    tree = newTreeSha,
                    parents = listOf(baseCommitSha)
                )
            )
            val newCommitSha = commitResp.body()?.sha ?: throw IllegalStateException("فشل إنشاء الـ Commit")

            val updateRef = gitHubApi.updateBranchRef(
                authHeader = auth,
                owner = owner,
                repo = repo,
                branch = targetBranch,
                body = UpdateRefRequestDto(sha = newCommitSha, force = true)
            )
            if (!updateRef.isSuccessful) {
                throw IllegalStateException("فشل تحديث الفرع $targetBranch (${updateRef.code()})")
            }

            onStepProgress("جاري تفعيل GitHub Pages للمستودع...")
            val pagesBuildType = if (useLegacyBranchMode || !createNewRepo) "legacy" else "workflow"
            val pagesSourceBranch = if (!createNewRepo && !useLegacyBranchMode) "gh-pages-site" else targetBranch
            val pagesReq = CreateGitHubPagesRequestDto(
                buildType = pagesBuildType,
                source = GitHubPagesSourceDto(branch = pagesSourceBranch, path = "/")
            )
            val pagesCreate = gitHubApi.createGitHubPages(
                authHeader = auth,
                owner = owner,
                repo = repo,
                body = pagesReq
            )
            if (!pagesCreate.isSuccessful) {
                gitHubApi.updateGitHubPages(
                    authHeader = auth,
                    owner = owner,
                    repo = repo,
                    body = pagesReq
                )
            }

            var pagesRun: WorkflowRunDto? = null
            if (!useLegacyBranchMode) {
                onStepProgress("جاري تشغيل بناء ونشر GitHub Pages...")
                delay(2500L)
                val pagesPushStarted = runCatching {
                    gitHubApi.listWorkflowRuns(auth, owner, repo, perPage = 5)
                        .body()?.workflowRuns.orEmpty()
                        .any { it.headSha == newCommitSha }
                }.getOrDefault(false)
                if (!pagesPushStarted) {
                    runCatching {
                        gitHubApi.dispatchWorkflow(
                            authHeader = auth,
                            owner = owner,
                            repo = repo,
                            workflowId = "deploy-pages.yml",
                            body = WorkflowDispatchRequestDto(ref = targetBranch)
                        )
                    }
                }

                delay(2000L)
                val runs = runCatching {
                    gitHubApi.listWorkflowRuns(auth, owner, repo, perPage = 8).body()?.workflowRuns.orEmpty()
                }.getOrDefault(emptyList())

                pagesRun = runs.firstOrNull {
                    it.path.endsWith("deploy-pages.yml") ||
                        it.name.contains("Pages", ignoreCase = true) ||
                        it.headBranch == "gh-pages"
                }
            } else {
                onStepProgress("جاري نشر الملفات الثابتة على GitHub Pages...")
                delay(2000L)
            }

            val pagesInfo = runCatching {
                gitHubApi.getGitHubPagesInfo(auth, owner, repo).body()
            }.getOrNull()

            val defaultPagesUrl = if (repo.equals("$owner.github.io", ignoreCase = true)) {
                "https://$owner.github.io/"
            } else {
                "https://$owner.github.io/$repo/"
            }
            val finalUrl = pagesInfo?.htmlUrl?.takeIf { it.isNotBlank() } ?: defaultPagesUrl
            val initialStatus = when {
                pagesRun != null && pagesRun.status == "completed" && pagesRun.conclusion == "success" -> "deployed"
                pagesRun != null && pagesRun.status == "completed" -> "failed"
                pagesRun != null -> pagesRun.status
                pagesInfo?.status == "built" -> "deployed"
                pagesInfo?.status == "errored" -> "failed"
                else -> "queued"
            }

            GitHubPagesDeployResult(
                repoFullName = "$owner/$repo",
                pagesUrl = finalUrl,
                status = initialStatus,
                runId = pagesRun?.id,
                workflowHtmlUrl = pagesRun?.htmlUrl
            )
        }
    }

    private fun generatePagesWorkflowYaml(mode: PagesBuildMode, pushToBranchInsteadOfEnv: Boolean = false): String {
        val buildBlock = when (mode) {
            PagesBuildMode.STATIC_HTML -> """
      - name: Prepare static site
        run: |
          mkdir -p _pages_out
          cp -r . _pages_out/ 2>/dev/null || true
          rm -rf _pages_out/.git _pages_out/.github _pages_out/_pages_out
"""
            PagesBuildMode.NODE_BUILD -> """
      - name: Setup Node.js
        uses: actions/setup-node@v4
        with:
          node-version: "20"

      - name: Install and build web app
        run: |
          if [ -f package-lock.json ]; then npm ci; else npm install; fi
          npm run build
          mkdir -p _pages_out
          if [ -d dist ]; then cp -r dist/* _pages_out/;
          elif [ -d build ]; then cp -r build/* _pages_out/;
          elif [ -d out ]; then cp -r out/* _pages_out/;
          elif [ -d _site ]; then cp -r _site/* _pages_out/;
          else cp -r . _pages_out/ && rm -rf _pages_out/node_modules _pages_out/.git _pages_out/.github; fi
"""
            PagesBuildMode.AUTO -> """
      - name: Setup Node.js (if package.json exists)
        if: hashFiles('package.json') != ''
        uses: actions/setup-node@v4
        with:
          node-version: "20"

      - name: Build website automatically
        run: |
          mkdir -p _pages_out
          if [ -f package.json ]; then
            if [ -f package-lock.json ]; then npm ci || npm install; else npm install; fi
            npm run build || true
            if [ -d dist ]; then cp -r dist/* _pages_out/;
            elif [ -d build ]; then cp -r build/* _pages_out/;
            elif [ -d out ]; then cp -r out/* _pages_out/;
            elif [ -d _site ]; then cp -r _site/* _pages_out/;
            else cp -r . _pages_out/ && rm -rf _pages_out/node_modules _pages_out/.git _pages_out/.github; fi
          else
            cp -r . _pages_out/ 2>/dev/null || true
            rm -rf _pages_out/.git _pages_out/.github _pages_out/_pages_out
          fi
"""
        }

        if (pushToBranchInsteadOfEnv) {
            return """name: Deploy to GitHub Pages

on:
  push:
    branches: ["gh-pages"]
  workflow_dispatch:

permissions:
  contents: write

concurrency:
  group: "pages"
  cancel-in-progress: false

jobs:
  build-and-deploy:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4
$buildBlock
      - name: Publish built site to gh-pages-site
        run: |
          cd _pages_out
          touch .nojekyll
          git init
          git config user.name "BuildBox Bot"
          git config user.email "bot@buildbox.app"
          git add -A
          git commit -m "deploy: built site"
          git push --force "https://x-access-token:${'$'}{{ secrets.GITHUB_TOKEN }}@github.com/${'$'}{{ github.repository }}.git" HEAD:refs/heads/gh-pages-site
"""
        }

        return """name: Deploy to GitHub Pages

on:
  push:
    branches: ["main", "master", "gh-pages"]
  workflow_dispatch:

permissions:
  contents: read
  pages: write
  id-token: write

concurrency:
  group: "pages"
  cancel-in-progress: false

jobs:
  build-and-deploy:
    environment:
      name: github-pages
      url: ${'$'}{{ steps.deployment.outputs.page_url }}
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4
$buildBlock
      - name: Setup Pages
        uses: actions/configure-pages@v5

      - name: Upload artifact
        uses: actions/upload-pages-artifact@v3
        with:
          path: './_pages_out'

      - name: Deploy to GitHub Pages
        id: deployment
        uses: actions/deploy-pages@v4
"""
    }

    suspend fun listRepositoriesForSigningSecrets(): Result<List<GitHubRepoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
                ?: error("سجّل دخولك إلى GitHub أولاً لعرض مستودعاتك.")
            val authHeader = "Bearer $token"
            val resp = gitHubApi.getUserRepos(authHeader = authHeader, perPage = 100)
            if (!resp.isSuccessful) {
                error(GitHubErrorMapper.mapHttpFailure(resp.code(), "جلب المستودعات", resp.headers()).userMessage)
            }
            resp.body().orEmpty()
                .sortedByDescending { it.updatedAt.orEmpty() }
                .map(::mapRepoDtoToExploreItem)
        }
    }

    suspend fun checkRepoSigningSecretStatus(
        repoFullName: String,
        secretName: String = "SIGNING_KEY_BASE64"
    ): Result<RepoSigningSecretStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
                ?: error("سجّل دخولك إلى GitHub أولاً.")
            val parts = repoFullName.trim().split("/")
            require(parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                "صيغة المستودع غير صحيحة. استخدم owner/repo"
            }
            val resp = gitHubApi.listActionsSecrets("Bearer $token", parts[0], parts[1])
            if (!resp.isSuccessful) {
                if (resp.code() == 403 || resp.code() == 404) {
                    error("تعذر قراءة أسرار المستودع (${resp.code()}): تأكد أن التوكن يملك صلاحية repo أو Secrets: Read & Write.")
                }
                error(GitHubErrorMapper.mapHttpFailure(resp.code(), "فحص أسرار المستودع", resp.headers()).userMessage)
            }
            val match = resp.body()?.secrets.orEmpty().firstOrNull { it.name.equals(secretName, ignoreCase = false) }
            RepoSigningSecretStatus(
                repoFullName = "${parts[0]}/${parts[1]}",
                secretName = secretName,
                exists = match != null,
                updatedAt = match?.updatedAt
            )
        }
    }

    suspend fun pushUnifiedSigningKeyToRepoSecret(
        repoFullName: String,
        secretName: String = "SIGNING_KEY_BASE64"
    ): Result<GitHubSecretSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val token = preferences.tokenFlow.first()?.takeIf { it.isNotBlank() }
                ?: error("سجّل دخولك إلى GitHub أولاً.")
            val parts = repoFullName.trim().split("/")
            require(parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                "صيغة المستودع غير صحيحة. استخدم owner/repo"
            }
            val owner = parts[0]
            val repoName = parts[1]
            val authHeader = "Bearer $token"

            val unifiedKey = ensureAccountUnifiedKeystore().getOrElse {
                error(it.message ?: "تعذر تجهيز مفتاح التوقيع الموحّد.")
            }
            val ksFile = File(unifiedKey.filePath)
            require(ksFile.exists() && ksFile.length() > 0L) {
                "ملف مفتاح التوقيع الموحّد غير موجود محلياً. قم بالمزامنة أولاً."
            }

            val base64KeystoreBytes = android.util.Base64.encodeToString(
                ksFile.readBytes(),
                android.util.Base64.NO_WRAP
            ).toByteArray(Charsets.UTF_8)

            val pkResp = gitHubApi.getActionsPublicKey(authHeader, owner, repoName)
            if (!pkResp.isSuccessful) {
                if (pkResp.code() == 403 || pkResp.code() == 404) {
                    error("تعذر جلب المفتاح العام للمستودع (${pkResp.code()}). تأكد من تفعيل Actions ومنح التوكن صلاحية Secrets: Read & Write.")
                }
                error(GitHubErrorMapper.mapHttpFailure(pkResp.code(), "جلب المفتاح العام للمستودع", pkResp.headers()).userMessage)
            }
            val publicKeyDto = pkResp.body() ?: error("استجابة فارغة للمفتاح العام للمستودع.")
            require(publicKeyDto.keyId.isNotBlank() && publicKeyDto.key.isNotBlank()) {
                "بيانات المفتاح العام للمستودع غير مكتملة."
            }

            val encryptedValue = GitHubSecretsCrypto.seal(
                plaintext = base64KeystoreBytes,
                recipientPublicKeyBase64 = publicKeyDto.key
            )
            base64KeystoreBytes.fill(0)

            val putResp = gitHubApi.createOrUpdateActionsSecret(
                authHeader = authHeader,
                owner = owner,
                repo = repoName,
                secretName = secretName,
                body = PutGitHubActionsSecretRequestDto(
                    encryptedValue = encryptedValue,
                    keyId = publicKeyDto.keyId
                )
            )
            if (!putResp.isSuccessful) {
                if (putResp.code() == 403 || putResp.code() == 404) {
                    error("رفض GitHub حفظ السر (${putResp.code()}). تأكد من صلاحية repo أو Secrets: Read & Write في التوكن.")
                }
                error(GitHubErrorMapper.mapHttpFailure(putResp.code(), "حفظ سر التوقيع", putResp.headers()).userMessage)
            }

            GitHubSecretSyncResult(
                repoFullName = "$owner/$repoName",
                secretName = secretName,
                createdNew = putResp.code() == 201
            )
        }
    }


    private fun computeGitBlobSha1(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1")
        val header = "blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8)
        digest.update(header)
        digest.update(bytes)
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isInlineTextCandidate(path: String, bytes: ByteArray): Boolean {
        if (bytes.size > 64 * 1024) return false // inline text files <= 64 KB
        val ext = path.substringAfterLast('.', "").lowercase()
        val textExts = setOf(
            "kt", "kts", "java", "xml", "yml", "yaml", "json", "md", "txt",
            "gradle", "properties", "pro", "dart", "js", "ts", "jsx", "tsx",
            "html", "css", "svg", "sh", "py", "gitignore", "gitattributes",
            "toml", "cfg", "ini", "csv", "sql", "c", "h", "cpp", "hpp"
        )
        val fileName = path.substringAfterLast('/').lowercase()
        if (ext !in textExts && fileName !in setOf("dockerfile", "makefile", "license", "readme", "procfile")) {
            return false
        }
        // Quick binary/null-byte guard
        for (i in bytes.indices) {
            if (bytes[i] == 0.toByte()) return false
        }
        return true
    }

    /**
     * High-speed Git Data uploader:
     * 1) Skips unchanged files via local Git Blob SHA-1 diff against baseTreeSha.
     * 2) Inlines small UTF-8 text files (<= 64 KB) directly inside createTree (saves hundreds of HTTP calls).
     * 3) Uploads binary/large blobs concurrently (up to 8 parallel requests) with exponential-backoff retries.
     * 4) Chunks massive tree creation requests safely (<= 400 entries per call).
     */
    private suspend fun uploadFilesFastAndCreateTree(
        auth: String,
        owner: String,
        repo: String,
        baseTreeSha: String?,
        filesToUpload: Map<String, ByteArray>,
        progressPrefix: String,
        onStepProgress: (String) -> Unit
    ): String {
        // Step 1: Fetch existing tree SHA map to skip unchanged files
        val existingShaMap: Map<String, String> = if (!baseTreeSha.isNullOrBlank()) {
            onStepProgress("جاري مقارنة الملفات لتخطّي غير المتغيرة...")
            runCatching {
                val resp = gitHubApi.getGitTreeRecursive(auth, owner, repo, baseTreeSha, recursive = 1)
                if (resp.isSuccessful && resp.body()?.truncated != true) {
                    resp.body()?.tree.orEmpty()
                        .filter { it.type == "blob" && it.path.isNotBlank() && it.sha.isNotBlank() }
                        .associate { it.path to it.sha }
                } else {
                    emptyMap()
                }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        // Step 2: Classify files into skipped, inline text, or blob upload
        val inlineEntries = mutableListOf<GitTreeEntryDto>()
        val blobQueue = mutableListOf<Pair<String, ByteArray>>()
        var skippedCount = 0

        for ((path, bytes) in filesToUpload) {
            if (bytes.size > 50L * 1024L * 1024L) {
                throw IllegalStateException(
                    "الملف '$path' حجمه يتجاوز 50 MB (حد GitHub REST API). يُنصح برفعه عبر GitHub Releases."
                )
            }
            if (existingShaMap.isNotEmpty()) {
                val localSha = computeGitBlobSha1(bytes)
                if (existingShaMap[path] == localSha) {
                    skippedCount++
                    continue
                }
            }
            if (isInlineTextCandidate(path, bytes)) {
                inlineEntries.add(
                    GitTreeEntryDto(
                        path = path,
                        mode = "100644",
                        type = "blob",
                        sha = null,
                        content = bytes.toString(Charsets.UTF_8)
                    )
                )
            } else {
                blobQueue.add(path to bytes)
            }
        }

        val allEntries = mutableListOf<GitTreeEntryDto>()
        allEntries.addAll(inlineEntries)

        // Step 3: Parallel bounded upload for remaining binary/large files
        if (blobQueue.isNotEmpty()) {
            val semaphore = Semaphore(8)
            val totalBlobs = blobQueue.size
            val doneCounter = AtomicInteger(0)
            onStepProgress("$progressPrefix (0 / $totalBlobs — تخطّي $skippedCount بدون تغيير)...")

            val uploadedEntries = coroutineScope {
                blobQueue.map { (path, bytes) ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            var lastError: Exception? = null
                            var blobSha: String? = null
                            for (attempt in 0 until 4) {
                                try {
                                    val blobResp = gitHubApi.createBlob(
                                        authHeader = auth,
                                        owner = owner,
                                        repo = repo,
                                        body = CreateBlobRequestDto(content = b64, encoding = "base64")
                                    )
                                    if (blobResp.isSuccessful) {
                                        blobSha = blobResp.body()?.sha?.takeIf { it.isNotBlank() }
                                        if (blobSha != null) break
                                    } else {
                                        val code = blobResp.code()
                                        if (code == 429 || code in 500..599) {
                                            val backoffMs = 800L * (1L shl attempt)
                                            delay(backoffMs)
                                        } else {
                                            throw IllegalStateException("فشل رفع الملف $path ($code)")
                                        }
                                    }
                                } catch (e: Exception) {
                                    lastError = e
                                    if (attempt < 3) {
                                        delay(800L * (1L shl attempt))
                                    }
                                }
                            }
                            val finalSha = blobSha
                                ?: throw IllegalStateException(
                                    lastError?.message ?: "فشل رفع الملف $path بعد عدة محاولات."
                                )
                            val count = doneCounter.incrementAndGet()
                            if (count == 1 || count % 5 == 0 || count == totalBlobs) {
                                onStepProgress("$progressPrefix ($count / $totalBlobs)...")
                            }
                            GitTreeEntryDto(path = path, mode = "100644", type = "blob", sha = finalSha)
                        }
                    }
                }.awaitAll()
            }
            allEntries.addAll(uploadedEntries)
        } else {
            onStepProgress("تم تجهيز ${inlineEntries.size} ملف نصي (تخطّي $skippedCount بدون تغيير)...")
        }

        // If nothing changed at all and we already have a base tree, reuse it immediately
        if (allEntries.isEmpty() && !baseTreeSha.isNullOrBlank()) {
            return baseTreeSha
        }

        // Step 4: Create tree in safe chunks so huge projects never overflow JSON body limits
        var currentBaseTree = baseTreeSha
        val chunkSize = 400
        val chunks = allEntries.chunked(chunkSize)
        for ((idx, chunk) in chunks.withIndex()) {
            if (chunks.size > 1) {
                onStepProgress("جاري حفظ شجرة الملفات (${idx + 1} / ${chunks.size})...")
            }
            val treeResp = gitHubApi.createTree(
                authHeader = auth,
                owner = owner,
                repo = repo,
                body = CreateTreeRequestDto(baseTree = currentBaseTree, tree = chunk)
            )
            if (!treeResp.isSuccessful) {
                throw IllegalStateException("فشل إنشاء شجرة الملفات (${treeResp.code()})")
            }
            currentBaseTree = treeResp.body()?.sha
                ?: throw IllegalStateException("لم يُرجع GitHub معرف شجرة الملفات")
        }
        return currentBaseTree ?: throw IllegalStateException("فشل إنشاء شجرة الملفات")
    }

}
