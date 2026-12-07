package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.data.keystore.KeystoreGenerator
import com.example.data.local.BuildBoxDatabase
import com.example.data.local.BuildRunEntity
import com.example.data.local.KeystoreEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ProjectEntity
import com.example.data.model.BuildOutputType
import com.example.data.model.BuildStatus
import com.example.data.model.GitHubRepoItem
import com.example.data.model.GitHubUserProfile
import com.example.data.model.ProjectFramework
import com.example.data.remote.GitHubApiService
import com.example.data.remote.PutFileRequestDto
import com.example.data.remote.WorkflowDispatchRequestDto
import com.example.data.workflow.WorkflowYamlGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class BuildBoxRepository(
    private val context: Context,
    private val database: BuildBoxDatabase,
    val preferences: PreferencesManager,
    private val gitHubApi: GitHubApiService
) {
    private val projectDao = database.projectDao()
    private val buildRunDao = database.buildRunDao()
    private val keystoreDao = database.keystoreDao()

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeMonitorJobs = mutableMapOf<String, Job>()

    val projectsFlow: Flow<List<ProjectEntity>> = projectDao.observeAll()
    val buildRunsFlow: Flow<List<BuildRunEntity>> = buildRunDao.observeAll()
    val keystoresFlow: Flow<List<KeystoreEntity>> = keystoreDao.observeAll()

    fun observeProject(projectId: String): Flow<ProjectEntity?> = projectDao.observeById(projectId)
    fun observeBuildsForProject(projectId: String): Flow<List<BuildRunEntity>> = buildRunDao.observeForProject(projectId)
    fun observeBuildRun(runId: String): Flow<BuildRunEntity?> = buildRunDao.observeById(runId)

    suspend fun connectWithToken(rawToken: String): Result<GitHubUserProfile> = withContext(Dispatchers.IO) {
        val token = rawToken.trim()
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a Personal Access Token."))
        }
        runCatching {
            val response = gitHubApi.getAuthenticatedUser("Bearer $token")
            if (!response.isSuccessful) {
                val msg = when (response.code()) {
                    401 -> "Token expired or invalid (401). Please generate a new token with repo & workflow scopes."
                    403 -> "Access forbidden (403). Check token permissions."
                    else -> "GitHub error (${response.code()}): ${response.message()}"
                }
                throw IllegalStateException(msg)
            }
            val dto = response.body() ?: throw IllegalStateException("Empty user response from GitHub")
            val profile = GitHubUserProfile(
                login = dto.login,
                name = dto.name?.takeIf { it.isNotBlank() } ?: dto.login,
                avatarUrl = dto.avatarUrl ?: "",
                isDemo = false
            )
            preferences.saveGitHubSession(token, profile)
            ensureDefaultKeystoresExist()
            profile
        }
    }

    suspend fun enableDemoWorkspace() = withContext(Dispatchers.IO) {
        preferences.enableDemoSession()
        seedDemoWorkspaceIfEmpty()
    }

    suspend fun disconnectGitHub() = withContext(Dispatchers.IO) {
        activeMonitorJobs.values.forEach { it.cancel() }
        activeMonitorJobs.clear()
        preferences.clearSession()
    }

    suspend fun fetchRepositories(): Result<List<GitHubRepoItem>> = withContext(Dispatchers.IO) {
        val isDemo = preferences.isDemoMode.first()
        val token = preferences.tokenFlow.first()
        if (isDemo || token.isNullOrBlank()) {
            return@withContext Result.success(demoRepositories())
        }
        runCatching {
            val response = gitHubApi.getUserRepos("Bearer $token")
            if (!response.isSuccessful) {
                if (response.code() == 401) {
                    throw IllegalStateException("TOKEN_EXPIRED")
                }
                throw IllegalStateException("Failed to fetch repositories (${response.code()})")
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
        val isDemo = preferences.isDemoMode.first()
        val token = preferences.tokenFlow.first()
        if (isDemo || token.isNullOrBlank()) {
            return@withContext listOf("main", "develop", "release/v1.4")
        }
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
        projectDao.upsert(project.copy(updatedAtMillis = System.currentTimeMillis()))
        val isDemo = preferences.isDemoMode.first()
        val token = preferences.tokenFlow.first()
        val yaml = overrideYaml ?: project.customWorkflowYaml ?: WorkflowYamlGenerator.generate(project)

        val nextRunNumber = (buildRunDao.observeAll().first().maxOfOrNull { it.runNumber } ?: 412) + 1
        val runId = UUID.randomUUID().toString()
        val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "app" }
        val artifactName = "$slug-v${project.versionName}-${project.buildType.extension}.${project.buildType.extension}"

        if (!isDemo && !token.isNullOrBlank()) {
            val parts = project.repoFullName.split("/")
            if (parts.size == 2) {
                val owner = parts[0]
                val repo = parts[1]
                val auth = "Bearer $token"

                if (commitWorkflowFirst) {
                    val path = ".github/workflows/buildbox.yml"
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
                            message = "ci: configure BuildBox workflow (${project.buildType.label})",
                            content = encodedContent,
                            branch = project.branch,
                            sha = existingSha
                        )
                    )
                    if (!putResp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Could not commit workflow (${putResp.code()}): ${putResp.message()}")
                        )
                    }
                }

                val dispatchResp = gitHubApi.dispatchWorkflow(
                    authHeader = auth,
                    owner = owner,
                    repo = repo,
                    workflowId = "buildbox.yml",
                    body = WorkflowDispatchRequestDto(ref = project.branch)
                )
                if (!dispatchResp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not dispatch workflow (${dispatchResp.code()}): ${dispatchResp.message()}")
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
                    artifactSizeMb = "Pending",
                    artifactDownloadUrl = null,
                    errorHeadline = null,
                    errorDetail = null,
                    errorSuggestion = null,
                    logsText = "[00:01] Dispatched .github/workflows/buildbox.yml on ${project.branch}\n[00:02] Waiting for GitHub Actions runner...",
                    startedAtMillis = System.currentTimeMillis(),
                    finishedAtMillis = null,
                    iconKey = project.iconKey
                )
                buildRunDao.upsert(newRun)
                startRealGitHubPolling(newRun, auth, owner, repo)
                return@withContext Result.success(newRun)
            }
        }

        // Demo / Offline simulation runner
        val demoRun = BuildRunEntity(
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
            commitSha = "b7c4e12",
            elapsedSeconds = 4,
            progressPercent = 12,
            currentStepIndex = 0,
            artifactName = artifactName,
            artifactSizeMb = "18.4 MB",
            artifactDownloadUrl = null,
            errorHeadline = null,
            errorDetail = null,
            errorSuggestion = null,
            logsText = "[00:02] > Queued on ubuntu-latest runner\n[00:04] > Checking out ${project.repoFullName}@${project.branch}",
            startedAtMillis = System.currentTimeMillis(),
            finishedAtMillis = null,
            iconKey = project.iconKey
        )
        buildRunDao.upsert(demoRun)
        startDemoBuildProgress(demoRun.id)
        Result.success(demoRun)
    }

    private fun startRealGitHubPolling(
        initialRun: BuildRunEntity,
        auth: String,
        owner: String,
        repo: String
    ) {
        activeMonitorJobs[initialRun.id]?.cancel()
        activeMonitorJobs[initialRun.id] = repoScope.launch {
            var current = initialRun
            var elapsed = current.elapsedSeconds
            repeat(120) {
                delay(4000L)
                elapsed += 4
                val latestInDb = buildRunDao.getById(current.id)
                if (latestInDb == null || latestInDb.status == BuildStatus.CANCELLED) return@launch

                val runsResp = runCatching { gitHubApi.listWorkflowRuns(auth, owner, repo, 5) }.getOrNull()
                val ghRun = runsResp?.body()?.workflowRuns?.firstOrNull()
                if (ghRun != null) {
                    val jobsResp = runCatching {
                        gitHubApi.listWorkflowRunJobs(auth, owner, repo, ghRun.id)
                    }.getOrNull()
                    val steps = jobsResp?.body()?.jobs?.firstOrNull()?.steps.orEmpty()
                    val completedSteps = steps.count { it.status == "completed" }
                    val totalSteps = steps.size.coerceAtLeast(6)
                    val pct = if (ghRun.status == "completed") 100 else ((completedSteps.toFloat() / totalSteps) * 95f).toInt().coerceIn(10, 95)
                    val stepIndex = (completedSteps).coerceIn(0, 5)
                    val logLines = steps.joinToString("\n") { step ->
                        val tag = when (step.conclusion) {
                            "success" -> "OK"
                            "failure" -> "ERROR"
                            else -> if (step.status == "in_progress") "RUN" else "WAIT"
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
                        logsText = logLines,
                        finishedAtMillis = if (mappedStatus != BuildStatus.RUNNING) System.currentTimeMillis() else null,
                        errorHeadline = if (mappedStatus == BuildStatus.FAILED) "GitHub Actions build failed" else null,
                        errorDetail = if (mappedStatus == BuildStatus.FAILED) "Run #${ghRun.runNumber} exited with conclusion '${ghRun.conclusion}'." else null,
                        errorSuggestion = if (mappedStatus == BuildStatus.FAILED) "Open full workflow logs on GitHub or verify your Gradle/Flutter build configuration." else null
                    )
                    buildRunDao.upsert(current)
                    if (mappedStatus != BuildStatus.RUNNING) return@launch
                } else {
                    current = current.copy(elapsedSeconds = elapsed)
                    buildRunDao.upsert(current)
                }
            }
        }
    }

    fun startDemoBuildProgress(runId: String) {
        activeMonitorJobs[runId]?.cancel()
        activeMonitorJobs[runId] = repoScope.launch {
            val stages = listOf(
                Triple(1, 25, "[00:18] > Setting up JDK 17 & Android SDK 35"),
                Triple(2, 46, "[00:34] > Installing dependencies & pub packages"),
                Triple(3, 67, "[01:12] > Task :app:compileReleaseKotlin\n[01:31] WARN: Deprecated Gradle feature in use\n[01:42] > Packaging classes.dex (67%)..."),
                Triple(4, 86, "[01:58] > Signing release bundle with upload keystore"),
                Triple(5, 96, "[02:09] > Uploading artifact to GitHub Actions"),
                Triple(5, 100, "[02:14] > Build succeeded! APK ready for download.")
            )
            for ((idx, pct, line) in stages) {
                delay(2200L)
                val latest = buildRunDao.getById(runId) ?: return@launch
                if (latest.status != BuildStatus.RUNNING) return@launch

                val done = pct >= 100
                val updated = latest.copy(
                    status = if (done) BuildStatus.SUCCESS else BuildStatus.RUNNING,
                    currentStepIndex = idx,
                    progressPercent = pct,
                    elapsedSeconds = latest.elapsedSeconds + 22,
                    logsText = latest.logsText + "\n" + line,
                    finishedAtMillis = if (done) System.currentTimeMillis() else null
                )
                buildRunDao.upsert(updated)
            }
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
                logsText = run.logsText + "\n[CANCELLED] Build cancelled by user."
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

    suspend fun createArtifactPreviewFile(buildRun: BuildRunEntity): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "artifacts").apply { mkdirs() }
        val file = File(dir, buildRun.artifactName)
        if (!file.exists()) {
            file.writeText(
                "BuildBox Artifact Manifest\n" +
                    "App: ${buildRun.projectName}\n" +
                    "Version: ${buildRun.versionName} (${buildRun.versionCode})\n" +
                    "Repo: ${buildRun.repoFullName}@${buildRun.branch}\n" +
                    "Commit: ${buildRun.commitSha}\n" +
                    "Download URL: ${buildRun.artifactDownloadUrl ?: "Demo Workspace Artifact"}\n"
            )
        }
        file
    }

    private suspend fun ensureDefaultKeystoresExist() {
        val existing = keystoreDao.observeAll().first()
        if (existing.isEmpty()) {
            val generated = KeystoreGenerator.generatePkcs12Keystore(
                context = context,
                fileName = "buildbox-upload.jks",
                alias = "upload",
                password = "buildbox-keystore-pass",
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

    private suspend fun seedDemoWorkspaceIfEmpty() {
        val existingProjects = projectDao.observeAll().first()
        val now = System.currentTimeMillis()
        if (existingProjects.isEmpty()) {
            val projects = listOf(
                ProjectEntity(
                    id = "proj-myshop",
                    name = "MyShop App",
                    repoFullName = "tariq-dev/myshop-app",
                    branch = "main",
                    framework = ProjectFramework.FLUTTER,
                    packageName = "com.tariqdev.myshop",
                    versionName = "1.4.2",
                    versionCode = 15,
                    buildType = BuildOutputType.RELEASE_APK,
                    signApp = true,
                    keystoreName = "myshop-release.jks",
                    sdkVersion = "3.24.3 (stable)",
                    envVars = "API_ENV=production",
                    autoBuildOnPush = true,
                    autoGenerateWorkflow = true,
                    customWorkflowYaml = null,
                    iconKey = "storefront",
                    updatedAtMillis = now - 14 * 60_000L
                ),
                ProjectEntity(
                    id = "proj-weather",
                    name = "Weather Lite",
                    repoFullName = "tariq-dev/weather-lite",
                    branch = "main",
                    framework = ProjectFramework.KOTLIN_NATIVE,
                    packageName = "com.tariqdev.weatherlite",
                    versionName = "2.0.0",
                    versionCode = 24,
                    buildType = BuildOutputType.RELEASE_APK,
                    signApp = true,
                    keystoreName = "myshop-release.jks",
                    sdkVersion = "JDK 17 · Gradle 8.9",
                    envVars = "API_ENV=production",
                    autoBuildOnPush = true,
                    autoGenerateWorkflow = true,
                    customWorkflowYaml = null,
                    iconKey = "partly_cloudy_day",
                    updatedAtMillis = now - 2 * 60_000L
                ),
                ProjectEntity(
                    id = "proj-todo",
                    name = "Todo Flutter",
                    repoFullName = "tariq-dev/todo-flutter",
                    branch = "develop",
                    framework = ProjectFramework.FLUTTER,
                    packageName = "com.tariqdev.todo",
                    versionName = "1.1.0",
                    versionCode = 8,
                    buildType = BuildOutputType.DEBUG_APK,
                    signApp = false,
                    keystoreName = "indie-apps-master.jks",
                    sdkVersion = "3.24.3 (stable)",
                    envVars = "",
                    autoBuildOnPush = false,
                    autoGenerateWorkflow = true,
                    customWorkflowYaml = null,
                    iconKey = "checklist",
                    updatedAtMillis = now - 24 * 60 * 60_000L
                )
            )
            projectDao.upsertAll(projects)
        }

        val existingRuns = buildRunDao.observeAll().first()
        if (existingRuns.isEmpty()) {
            val runs = listOf(
                BuildRunEntity(
                    id = "run-myshop-1",
                    projectId = "proj-myshop",
                    projectName = "MyShop App",
                    repoFullName = "tariq-dev/myshop-app",
                    branch = "main",
                    versionName = "1.4.2",
                    versionCode = 15,
                    buildType = BuildOutputType.RELEASE_APK,
                    status = BuildStatus.SUCCESS,
                    runNumber = 411,
                    githubRunId = null,
                    commitSha = "a8f39c1",
                    elapsedSeconds = 134,
                    progressPercent = 100,
                    currentStepIndex = 5,
                    artifactName = "myshop-v1.4.2-release.apk",
                    artifactSizeMb = "18.4 MB",
                    artifactDownloadUrl = null,
                    errorHeadline = null,
                    errorDetail = null,
                    errorSuggestion = null,
                    logsText = "[00:04] > Queued on ubuntu-latest\n[00:22] > Setting up Flutter 3.24.3\n[00:54] > Installing pub dependencies\n[01:48] > flutter build apk --release\n[02:06] > Signed with myshop-release.jks\n[02:14] > Artifact uploaded: myshop-v1.4.2-release.apk",
                    startedAtMillis = now - 14 * 60_000L,
                    finishedAtMillis = now - 12 * 60_000L,
                    iconKey = "storefront"
                ),
                BuildRunEntity(
                    id = "run-weather-2",
                    projectId = "proj-weather",
                    projectName = "Weather Lite",
                    repoFullName = "tariq-dev/weather-lite",
                    branch = "main",
                    versionName = "2.0.0",
                    versionCode = 24,
                    buildType = BuildOutputType.RELEASE_APK,
                    status = BuildStatus.RUNNING,
                    runNumber = 412,
                    githubRunId = null,
                    commitSha = "e41d90a",
                    elapsedSeconds = 102,
                    progressPercent = 67,
                    currentStepIndex = 3,
                    artifactName = "weatherlite-v2.0.0-release.apk",
                    artifactSizeMb = "14.2 MB",
                    artifactDownloadUrl = null,
                    errorHeadline = null,
                    errorDetail = null,
                    errorSuggestion = null,
                    logsText = "[01:12] > Task :app:compileReleaseKotlin\n[01:25] > Task :app:mergeReleaseResources\n[01:31] WARN: Deprecated Gradle feature in use\n[01:38] > Task :app:minifyReleaseWithR8\n[01:42] > Packaging classes.dex (67%)...",
                    startedAtMillis = now - 102_000L,
                    finishedAtMillis = null,
                    iconKey = "partly_cloudy_day"
                ),
                BuildRunEntity(
                    id = "run-todo-3",
                    projectId = "proj-todo",
                    projectName = "Todo Flutter",
                    repoFullName = "tariq-dev/todo-flutter",
                    branch = "develop",
                    versionName = "1.1.0",
                    versionCode = 8,
                    buildType = BuildOutputType.DEBUG_APK,
                    status = BuildStatus.FAILED,
                    runNumber = 410,
                    githubRunId = null,
                    commitSha = "9c02b4f",
                    elapsedSeconds = 58,
                    progressPercent = 45,
                    currentStepIndex = 2,
                    artifactName = "todo-v1.1.0-debug.apk",
                    artifactSizeMb = "0 MB",
                    artifactDownloadUrl = null,
                    errorHeadline = "Gradle couldn't find a dependency",
                    errorDetail = "Package com.google.android.material:1.12.0 could not be resolved in Todo Flutter.",
                    errorSuggestion = "Check that google() and mavenCentral() are listed in your settings.gradle repositories, then re-run the build.",
                    logsText = "[00:05] > Queued on ubuntu-latest\n[00:22] > Setting up Flutter 3.24.3\n[00:49] > Task :app:checkDebugAarMetadata\n[00:58] ERROR: Could not find com.google.android.material:material:1.12.0",
                    startedAtMillis = now - 24 * 60 * 60_000L,
                    finishedAtMillis = now - 24 * 60 * 60_000L + 58_000L,
                    iconKey = "checklist"
                ),
                BuildRunEntity(
                    id = "run-myshop-0",
                    projectId = "proj-myshop",
                    projectName = "MyShop App",
                    repoFullName = "tariq-dev/myshop-app",
                    branch = "main",
                    versionName = "1.4.1",
                    versionCode = 14,
                    buildType = BuildOutputType.RELEASE_AAB,
                    status = BuildStatus.SUCCESS,
                    runNumber = 408,
                    githubRunId = null,
                    commitSha = "71ab40e",
                    elapsedSeconds = 128,
                    progressPercent = 100,
                    currentStepIndex = 5,
                    artifactName = "myshop-v1.4.1-release.aab",
                    artifactSizeMb = "15.9 MB",
                    artifactDownloadUrl = null,
                    errorHeadline = null,
                    errorDetail = null,
                    errorSuggestion = null,
                    logsText = "[02:08] > Signed AAB bundle ready: myshop-v1.4.1-release.aab",
                    startedAtMillis = now - 7 * 24 * 60 * 60_000L,
                    finishedAtMillis = now - 7 * 24 * 60 * 60_000L + 128_000L,
                    iconKey = "storefront"
                )
            )
            buildRunDao.upsertAll(runs)
        }

        val existingKeystores = keystoreDao.observeAll().first()
        if (existingKeystores.isEmpty()) {
            val ks1 = KeystoreGenerator.generatePkcs12Keystore(
                context = context,
                fileName = "myshop-release.jks",
                alias = "upload",
                password = "demo-password",
                validityYears = 25
            )
            val ks2 = KeystoreGenerator.generatePkcs12Keystore(
                context = context,
                fileName = "indie-apps-master.jks",
                alias = "key0",
                password = "demo-password",
                validityYears = 25
            )
            keystoreDao.upsertAll(
                listOf(
                    KeystoreEntity(
                        id = "ks-myshop",
                        fileName = "myshop-release.jks",
                        alias = "upload",
                        validityYears = 25,
                        createdAtLabel = "Nov 12, 2026",
                        filePath = ks1.filePath,
                        sha256Fingerprint = ks1.sha256Fingerprint,
                        isSelected = true
                    ),
                    KeystoreEntity(
                        id = "ks-indie",
                        fileName = "indie-apps-master.jks",
                        alias = "key0",
                        validityYears = 25,
                        createdAtLabel = "Aug 04, 2026",
                        filePath = ks2.filePath,
                        sha256Fingerprint = ks2.sha256Fingerprint,
                        isSelected = false
                    )
                )
            )
        }
    }

    private fun demoRepositories(): List<GitHubRepoItem> = listOf(
        GitHubRepoItem(
            fullName = "tariq-dev/myshop-app",
            name = "myshop-app",
            isPrivate = true,
            language = "Dart",
            updatedLabel = "Updated 2h ago",
            defaultBranch = "main",
            branches = listOf("main", "develop", "release/v1.4")
        ),
        GitHubRepoItem(
            fullName = "tariq-dev/weather-lite",
            name = "weather-lite",
            isPrivate = false,
            language = "Kotlin",
            updatedLabel = "Updated yesterday",
            defaultBranch = "main",
            branches = listOf("main", "develop")
        ),
        GitHubRepoItem(
            fullName = "tariq-dev/todo-flutter",
            name = "todo-flutter",
            isPrivate = false,
            language = "Dart",
            updatedLabel = "Updated 3d ago",
            defaultBranch = "develop",
            branches = listOf("develop", "main")
        )
    )

    private fun formatIsoRelative(iso: String?): String {
        if (iso.isNullOrBlank()) return "Recently updated"
        return "Updated ${iso.take(10)}"
    }

    private fun formatElapsed(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }
}
