package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.BuildBoxRepository
import com.example.data.workflow.WorkflowYamlGenerator
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class WizardDraft(
    val existingProjectId: String? = null,
    val framework: ProjectFramework = ProjectFramework.FLUTTER,
    val selectedRepo: GitHubRepoItem? = null,
    val branch: String = "main",
    val appName: String = "MyShop App",
    val packageName: String = "com.tariqdev.myshop",
    val versionName: String = "1.4.2",
    val versionCode: String = "15",
    val buildType: BuildOutputType = BuildOutputType.RELEASE_APK,
    val signApp: Boolean = true,
    val keystoreName: String = "myshop-release.jks",
    val sdkVersion: String = "3.24.3 (stable)",
    val envVars: String = "API_ENV=production",
    val autoGenerateWorkflow: Boolean = true,
    val manualYaml: String = "",
    val iconKey: String = "storefront"
) {
    fun toProjectEntity(): ProjectEntity {
        val repoFull = selectedRepo?.fullName ?: "tariq-dev/myshop-app"
        return ProjectEntity(
            id = existingProjectId ?: UUID.randomUUID().toString(),
            name = appName.ifBlank { "BuildBox App" },
            repoFullName = repoFull,
            branch = branch.ifBlank { "main" },
            framework = framework,
            packageName = packageName.ifBlank { "com.example.app" },
            versionName = versionName.ifBlank { "1.0.0" },
            versionCode = versionCode.toIntOrNull() ?: 1,
            buildType = buildType,
            signApp = signApp,
            keystoreName = keystoreName,
            sdkVersion = sdkVersion,
            envVars = envVars,
            autoBuildOnPush = true,
            autoGenerateWorkflow = autoGenerateWorkflow,
            customWorkflowYaml = if (autoGenerateWorkflow) null else manualYaml,
            iconKey = iconKey,
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}

data class RepoPickerUiState(
    val isLoading: Boolean = false,
    val repos: List<GitHubRepoItem> = emptyList(),
    val branches: List<String> = listOf("main", "develop", "release/v1.4"),
    val searchQuery: String = "",
    val error: String? = null,
    val tokenExpired: Boolean = false
)

data class AuthUiState(
    val isConnecting: Boolean = false,
    val errorMessage: String? = null
)

class BuildBoxViewModel(application: Application) : AndroidViewModel(application) {
    private val database = BuildBoxDatabase.getInstance(application)
    private val preferences = PreferencesManager(application)
    private val repository = BuildBoxRepository(
        context = application,
        database = database,
        preferences = preferences,
        gitHubApi = GitHubApiService.create()
    )

    val hasCompletedOnboarding: StateFlow<Boolean?> = preferences.hasCompletedOnboarding
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isAuthenticated: StateFlow<Boolean?> = preferences.isAuthenticated
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userProfile: StateFlow<GitHubUserProfile?> = preferences.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val isArabicRtl: StateFlow<Boolean> = preferences.isArabicRtl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val notifyFinished: StateFlow<Boolean> = preferences.notifyBuildFinished
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifyFailed: StateFlow<Boolean> = preferences.notifyBuildFailed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val projects: StateFlow<List<ProjectEntity>> = repository.projectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val buildRuns: StateFlow<List<BuildRunEntity>> = repository.buildRunsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val keystores: StateFlow<List<KeystoreEntity>> = repository.keystoresFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _repoPickerState = MutableStateFlow(RepoPickerUiState())
    val repoPickerState: StateFlow<RepoPickerUiState> = _repoPickerState.asStateFlow()

    private val _wizardDraft = MutableStateFlow(WizardDraft())
    val wizardDraft: StateFlow<WizardDraft> = _wizardDraft.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _activeBuildRunId = MutableStateFlow<String?>(null)
    val activeBuildRunId: StateFlow<String?> = _activeBuildRunId.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    val selectedProject: StateFlow<ProjectEntity?> = combine(projects, _selectedProjectId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeBuildRun: StateFlow<BuildRunEntity?> = combine(buildRuns, _activeBuildRunId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingDone(true)
        }
    }

    fun connectWithToken(token: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isConnecting = true)
            val result = repository.connectWithToken(token)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState(isConnecting = false)
                    loadRepositories()
                    onSuccess()
                },
                onFailure = { err ->
                    _authState.value = AuthUiState(
                        isConnecting = false,
                        errorMessage = err.message ?: "Unable to connect to GitHub."
                    )
                }
            )
        }
    }

    fun enterDemoWorkspace(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isConnecting = true)
            repository.enableDemoWorkspace()
            _authState.value = AuthUiState(isConnecting = false)
            loadRepositories()
            onSuccess()
        }
    }

    fun disconnectGitHub(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.disconnectGitHub()
            onDone()
        }
    }

    fun clearAuthError() {
        _authState.update { it.copy(errorMessage = null) }
    }

    fun startNewWizard() {
        val selectedKeystore = keystores.value.firstOrNull { it.isSelected }?.fileName ?: "myshop-release.jks"
        _wizardDraft.value = WizardDraft(keystoreName = selectedKeystore)
        loadRepositories()
    }

    fun openProjectConfigInWizard(project: ProjectEntity) {
        val repoItem = GitHubRepoItem(
            fullName = project.repoFullName,
            name = project.repoFullName.substringAfterLast("/"),
            isPrivate = true,
            language = if (project.framework == ProjectFramework.FLUTTER) "Dart" else "Kotlin",
            updatedLabel = "Synced",
            defaultBranch = project.branch,
            branches = listOf(project.branch, "main", "develop").distinct()
        )
        _wizardDraft.value = WizardDraft(
            existingProjectId = project.id,
            framework = project.framework,
            selectedRepo = repoItem,
            branch = project.branch,
            appName = project.name,
            packageName = project.packageName,
            versionName = project.versionName,
            versionCode = project.versionCode.toString(),
            buildType = project.buildType,
            signApp = project.signApp,
            keystoreName = project.keystoreName,
            sdkVersion = project.sdkVersion,
            envVars = project.envVars,
            autoGenerateWorkflow = project.autoGenerateWorkflow,
            manualYaml = project.customWorkflowYaml ?: WorkflowYamlGenerator.generate(project),
            iconKey = project.iconKey
        )
    }

    fun selectFramework(framework: ProjectFramework) {
        _wizardDraft.update {
            it.copy(
                framework = framework,
                sdkVersion = framework.defaultSdk,
                iconKey = when (framework) {
                    ProjectFramework.FLUTTER -> "flutter_dash"
                    ProjectFramework.REACT_NATIVE -> "javascript"
                    ProjectFramework.KOTLIN_NATIVE -> "android"
                    ProjectFramework.CAPACITOR -> "language"
                    ProjectFramework.CUSTOM_REPO -> "cloud_download"
                }
            )
        }
    }

    fun loadRepositories() {
        viewModelScope.launch {
            _repoPickerState.update { it.copy(isLoading = true, error = null, tokenExpired = false) }
            val result = repository.fetchRepositories()
            result.fold(
                onSuccess = { repos ->
                    val currentSelected = _wizardDraft.value.selectedRepo
                    val nextSelected = if (currentSelected != null && repos.any { it.fullName == currentSelected.fullName }) {
                        currentSelected
                    } else {
                        repos.firstOrNull()
                    }
                    _repoPickerState.update {
                        it.copy(isLoading = false, repos = repos, error = null)
                    }
                    if (nextSelected != null) {
                        selectRepository(nextSelected)
                    }
                },
                onFailure = { err ->
                    val expired = err.message == "TOKEN_EXPIRED"
                    _repoPickerState.update {
                        it.copy(
                            isLoading = false,
                            error = if (expired) "GitHub token expired" else (err.message ?: "Failed to load repositories"),
                            tokenExpired = expired
                        )
                    }
                }
            )
        }
    }

    fun updateRepoSearch(query: String) {
        _repoPickerState.update { it.copy(searchQuery = query) }
    }

    fun selectRepository(repo: GitHubRepoItem) {
        val niceName = repo.name.split("-", "_").joinToString(" ") { part ->
            part.replaceFirstChar { c -> c.uppercase() }
        }.ifBlank { repo.name }
        val ownerClean = repo.fullName.substringBefore("/").lowercase().replace(Regex("[^a-z0-9]"), "")
        val repoClean = repo.name.lowercase().replace(Regex("[^a-z0-9]"), "")
        _wizardDraft.update { draft ->
            draft.copy(
                selectedRepo = repo,
                branch = repo.defaultBranch,
                appName = if (draft.existingProjectId == null) niceName else draft.appName,
                packageName = if (draft.existingProjectId == null) "com.$ownerClean.$repoClean" else draft.packageName
            )
        }
        viewModelScope.launch {
            val branches = repository.fetchBranches(repo.fullName)
            _repoPickerState.update { it.copy(branches = branches) }
        }
    }

    fun selectBranch(branch: String) {
        _wizardDraft.update { it.copy(branch = branch) }
    }

    fun updateWizardConfig(
        appName: String? = null,
        packageName: String? = null,
        versionName: String? = null,
        versionCode: String? = null,
        buildType: BuildOutputType? = null,
        signApp: Boolean? = null,
        keystoreName: String? = null,
        sdkVersion: String? = null,
        envVars: String? = null,
        iconKey: String? = null
    ) {
        _wizardDraft.update { draft ->
            draft.copy(
                appName = appName ?: draft.appName,
                packageName = packageName ?: draft.packageName,
                versionName = versionName ?: draft.versionName,
                versionCode = versionCode ?: draft.versionCode,
                buildType = buildType ?: draft.buildType,
                signApp = signApp ?: draft.signApp,
                keystoreName = keystoreName ?: draft.keystoreName,
                sdkVersion = sdkVersion ?: draft.sdkVersion,
                envVars = envVars ?: draft.envVars,
                iconKey = iconKey ?: draft.iconKey
            )
        }
    }

    fun setAutoGenerateWorkflow(auto: Boolean) {
        _wizardDraft.update { draft ->
            val generated = WorkflowYamlGenerator.generate(draft.toProjectEntity())
            draft.copy(
                autoGenerateWorkflow = auto,
                manualYaml = if (draft.manualYaml.isBlank() || auto) generated else draft.manualYaml
            )
        }
    }

    fun updateManualYaml(yaml: String) {
        _wizardDraft.update { it.copy(manualYaml = yaml, autoGenerateWorkflow = false) }
    }

    fun currentWorkflowYaml(): String {
        val draft = _wizardDraft.value
        return if (draft.autoGenerateWorkflow || draft.manualYaml.isBlank()) {
            WorkflowYamlGenerator.generate(draft.toProjectEntity())
        } else {
            draft.manualYaml
        }
    }

    fun triggerBuildFromWizard(commitWorkflow: Boolean, onStarted: (BuildRunEntity) -> Unit) {
        viewModelScope.launch {
            val draft = _wizardDraft.value
            val entity = draft.toProjectEntity()
            val yaml = currentWorkflowYaml()
            val result = repository.startBuild(entity, commitWorkflowFirst = commitWorkflow, overrideYaml = yaml)
            result.fold(
                onSuccess = { run ->
                    _selectedProjectId.value = entity.id
                    _activeBuildRunId.value = run.id
                    onStarted(run)
                },
                onFailure = { err ->
                    _actionError.value = err.message ?: "Failed to start build."
                }
            )
        }
    }

    fun triggerBuildForProject(project: ProjectEntity, onStarted: (BuildRunEntity) -> Unit) {
        viewModelScope.launch {
            val result = repository.startBuild(project, commitWorkflowFirst = false)
            result.fold(
                onSuccess = { run ->
                    _selectedProjectId.value = project.id
                    _activeBuildRunId.value = run.id
                    onStarted(run)
                },
                onFailure = { err ->
                    _actionError.value = err.message ?: "Failed to trigger build."
                }
            )
        }
    }

    fun rerunBuild(buildRun: BuildRunEntity, onStarted: (BuildRunEntity) -> Unit) {
        viewModelScope.launch {
            val proj = projects.value.firstOrNull { it.id == buildRun.projectId }
                ?: ProjectEntity(
                    id = buildRun.projectId,
                    name = buildRun.projectName,
                    repoFullName = buildRun.repoFullName,
                    branch = buildRun.branch,
                    framework = ProjectFramework.FLUTTER,
                    packageName = "com.buildbox.${buildRun.projectName.lowercase().replace(" ", "")}",
                    versionName = buildRun.versionName,
                    versionCode = buildRun.versionCode + 1,
                    buildType = buildRun.buildType,
                    signApp = true,
                    keystoreName = keystores.value.firstOrNull { it.isSelected }?.fileName ?: "myshop-release.jks",
                    sdkVersion = "3.24.3 (stable)",
                    envVars = "",
                    autoBuildOnPush = true,
                    autoGenerateWorkflow = true,
                    customWorkflowYaml = null,
                    iconKey = buildRun.iconKey,
                    updatedAtMillis = System.currentTimeMillis()
                )
            val result = repository.startBuild(proj, commitWorkflowFirst = false)
            result.fold(
                onSuccess = { run ->
                    _activeBuildRunId.value = run.id
                    onStarted(run)
                },
                onFailure = { err ->
                    _actionError.value = err.message ?: "Retry failed."
                }
            )
        }
    }

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
    }

    fun selectBuildRun(runId: String) {
        _activeBuildRunId.value = runId
    }

    fun cancelBuild(runId: String) {
        viewModelScope.launch {
            repository.cancelBuild(runId)
        }
    }

    fun deleteBuildRun(runId: String) {
        viewModelScope.launch {
            repository.deleteBuildRun(runId)
        }
    }

    fun toggleAutoBuildOnPush(projectId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAutoBuildOnPush(projectId, enabled)
        }
    }

    fun createKeystore(alias: String, password: String, validityYears: Int, onCreated: () -> Unit) {
        viewModelScope.launch {
            val result = repository.createKeystore(alias, password, validityYears)
            result.fold(
                onSuccess = { ks ->
                    _wizardDraft.update { it.copy(keystoreName = ks.fileName, signApp = true) }
                    onCreated()
                },
                onFailure = { err ->
                    _actionError.value = err.message ?: "Failed to create keystore."
                }
            )
        }
    }

    fun selectKeystore(keystore: KeystoreEntity) {
        viewModelScope.launch {
            repository.selectKeystore(keystore.id)
            _wizardDraft.update { it.copy(keystoreName = keystore.fileName) }
        }
    }

    fun exportKeystore(keystore: KeystoreEntity) {
        val ctx = getApplication<Application>()
        val path = keystore.filePath
        if (path.isNullOrBlank() || !File(path).exists()) {
            Toast.makeText(ctx, "Keystore saved in app vault: ${keystore.fileName}", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(path))
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(Intent.createChooser(intent, "Export ${keystore.fileName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(ctx, "Exported to ${keystore.fileName}", Toast.LENGTH_SHORT).show()
        }
    }

    fun downloadOrShareArtifact(buildRun: BuildRunEntity, isShare: Boolean) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val url = buildRun.artifactDownloadUrl
            if (!url.isNullOrBlank() && !isShare) {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                }
                return@launch
            }
            val file = repository.createArtifactPreviewFile(buildRun)
            if (isShare) {
                runCatching {
                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "*/*"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, "BuildBox ${buildRun.projectName} v${buildRun.versionName} (${buildRun.artifactName})")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ctx.startActivity(Intent.createChooser(shareIntent, "Share ${buildRun.artifactName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            } else {
                Toast.makeText(ctx, "Saved ${buildRun.artifactName} (${buildRun.artifactSizeMb})", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setArabicRtl(rtl: Boolean) {
        viewModelScope.launch { preferences.setArabicRtl(rtl) }
    }

    fun setNotifyFinished(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotifyFinished(enabled) }
    }

    fun setNotifyFailed(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotifyFailed(enabled) }
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun computeStorageUsedLabel(): String {
        val ctx = getApplication<Application>()
        val bytes = (ctx.filesDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) +
            (ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb.coerceAtLeast(0.4))
    }

    fun buildStatusSummary(): Triple<Int, Int, String> {
        val runs = buildRuns.value
        val total = runs.size
        val finished = runs.count { it.status == BuildStatus.SUCCESS || it.status == BuildStatus.FAILED }
        val successCount = runs.count { it.status == BuildStatus.SUCCESS }
        val rate = if (finished == 0) 100 else ((successCount * 100f) / finished).toInt()
        val latest = runs.firstOrNull()
        val lastLabel = when {
            latest == null -> "None"
            latest.status == BuildStatus.RUNNING -> "Running"
            else -> {
                val mins = ((System.currentTimeMillis() - latest.startedAtMillis) / 60_000L).coerceAtLeast(1)
                if (mins < 60) "${mins}m ago" else if (mins < 1440) "${mins / 60}h ago" else "${mins / 1440}d ago"
            }
        }
        return Triple(total, rate, lastLabel)
    }
}
