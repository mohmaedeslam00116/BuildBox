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
import com.example.data.model.GitHubRepoTreeEntry
import com.example.data.model.GitHubUserProfile
import com.example.data.model.LocalProjectZipInfo
import com.example.data.model.OAuthDeviceFlowPrompt
import com.example.data.model.ProjectFramework
import com.example.data.remote.GitHubApiService
import com.example.data.remote.PkceHelper
import com.example.data.remote.GitTreeItemDto
import com.example.data.repository.BuildBoxRepository
import com.example.worker.BuildUploadWorker
import com.example.worker.BuildUploadScheduler
import androidx.work.workDataOf
import androidx.work.WorkManager
import androidx.work.WorkInfo
import com.example.data.workflow.WorkflowYamlGenerator
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class WizardDraft(
    val existingProjectId: String? = null,
    val framework: ProjectFramework = ProjectFramework.FLUTTER,
    val selectedRepo: GitHubRepoItem? = null,
    val branch: String = "main",
    val appName: String = "تطبيق جديد",
    val packageName: String = "com.buildbox.app",
    val versionName: String = "1.0.0",
    val versionCode: String = "1",
    val buildType: BuildOutputType = BuildOutputType.DEBUG_APK,
    val signApp: Boolean = false,
    val keystoreName: String = "buildbox-upload.jks",
    val sdkVersion: String = "3.24.3 (stable)",
    val envVars: String = "",
    val autoGenerateWorkflow: Boolean = true,
    val manualYaml: String = "",
    val iconKey: String = "flutter_dash"
) {
    fun toProjectEntity(): ProjectEntity {
        val repoFull = selectedRepo?.fullName ?: "owner/repo"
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
    val branches: List<String> = listOf("main", "develop"),
    val searchQuery: String = "",
    val error: String? = null,
    val tokenExpired: Boolean = false
)

data class AuthUiState(
    val isConnecting: Boolean = false,
    val oauthPrompt: OAuthDeviceFlowPrompt? = null,
    val errorMessage: String? = null
)

data class NewProjectUploadUiState(
    val isInspecting: Boolean = false,
    val isUploading: Boolean = false,
    val progressMessage: String? = null,
    val zipInfo: LocalProjectZipInfo? = null,
    val errorMessage: String? = null
)

data class RepoFilesUiState(
    val isLoadingFiles: Boolean = false,
    val files: List<GitTreeItemDto> = emptyList(),
    val searchQuery: String = "",
    val isUpdatingZip: Boolean = false,
    val zipProgress: String? = null,
    val openedFilePath: String? = null,
    val openedFileContent: String = "",
    val openedFileSha: String? = null,
    val isLoadingFileContent: Boolean = false,
    val isSavingFile: Boolean = false,
    val infoMessage: String? = null,
    val error: String? = null
)

data class GitHubPagesUiState(
    val isDeploying: Boolean = false,
    val progressMessage: String? = null,
    val lastRepoFullName: String? = null,
    val lastPagesUrl: String? = null,
    val lastStatus: String? = null,
    val lastRunId: Long? = null,
    val lastWorkflowUrl: String? = null,
    val error: String? = null
)

data class WhatsNewUiState(
    val showModal: Boolean = false,
    val previousVersion: String = "",
    val releaseTag: String = "",
    val releaseNotes: String = "",
    val isLoading: Boolean = false
)

data class ExploreGitHubUiState(
    val query: String = "",
    val selectedFilter: String = "TRENDING",
    val sortBy: String = "stars",
    val page: Int = 1,
    val canLoadMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val downloadingRepoFullName: String? = null,
    val repos: List<GitHubRepoItem> = emptyList(),
    val preview: com.example.data.model.GitHubRepoPreviewData? = null,
    val infoMessage: String? = null,
    val error: String? = null
)

data class SelfUpdateUiState(
    val repoFullName: String = "mohmaedeslam00116/Buildbox",
    val isChecking: Boolean = false,
    val updateInfo: com.example.data.repository.AppUpdateInfo? = null,
    val error: String? = null
)

data class ApkInstallUiState(
    val isOpen: Boolean = false,
    val buildRun: BuildRunEntity? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedFile: File? = null,
    val error: String? = null,
    val hasInstallPermission: Boolean = true,
    val hasNotificationPermission: Boolean = true,
    val pendingAutoInstallAfterPermission: Boolean = false
)

data class GitHubSecretPushState(
    val isLoadingRepos: Boolean = false,
    val availableRepos: List<GitHubRepoItem> = emptyList(),
    val selectedRepoFullName: String = "",
    val isCheckingSecret: Boolean = false,
    val secretExistsInRepo: Boolean? = null,
    val secretUpdatedAt: String? = null,
    val isPushingSecret: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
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

    private var oauthPollingJob: Job? = null
    private var pendingPkceSession: PkceHelper.PkceSession? = null

    val hasCompletedOnboarding: StateFlow<Boolean?> = preferences.hasCompletedOnboarding
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hasSeenAppGuide: StateFlow<Boolean> = preferences.hasSeenAppGuide
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isAuthenticated: StateFlow<Boolean?> = preferences.isAuthenticated
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userProfile: StateFlow<GitHubUserProfile?> = preferences.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val oauthClientId: StateFlow<String> = preferences.oauthClientId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val oauthScopes: StateFlow<String> = preferences.oauthScopes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.DARK)

    val isArabicRtl: StateFlow<Boolean> = preferences.isArabicRtl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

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

    private val _newProjectUploadState = MutableStateFlow(NewProjectUploadUiState())
    val newProjectUploadState: StateFlow<NewProjectUploadUiState> = _newProjectUploadState.asStateFlow()

    private val _repoFilesState = MutableStateFlow(RepoFilesUiState())
    val repoFilesState: StateFlow<RepoFilesUiState> = _repoFilesState.asStateFlow()

    private val _wizardDraft = MutableStateFlow(WizardDraft())
    val wizardDraft: StateFlow<WizardDraft> = _wizardDraft.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _activeBuildRunId = MutableStateFlow<String?>(null)
    val activeBuildRunId: StateFlow<String?> = _activeBuildRunId.asStateFlow()

    private val _pagesState = MutableStateFlow(GitHubPagesUiState())
    val pagesState: StateFlow<GitHubPagesUiState> = _pagesState.asStateFlow()

    private var lastNotifiedUpdateTag: String? = null
    private val _selfUpdateState = MutableStateFlow(SelfUpdateUiState())
    val selfUpdateState: StateFlow<SelfUpdateUiState> = _selfUpdateState.asStateFlow()

    private val _whatsNewState = MutableStateFlow(WhatsNewUiState())
    val whatsNewState: StateFlow<WhatsNewUiState> = _whatsNewState.asStateFlow()

    init {
        viewModelScope.launch {
            if (preferences.hasCorruptedOrUnreadableSession.first()) {
                preferences.clearSession()
                _authState.update {
                    it.copy(errorMessage = "تعذّر فك تشفير جلسة GitHub السابقة (ربما بعد استعادة النسخة الاحتياطية). يرجى إعادة تسجيل الدخول.")
                }
            } else {
                repository.reconcileActiveBuilds()
            }
            val currentVersion = com.example.BuildConfig.VERSION_NAME
            val seen = preferences.lastSeenVersion.first().trim()
            val onboardingDone = preferences.hasCompletedOnboarding.first()
            val isUpdated = if (seen.isBlank()) {
                onboardingDone
            } else {
                repository.isNewerAppVersion(currentVersion, seen)
            }
            if (isUpdated) {
                openWhatsNew(previousVersion = seen)
            } else if (seen.isBlank()) {
                preferences.setLastSeenVersion(currentVersion)
            }
        }
    }

    private val _apkInstallState = MutableStateFlow(ApkInstallUiState())
    val apkInstallState: StateFlow<ApkInstallUiState> = _apkInstallState.asStateFlow()

    private val _isSyncingUnifiedKey = MutableStateFlow(false)
    val isSyncingUnifiedKey: StateFlow<Boolean> = _isSyncingUnifiedKey.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _exploreGitHubState = MutableStateFlow(ExploreGitHubUiState())

    private val _secretPushState = MutableStateFlow(GitHubSecretPushState())
    val secretPushState: StateFlow<GitHubSecretPushState> = _secretPushState.asStateFlow()
    val exploreGitHubState: StateFlow<ExploreGitHubUiState> = _exploreGitHubState.asStateFlow()

    private val _isRefreshingLogs = MutableStateFlow(false)
    val isRefreshingLogs: StateFlow<Boolean> = _isRefreshingLogs.asStateFlow()

    val selectedProject: StateFlow<ProjectEntity?> = combine(projects, _selectedProjectId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeBuildRun: StateFlow<BuildRunEntity?> = combine(buildRuns, _activeBuildRunId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun markAppGuideSeen() {
        viewModelScope.launch { preferences.setAppGuideSeen() }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingDone(true)
        }
    }

    fun startOAuthLogin(clientId: String, onSuccess: () -> Unit) {
        oauthPollingJob?.cancel()
        viewModelScope.launch {
            _authState.value = AuthUiState(isConnecting = true)
            val startRes = repository.startOAuthDeviceFlow(clientId)
            startRes.fold(
                onSuccess = { prompt ->
                    _authState.value = AuthUiState(isConnecting = true, oauthPrompt = prompt)
                    oauthPollingJob = viewModelScope.launch {
                        val pollRes = repository.pollOAuthDeviceToken(prompt)
                        pollRes.fold(
                            onSuccess = {
                                _authState.value = AuthUiState(isConnecting = false, oauthPrompt = null)
                                loadRepositories()
                                syncUnifiedAccountKeystore(silent = true)
                                onSuccess()
                            },
                            onFailure = { err ->
                                _authState.value = AuthUiState(
                                    isConnecting = false,
                                    oauthPrompt = null,
                                    errorMessage = err.message ?: "فشل تسجيل الدخول عبر GitHub OAuth."
                                )
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _authState.value = AuthUiState(
                        isConnecting = false,
                        oauthPrompt = null,
                        errorMessage = err.message ?: "تعذّر بدء مصادقة OAuth."
                    )
                }
            )
        }
    }

    fun checkOAuthNow(onSuccess: () -> Unit) {
        val prompt = _authState.value.oauthPrompt ?: return
        viewModelScope.launch {
            val res = repository.checkOAuthDeviceTokenOnce(prompt)
            res.onSuccess { profile ->
                if (profile != null) {
                    oauthPollingJob?.cancel()
                    _authState.value = AuthUiState(isConnecting = false, oauthPrompt = null)
                    loadRepositories()
                    syncUnifiedAccountKeystore(silent = true)
                    onSuccess()
                }
            }
        }
    }

    fun createWebOAuthAuthorizationUrl(clientId: String): String {
        val session = PkceHelper.createSession()
        pendingPkceSession = session
        return Uri.Builder()
            .scheme("https")
            .authority("github.com")
            .path("login/oauth/authorize")
            .appendQueryParameter("client_id", clientId.trim())
            .appendQueryParameter("redirect_uri", "buildbox://oauth/callback")
            .appendQueryParameter("scope", "repo workflow user")
            .appendQueryParameter("state", session.state)
            .appendQueryParameter("code_challenge", session.codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()
            .toString()
    }

    fun handleWebOAuthCallback(code: String, state: String? = null, onSuccess: () -> Unit) {
        val clientId = oauthClientId.value.ifBlank { com.example.BuildConfig.GITHUB_OAUTH_CLIENT_ID }
        if (clientId.isBlank()) {
            _authState.value = AuthUiState(
                isConnecting = false,
                errorMessage = "معرف تطبيق GitHub OAuth غير متوفر."
            )
            return
        }
        val pkce = pendingPkceSession
        if (pkce != null && !state.isNullOrBlank() && state != pkce.state) {
            pendingPkceSession = null
            _authState.value = AuthUiState(
                isConnecting = false,
                errorMessage = "فشل التحقق الأمني لطلب تسجيل الدخول (state mismatch). يرجى المحاولة مرة أخرى."
            )
            return
        }
        pendingPkceSession = null
        viewModelScope.launch {
            _authState.value = AuthUiState(isConnecting = true)
            val res = repository.exchangeWebOAuthCode(
                clientId = clientId,
                code = code,
                codeVerifier = pkce?.codeVerifier
            )
            res.fold(
                onSuccess = {
                    _authState.value = AuthUiState(isConnecting = false)
                    loadRepositories()
                    syncUnifiedAccountKeystore(silent = true)
                    onSuccess()
                },
                onFailure = { err ->
                    _authState.value = AuthUiState(
                        isConnecting = false,
                        errorMessage = err.message ?: "فشل إكمال تسجيل الدخول عبر GitHub."
                    )
                }
            )
        }
    }

    fun cancelOAuthLogin() {
        oauthPollingJob?.cancel()
        oauthPollingJob = null
        _authState.value = AuthUiState(isConnecting = false, oauthPrompt = null)
    }

    fun connectWithToken(token: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isConnecting = true)
            val result = repository.connectWithToken(token)
            result.fold(
                onSuccess = {
                    _authState.value = AuthUiState(isConnecting = false)
                    loadRepositories()
                    syncUnifiedAccountKeystore(silent = true)
                    onSuccess()
                },
                onFailure = { err ->
                    _authState.value = AuthUiState(
                        isConnecting = false,
                        errorMessage = err.message ?: "تعذّر الاتصال بحساب GitHub."
                    )
                }
            )
        }
    }

    fun disconnectGitHub(onDone: () -> Unit) {
        viewModelScope.launch {
            oauthPollingJob?.cancel()
            repository.disconnectGitHub()
            onDone()
        }
    }

    fun clearAuthError() {
        _authState.update { it.copy(errorMessage = null) }
    }

    fun startNewWizard() {
        val selectedKeystore = keystores.value.firstOrNull { it.isSelected }?.fileName ?: "buildbox-upload.jks"
        _wizardDraft.value = WizardDraft(keystoreName = selectedKeystore)
        _newProjectUploadState.value = NewProjectUploadUiState()
    }

    fun inspectSelectedZip(uri: Uri) {
        viewModelScope.launch {
            _newProjectUploadState.update { it.copy(isInspecting = true, errorMessage = null) }
            val result = repository.inspectProjectZip(uri)
            result.fold(
                onSuccess = { info ->
                    _newProjectUploadState.value = NewProjectUploadUiState(
                        isInspecting = false,
                        zipInfo = info
                    )
                    _wizardDraft.update { it.copy(framework = info.detectedFramework) }
                },
                onFailure = { err ->
                    _newProjectUploadState.value = NewProjectUploadUiState(
                        isInspecting = false,
                        errorMessage = err.message ?: "تعذّر فحص ملف المشروع."
                    )
                }
            )
        }
    }

    fun createNewRepoAndBuild(
        repoName: String,
        description: String,
        isPrivate: Boolean,
        framework: ProjectFramework,
        buildType: BuildOutputType,
        useExistingWorkflowIfPresent: Boolean,
        enableGitHubReleases: Boolean = false,
        autoBumpVersion: Boolean = false,
        releaseNotes: String = "",
        onStarted: (BuildRunEntity) -> Unit
    ) {
        val zipInfo = _newProjectUploadState.value.zipInfo
        if (zipInfo == null) {
            _newProjectUploadState.update { it.copy(errorMessage = "يرجى اختيار ملف مشروع (.zip) من هاتفك أولاً.") }
            return
        }
        viewModelScope.launch {
            _newProjectUploadState.update {
                it.copy(isUploading = true, errorMessage = null, progressMessage = "جاري تجهيز الملف للرفع في الخلفية...")
            }
            val stagedFile = repository.stageZipToCache(Uri.parse(zipInfo.uriString)).getOrElse { err ->
                _newProjectUploadState.update {
                    it.copy(
                        isUploading = false,
                        progressMessage = null,
                        errorMessage = err.message ?: "تعذّر تجهيز ملف الـ ZIP للرفع."
                    )
                }
                return@launch
            }
            val input = workDataOf(
                BuildUploadWorker.KEY_MODE to BuildUploadWorker.MODE_CREATE_REPO,
                BuildUploadWorker.KEY_STAGED_ZIP_PATH to stagedFile.absolutePath,
                BuildUploadWorker.KEY_ZIP_URI to zipInfo.uriString,
                BuildUploadWorker.KEY_REPO_NAME to repoName,
                BuildUploadWorker.KEY_DESCRIPTION to description,
                BuildUploadWorker.KEY_IS_PRIVATE to isPrivate,
                BuildUploadWorker.KEY_FRAMEWORK to framework.name,
                BuildUploadWorker.KEY_BUILD_TYPE to buildType.name,
                BuildUploadWorker.KEY_USE_EXISTING_WORKFLOW to useExistingWorkflowIfPresent,
                BuildUploadWorker.KEY_ENABLE_RELEASES to enableGitHubReleases,
                BuildUploadWorker.KEY_AUTO_BUMP to autoBumpVersion,
                BuildUploadWorker.KEY_RELEASE_NOTES to releaseNotes
            )
            val request = BuildUploadScheduler.enqueueUpload(getApplication(), input)
            val finalInfo = WorkManager.getInstance(getApplication())
                .getWorkInfoByIdFlow(request.id)
                .onEach { info ->
                    if (info != null && !info.state.isFinished) {
                        val msg = info.progress.getString(BuildUploadWorker.KEY_PROGRESS)
                        if (!msg.isNullOrBlank()) {
                            _newProjectUploadState.update { it.copy(progressMessage = msg) }
                        }
                    }
                }
                .firstOrNull { it != null && it.state.isFinished }
            if (finalInfo?.state == WorkInfo.State.SUCCEEDED) {
                val runId = finalInfo.outputData.getString(BuildUploadWorker.KEY_RESULT_RUN_ID).orEmpty()
                val run = if (runId.isNotBlank()) repository.getBuildRunById(runId) else null
                _newProjectUploadState.update { it.copy(isUploading = false, progressMessage = null) }
                if (run != null) {
                    _selectedProjectId.value = run.projectId
                    _activeBuildRunId.value = run.id
                    onStarted(run)
                }
            } else {
                val errMsg = finalInfo?.outputData?.getString(BuildUploadWorker.KEY_ERROR)
                    ?: "فشل إنشاء المستودع وبدء البناء."
                _newProjectUploadState.update {
                    it.copy(isUploading = false, progressMessage = null, errorMessage = errMsg)
                }
            }
        }
    }

    fun openProjectConfigInWizard(project: ProjectEntity) {
        val repoItem = GitHubRepoItem(
            fullName = project.repoFullName,
            name = project.repoFullName.substringAfterLast("/"),
            isPrivate = true,
            language = if (project.framework == ProjectFramework.FLUTTER) "Dart" else "Kotlin",
            updatedLabel = "متزامن",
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
                iconKey = framework.iconKey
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
                            error = if (expired) "انتهت صلاحية جلسة GitHub" else (err.message ?: "فشل جلب المستودعات"),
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
                    _actionError.value = err.message ?: "فشل بدء البناء."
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
                    _actionError.value = err.message ?: "فشل تشغيل البناء."
                }
            )
        }
    }

    fun loadExploreGitHub(
        query: String = _exploreGitHubState.value.query,
        filterKey: String = _exploreGitHubState.value.selectedFilter,
        sortBy: String = _exploreGitHubState.value.sortBy,
        append: Boolean = false
    ) {
        val targetPage = if (append) _exploreGitHubState.value.page + 1 else 1
        viewModelScope.launch {
            _exploreGitHubState.update {
                it.copy(
                    query = query,
                    selectedFilter = filterKey,
                    sortBy = sortBy,
                    isLoading = !append,
                    isLoadingMore = append,
                    error = null,
                    infoMessage = null
                )
            }
            repository.exploreGitHubRepositories(
                query = query,
                filterKey = filterKey,
                sortBy = sortBy,
                page = targetPage
            ).onSuccess { (items, hasMore) ->
                _exploreGitHubState.update { current ->
                    val merged = if (append) {
                        (current.repos + items).distinctBy { it.fullName }
                    } else {
                        items
                    }
                    current.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        page = targetPage,
                        canLoadMore = hasMore,
                        repos = merged
                    )
                }
            }.onFailure { err ->
                _exploreGitHubState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = err.message ?: "تعذّر جلب مستودعات GitHub."
                    )
                }
            }
        }
    }

    fun updateExploreQuery(query: String) {
        _exploreGitHubState.update { it.copy(query = query) }
    }

    fun openExploreRepoPreview(repo: GitHubRepoItem) {
        _exploreGitHubState.update {
            it.copy(
                preview = com.example.data.model.GitHubRepoPreviewData(
                    repo = repo,
                    currentPath = "",
                    isLoading = true
                )
            )
        }
        viewModelScope.launch {
            val (readmeRes, filesRes) = coroutineScope {
                val readmeDeferred = async {
                    repository.fetchRepoReadme(repo.fullName, repo.defaultBranch)
                }
                val filesDeferred = async {
                    repository.listRepoDirectory(repo.fullName, "", repo.defaultBranch)
                }
                readmeDeferred.await() to filesDeferred.await()
            }
            _exploreGitHubState.update { current ->
                val currentPreview = current.preview ?: return@update current
                if (currentPreview.repo.fullName != repo.fullName) return@update current
                current.copy(
                    preview = currentPreview.copy(
                        readmeMarkdown = readmeRes.getOrDefault(""),
                        entries = filesRes.getOrDefault(emptyList()),
                        isLoading = false,
                        error = filesRes.exceptionOrNull()?.message
                    )
                )
            }
        }
    }

    fun navigateExplorePreviewPath(path: String) {
        val currentPreview = _exploreGitHubState.value.preview ?: return
        _exploreGitHubState.update {
            it.copy(
                preview = currentPreview.copy(
                    currentPath = path,
                    isLoading = true,
                    error = null,
                    openedFilePath = null,
                    openedFileContent = null,
                    isLoadingFile = false
                )
            )
        }
        viewModelScope.launch {
            repository.listRepoDirectory(
                repoFullName = currentPreview.repo.fullName,
                path = path,
                branch = currentPreview.repo.defaultBranch
            ).onSuccess { entries ->
                _exploreGitHubState.update { current ->
                    val latest = current.preview ?: return@update current
                    current.copy(preview = latest.copy(entries = entries, isLoading = false))
                }
            }.onFailure { err ->
                _exploreGitHubState.update { current ->
                    val latest = current.preview ?: return@update current
                    current.copy(preview = latest.copy(isLoading = false, error = err.message ?: "تعذّر فتح المجلد."))
                }
            }
        }
    }


    fun openExploreFilePreview(entry: GitHubRepoTreeEntry) {
        val current = _exploreGitHubState.value.preview ?: return
        viewModelScope.launch {
            _exploreGitHubState.update {
                it.copy(
                    preview = current.copy(
                        openedFilePath = entry.path,
                        openedFileContent = null,
                        isLoadingFile = true,
                        error = null
                    )
                )
            }
            val result = repository.fetchRepoFileText(
                repoFullName = current.repo.fullName,
                path = entry.path,
                branch = current.repo.defaultBranch
            )
            _exploreGitHubState.update { state ->
                val cur = state.preview ?: return@update state
                state.copy(
                    preview = result.fold(
                        onSuccess = { content ->
                            cur.copy(openedFileContent = content, isLoadingFile = false)
                        },
                        onFailure = { err ->
                            cur.copy(isLoadingFile = false, error = err.message ?: "تعذّر فتح الملف.")
                        }
                    )
                )
            }
        }
    }

    fun closeExploreFilePreview() {
        _exploreGitHubState.update { state ->
            val cur = state.preview ?: return@update state
            state.copy(
                preview = cur.copy(
                    openedFilePath = null,
                    openedFileContent = null,
                    isLoadingFile = false,
                    error = null
                )
            )
        }
    }

    fun closeExploreRepoPreview() {
        _exploreGitHubState.update { it.copy(preview = null) }
    }

    fun downloadExploreRepoZip(repo: GitHubRepoItem) {
        if (_exploreGitHubState.value.downloadingRepoFullName != null) return
        viewModelScope.launch {
            _exploreGitHubState.update {
                it.copy(
                    downloadingRepoFullName = repo.fullName,
                    error = null,
                    infoMessage = null
                )
            }
            repository.downloadRepoZipToDownloads(repo.fullName, repo.defaultBranch)
                .onSuccess { savedLabel ->
                    _exploreGitHubState.update {
                        it.copy(
                            downloadingRepoFullName = null,
                            infoMessage = "تم تنزيل ${repo.name} بنجاح إلى: $savedLabel"
                        )
                    }
                }
                .onFailure { err ->
                    _exploreGitHubState.update {
                        it.copy(
                            downloadingRepoFullName = null,
                            error = err.message ?: "تعذّر تنزيل المشروع."
                        )
                    }
                }
        }
    }

    fun clearExploreMessages() {
        _exploreGitHubState.update { it.copy(infoMessage = null, error = null) }
    }

    fun refreshFailedRunLogs(buildRun: BuildRunEntity) {
        if (_isRefreshingLogs.value) return
        viewModelScope.launch {
            _isRefreshingLogs.value = true
            val result = repository.refreshFailedRunLogs(buildRun)
            result.onFailure { err ->
                _actionError.value = err.message ?: "تعذّر جلب سجل البناء من GitHub."
            }
            _isRefreshingLogs.value = false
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
                    signApp = false,
                    keystoreName = keystores.value.firstOrNull { it.isSelected }?.fileName ?: "buildbox-upload.jks",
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
                    _actionError.value = err.message ?: "فشل إعادة البناء."
                }
            )
        }
    }

    fun openGitHubRepoAsProject(repo: GitHubRepoItem, onReady: () -> Unit) {
        viewModelScope.launch {
            val existing = projects.value.firstOrNull { it.repoFullName.equals(repo.fullName, ignoreCase = true) }
            val project = existing ?: ProjectEntity(
                id = "repo-" + repo.fullName.lowercase().replace(Regex("[^a-z0-9]+"), "-"),
                name = repo.name,
                repoFullName = repo.fullName,
                branch = repo.defaultBranch.ifBlank { "main" },
                framework = ProjectFramework.CUSTOM_REPO,
                packageName = "com.buildbox.${repo.name.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                versionName = "1.0.0",
                versionCode = 1,
                buildType = BuildOutputType.DEBUG_APK,
                signApp = false,
                keystoreName = "",
                sdkVersion = "",
                envVars = "",
                autoBuildOnPush = true,
                autoGenerateWorkflow = false,
                customWorkflowYaml = null,
                iconKey = if (repo.isPrivate) "lock" else "cloud_download",
                updatedAtMillis = System.currentTimeMillis()
            )
            repository.saveProject(project)
            _selectedProjectId.value = project.id
            onReady()
            syncProjectRuns(project)
            loadProjectFiles(project)
        }
    }

    fun toggleRepoVisibility(repoFullName: String, makePrivate: Boolean) {
        viewModelScope.launch {
            val res = repository.updateRepoVisibility(repoFullName, makePrivate)
            res.fold(
                onSuccess = { actualPrivate ->
                    _repoPickerState.update { state ->
                        state.copy(
                            repos = state.repos.map { repo ->
                                if (repo.fullName.equals(repoFullName, ignoreCase = true)) {
                                    repo.copy(isPrivate = actualPrivate)
                                } else repo
                            }
                        )
                    }
                    val msg = if (actualPrivate) "تم تحويل $repoFullName إلى خاص" else "تم تحويل $repoFullName إلى عام"
                    Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    _actionError.value = err.message ?: "تعذّر تغيير خصوصية المستودع."
                }
            )
        }
    }

    fun syncProjectRuns(project: ProjectEntity) {
        viewModelScope.launch {
            repository.syncRepoRunsFromGitHub(project)
        }
    }

    fun loadProjectFiles(project: ProjectEntity) {
        viewModelScope.launch {
            _repoFilesState.update { it.copy(isLoadingFiles = true, error = null) }
            val res = repository.fetchRepoFiles(project.repoFullName, project.branch)
            res.fold(
                onSuccess = { list ->
                    _repoFilesState.update { it.copy(isLoadingFiles = false, files = list, error = null) }
                },
                onFailure = { err ->
                    _repoFilesState.update { it.copy(isLoadingFiles = false, error = err.message ?: "تعذّر جلب الملفات") }
                }
            )
        }
    }

    fun updateFileSearch(query: String) {
        _repoFilesState.update { it.copy(searchQuery = query) }
    }

    fun openRepoFile(project: ProjectEntity, path: String) {
        viewModelScope.launch {
            _repoFilesState.update { it.copy(openedFilePath = path, isLoadingFileContent = true, error = null) }
            val res = repository.readRepoFileText(project.repoFullName, project.branch, path)
            res.fold(
                onSuccess = { (content, sha) ->
                    _repoFilesState.update {
                        it.copy(
                            isLoadingFileContent = false,
                            openedFileContent = content,
                            openedFileSha = sha
                        )
                    }
                },
                onFailure = { err ->
                    _repoFilesState.update {
                        it.copy(
                            isLoadingFileContent = false,
                            openedFilePath = null,
                            error = err.message ?: "تعذّر فتح الملف"
                        )
                    }
                }
            )
        }
    }

    fun closeRepoFile() {
        _repoFilesState.update {
            it.copy(openedFilePath = null, openedFileContent = "", openedFileSha = null)
        }
    }

    fun saveRepoFile(
        project: ProjectEntity,
        path: String,
        content: String,
        commitMessage: String,
        existingSha: String?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _repoFilesState.update { it.copy(isSavingFile = true, error = null) }
            val res = repository.saveRepoFile(project.repoFullName, project.branch, path, content, commitMessage, existingSha)
            res.fold(
                onSuccess = {
                    _repoFilesState.update { it.copy(isSavingFile = false, openedFilePath = null) }
                    loadProjectFiles(project)
                    Toast.makeText(getApplication(), "تم حفظ $path في المستودع", Toast.LENGTH_SHORT).show()
                    onSaved()
                },
                onFailure = { err ->
                    _repoFilesState.update { it.copy(isSavingFile = false, error = err.message ?: "فشل حفظ الملف") }
                }
            )
        }
    }

    fun deleteMultipleFiles(project: ProjectEntity, paths: Set<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            _repoFilesState.update { it.copy(isSavingFile = true, error = null) }
            val res = repository.deleteMultipleRepoPaths(project.repoFullName, project.branch, paths)
            res.fold(
                onSuccess = { count ->
                    _repoFilesState.update { it.copy(isSavingFile = false, openedFilePath = null) }
                    loadProjectFiles(project)
                    Toast.makeText(getApplication(), "تم حذف $count ملف بنجاح", Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    _repoFilesState.update { it.copy(isSavingFile = false, error = err.message ?: "فشل حذف الملفات المحددة") }
                }
            )
        }
    }

    fun deleteAllFiles(project: ProjectEntity) {
        viewModelScope.launch {
            _repoFilesState.update { it.copy(isSavingFile = true, error = null) }
            val res = repository.deleteAllRepoFiles(project.repoFullName, project.branch)
            res.fold(
                onSuccess = { count ->
                    _repoFilesState.update { it.copy(isSavingFile = false, openedFilePath = null) }
                    loadProjectFiles(project)
                    Toast.makeText(getApplication(), "تم تفريغ المستودع (حذف $count ملف)", Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    _repoFilesState.update { it.copy(isSavingFile = false, error = err.message ?: "فشل تفريغ المستودع") }
                }
            )
        }
    }

    fun deleteRepoFile(project: ProjectEntity, path: String, sha: String) {
        viewModelScope.launch {
            _repoFilesState.update { it.copy(isSavingFile = true, error = null) }
            val res = repository.deleteRepoFile(project.repoFullName, project.branch, path, sha)
            res.fold(
                onSuccess = {
                    _repoFilesState.update { it.copy(isSavingFile = false, openedFilePath = null) }
                    loadProjectFiles(project)
                    Toast.makeText(getApplication(), "تم حذف $path", Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    _repoFilesState.update { it.copy(isSavingFile = false, error = err.message ?: "فشل حذف الملف") }
                }
            )
        }
    }

    fun clearRepoInfoMessage() {
        _repoFilesState.update { it.copy(infoMessage = null) }
    }

    fun uploadZipUpdateForProject(
        project: ProjectEntity,
        zipUri: Uri,
        buildType: BuildOutputType = project.buildType,
        enableGitHubReleases: Boolean = false,
        autoBumpVersion: Boolean = false,
        pushCodeOnly: Boolean = false,
        releaseNotes: String = "",
        onStarted: (BuildRunEntity?) -> Unit
    ) {
        viewModelScope.launch {
            _repoFilesState.update {
                it.copy(
                    isUpdatingZip = true,
                    zipProgress = if (pushCodeOnly) "جاري تجهيز رفع الكود في الخلفية..." else "جاري تجهيز التحديث في الخلفية...",
                    infoMessage = null,
                    error = null
                )
            }
            val stagedFile = repository.stageZipToCache(zipUri).getOrElse { err ->
                _repoFilesState.update {
                    it.copy(isUpdatingZip = false, zipProgress = null, error = err.message ?: "تعذّر تجهيز ملف الـ ZIP.")
                }
                return@launch
            }
            val input = workDataOf(
                BuildUploadWorker.KEY_MODE to BuildUploadWorker.MODE_UPDATE_REPO,
                BuildUploadWorker.KEY_STAGED_ZIP_PATH to stagedFile.absolutePath,
                BuildUploadWorker.KEY_ZIP_URI to zipUri.toString(),
                BuildUploadWorker.KEY_PROJECT_ID to project.id,
                BuildUploadWorker.KEY_BUILD_TYPE to buildType.name,
                BuildUploadWorker.KEY_ENABLE_RELEASES to enableGitHubReleases,
                BuildUploadWorker.KEY_AUTO_BUMP to autoBumpVersion,
                BuildUploadWorker.KEY_PUSH_CODE_ONLY to pushCodeOnly,
                BuildUploadWorker.KEY_RELEASE_NOTES to releaseNotes
            )
            val request = BuildUploadScheduler.enqueueUpload(getApplication(), input)
            val finalInfo = WorkManager.getInstance(getApplication())
                .getWorkInfoByIdFlow(request.id)
                .onEach { info ->
                    if (info != null && !info.state.isFinished) {
                        val msg = info.progress.getString(BuildUploadWorker.KEY_PROGRESS)
                        if (!msg.isNullOrBlank()) {
                            _repoFilesState.update { it.copy(zipProgress = msg) }
                        }
                    }
                }
                .firstOrNull { it != null && it.state.isFinished }
            if (finalInfo?.state == WorkInfo.State.SUCCEEDED) {
                val runId = finalInfo.outputData.getString(BuildUploadWorker.KEY_RESULT_RUN_ID).orEmpty()
                val run = if (runId.isNotBlank()) repository.getBuildRunById(runId) else null
                _repoFilesState.update {
                    it.copy(
                        isUpdatingZip = false,
                        zipProgress = null,
                        infoMessage = if (run == null) "تم رفع الكود إلى المستودع بنجاح (بدون تشغيل بناء أو Release)." else null
                    )
                }
                if (run != null) {
                    _activeBuildRunId.value = run.id
                }
                loadProjectFiles(project)
                onStarted(run)
            } else {
                val errMsg = finalInfo?.outputData?.getString(BuildUploadWorker.KEY_ERROR) ?: "فشل رفع التحديث"
                _repoFilesState.update {
                    it.copy(isUpdatingZip = false, zipProgress = null, error = errMsg)
                }
            }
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
                    _actionError.value = err.message ?: "فشل إنشاء ملف Keystore."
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
            Toast.makeText(ctx, "المفتاح محفوظ في خزنة التطبيق: ${keystore.fileName}", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(path))
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(Intent.createChooser(intent, "تصدير ${keystore.fileName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(ctx, "تعذّر تصدير ${keystore.fileName}", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsNew(previousVersion: String = "") {
        _whatsNewState.update {
            it.copy(
                showModal = true,
                previousVersion = previousVersion,
                isLoading = it.releaseNotes.isBlank()
            )
        }
        if (_whatsNewState.value.releaseNotes.isBlank()) {
            val repoName = _selfUpdateState.value.repoFullName
            viewModelScope.launch {
                val info = repository.fetchReleaseByVersion(repoName, com.example.BuildConfig.VERSION_NAME).getOrNull()
                _whatsNewState.update {
                    it.copy(
                        isLoading = false,
                        releaseTag = info?.latestTag.orEmpty(),
                        releaseNotes = info?.releaseNotes.orEmpty()
                    )
                }
            }
        }
    }

    fun dismissWhatsNew() {
        _whatsNewState.update { it.copy(showModal = false) }
        viewModelScope.launch {
            preferences.setLastSeenVersion(com.example.BuildConfig.VERSION_NAME)
        }
    }

    fun checkForSelfUpdateSilently() {
        val repoName = _selfUpdateState.value.repoFullName
        viewModelScope.launch {
            repository.checkBuildBoxSelfUpdate(repoName).onSuccess { info ->
                _selfUpdateState.update { it.copy(updateInfo = info, error = null) }
                if (info.isNewerAvailable && lastNotifiedUpdateTag != info.latestTag) {
                    lastNotifiedUpdateTag = info.latestTag
                    repository.showAppUpdateNotification(info.latestTag, info.releaseNotes)
                }
            }
        }
    }

    fun checkForSelfUpdate(repoFullName: String) {
        viewModelScope.launch {
            _selfUpdateState.update { it.copy(repoFullName = repoFullName, isChecking = true, error = null) }
            val res = repository.checkBuildBoxSelfUpdate(repoFullName)
            res.fold(
                onSuccess = { info ->
                    _selfUpdateState.update { it.copy(isChecking = false, updateInfo = info, error = null) }
                    if (info.isNewerAvailable && lastNotifiedUpdateTag != info.latestTag) {
                        lastNotifiedUpdateTag = info.latestTag
                        repository.showAppUpdateNotification(info.latestTag, info.releaseNotes)
                    }
                },
                onFailure = { err ->
                    _selfUpdateState.update {
                        it.copy(isChecking = false, updateInfo = null, error = err.message ?: "تعذّر التحقق من التحديثات")
                    }
                }
            )
        }
    }

    fun installSelfUpdateFromRelease() {
        val info = _selfUpdateState.value.updateInfo ?: return
        val dummyRun = BuildRunEntity(
            id = "self-update-${info.latestTag}",
            projectId = "self-update",
            projectName = "BuildBox",
            repoFullName = _selfUpdateState.value.repoFullName,
            branch = "main",
            versionName = info.latestTag,
            versionCode = 0,
            buildType = BuildOutputType.DEBUG_APK,
            status = BuildStatus.SUCCESS,
            runNumber = 0,
            githubRunId = null,
            commitSha = info.latestTag,
            elapsedSeconds = 0,
            progressPercent = 100,
            currentStepIndex = 0,
            artifactName = info.assetName,
            artifactSizeMb = String.format(java.util.Locale.US, "%.1f MB", (info.assetSizeBytes / (1024.0 * 1024.0)).coerceAtLeast(0.1)),
            artifactDownloadUrl = info.assetApiUrl,
            errorHeadline = null,
            errorDetail = null,
            errorSuggestion = null,
            logsText = "",
            startedAtMillis = System.currentTimeMillis(),
            finishedAtMillis = System.currentTimeMillis(),
            iconKey = "android"
        )
        _apkInstallState.value = ApkInstallUiState(
            isOpen = true,
            buildRun = dummyRun,
            isDownloading = true,
            hasInstallPermission = hasInstallPackagesPermission(),
            hasNotificationPermission = hasNotificationsPermission()
        )
        viewModelScope.launch {
            val res = repository.downloadReleaseApkAsset(info.assetApiUrl, info.assetName) { downloaded, total ->
                val progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                _apkInstallState.update {
                    it.copy(downloadedBytes = downloaded, totalBytes = total, downloadProgress = progress)
                }
            }
            res.fold(
                onSuccess = { file ->
                    _apkInstallState.update {
                        it.copy(isDownloading = false, downloadProgress = 1f, downloadedFile = file, error = null)
                    }
                },
                onFailure = { err ->
                    _apkInstallState.update {
                        it.copy(isDownloading = false, error = err.message ?: "فشل تنزيل التحديث")
                    }
                }
            )
        }
    }

    fun syncUnifiedAccountKeystore(silent: Boolean = false) {
        viewModelScope.launch {
            _isSyncingUnifiedKey.value = true
            val res = repository.ensureAccountUnifiedKeystore(forceSync = !silent)
            _isSyncingUnifiedKey.value = false
            res.fold(
                onSuccess = { ks ->
                    _wizardDraft.update { it.copy(keystoreName = ks.fileName) }
                    if (!silent) {
                        Toast.makeText(getApplication(), "تمت مزامنة مفتاح التوقيع الموحّد بنجاح", Toast.LENGTH_SHORT).show()
                    }
                },
                onFailure = { err ->
                    if (!silent) {
                        _actionError.value = err.message ?: "تعذّر مزامنة مفتاح التوقيع الموحّد."
                    }
                }
            )
        }
    }

    fun hasInstallPackagesPermission(): Boolean {
        val ctx = getApplication<Application>()
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            ctx.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun hasNotificationsPermission(): Boolean {
        val ctx = getApplication<Application>()
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openInstallUnknownSourcesSettings(markPendingAutoInstall: Boolean = false) {
        val ctx = getApplication<Application>()
        if (markPendingAutoInstall) {
            _apkInstallState.update { it.copy(pendingAutoInstallAfterPermission = true) }
        }
        val permIntent = Intent(
            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${ctx.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(permIntent) }.onFailure {
            _actionError.value = "تعذّر فتح إعدادات تثبيت التطبيقات."
        }
    }

    fun openApkInstallSheet(buildRun: BuildRunEntity, startDownloadImmediately: Boolean = true) {
        val installPerm = hasInstallPackagesPermission()
        val notifPerm = hasNotificationsPermission()
        _apkInstallState.value = ApkInstallUiState(
            isOpen = true,
            buildRun = buildRun,
            isDownloading = startDownloadImmediately,
            hasInstallPermission = installPerm,
            hasNotificationPermission = notifPerm
        )
        if (startDownloadImmediately) {
            startApkDownloadForSheet(buildRun)
        }
    }

    private fun startApkDownloadForSheet(buildRun: BuildRunEntity) {
        viewModelScope.launch {
            _apkInstallState.update {
                it.copy(isDownloading = true, downloadProgress = 0f, downloadedBytes = 0L, totalBytes = 0L, error = null)
            }
            val res = repository.downloadAndExtractArtifact(buildRun) { downloaded, total ->
                val progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                _apkInstallState.update {
                    it.copy(
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        downloadProgress = progress
                    )
                }
            }
            res.fold(
                onSuccess = { file ->
                    _apkInstallState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadedFile = file,
                            error = null
                        )
                    }
                },
                onFailure = { err ->
                    _apkInstallState.update {
                        it.copy(
                            isDownloading = false,
                            error = err.message ?: "فشل تنزيل ملف APK من GitHub."
                        )
                    }
                }
            )
        }
    }

    fun retryApkDownload() {
        val run = _apkInstallState.value.buildRun ?: return
        startApkDownloadForSheet(run)
    }

    fun closeApkInstallSheet() {
        _apkInstallState.value = ApkInstallUiState()
    }

    fun refreshInstallPermissions() {
        val installPerm = hasInstallPackagesPermission()
        val notifPerm = hasNotificationsPermission()
        val state = _apkInstallState.value
        _apkInstallState.update {
            it.copy(
                hasInstallPermission = installPerm,
                hasNotificationPermission = notifPerm,
                pendingAutoInstallAfterPermission = false
            )
        }
        val file = state.downloadedFile
        if (installPerm && state.pendingAutoInstallAfterPermission && file != null && file.name.endsWith(".apk")) {
            launchInstallForFile(file)
        }
    }

    fun launchInstallFromSheet() {
        val state = _apkInstallState.value
        val file = state.downloadedFile ?: return
        if (!hasInstallPackagesPermission()) {
            openInstallUnknownSourcesSettings(markPendingAutoInstall = true)
            return
        }
        launchInstallForFile(file)
    }

    private fun launchInstallForFile(file: File) {
        val ctx = getApplication<Application>()
        runCatching {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(installIntent)
        }.onFailure {
            _actionError.value = "تعذّر فتح مثبّت النظام لهذا الملف."
        }
    }

    fun shareDownloadedApkFromSheet() {
        val state = _apkInstallState.value
        val file = state.downloadedFile ?: return
        val ctx = getApplication<Application>()
        runCatching {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "تطبيق ${state.buildRun?.projectName ?: ""} (${file.name})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(Intent.createChooser(shareIntent, "مشاركة ${file.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            _actionError.value = "تعذّر مشاركة الملف."
        }
    }

    fun saveDownloadedApkToUri(destUri: Uri) {
        val file = _apkInstallState.value.downloadedFile ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("تعذّر فتح مسار الحفظ")
            }.onSuccess {
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                    Toast.makeText(getApplication(), "تم حفظ ${file.name} بنجاح", Toast.LENGTH_LONG).show()
                }
            }.onFailure { err ->
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                    _actionError.value = err.message ?: "فشل حفظ الملف."
                }
            }
        }
    }

    fun downloadOrShareArtifact(buildRun: BuildRunEntity, isShare: Boolean, installAfterDownload: Boolean = false) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            Toast.makeText(ctx, "جاري تنزيل الحزمة من GitHub...", Toast.LENGTH_SHORT).show()
            val res = repository.downloadAndExtractArtifact(buildRun)
            res.fold(
                onSuccess = { file ->
                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                    if (isShare) {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "*/*"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, "تطبيق ${buildRun.projectName} (${file.name})")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        ctx.startActivity(Intent.createChooser(shareIntent, "مشاركة ${file.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else if (installAfterDownload && file.name.endsWith(".apk")) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && !ctx.packageManager.canRequestPackageInstalls()) {
                            Toast.makeText(ctx, "يرجى تفعيل إذن تثبيت التطبيقات من هذا المصدر ثم إعادة المحاولة", Toast.LENGTH_LONG).show()
                            val permIntent = Intent(
                                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:${ctx.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { ctx.startActivity(permIntent) }
                        } else {
                            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/vnd.android.package-archive")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { ctx.startActivity(installIntent) }.onFailure {
                                _actionError.value = "تعذّر فتح المثبت. تم حفظ الملف في: ${file.name}"
                            }
                        }
                    } else {
                        Toast.makeText(ctx, "تم تنزيل ${file.name} بنجاح", Toast.LENGTH_LONG).show()
                    }
                },
                onFailure = { err ->
                    _actionError.value = err.message ?: "فشل تنزيل الحزمة من GitHub."
                }
            )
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
            latest == null -> "لا يوجد"
            latest.status == BuildStatus.RUNNING -> "قيد التشغيل"
            else -> {
                val mins = ((System.currentTimeMillis() - latest.startedAtMillis) / 60_000L).coerceAtLeast(1)
                if (mins < 60) "منذ $mins د" else if (mins < 1440) "منذ ${mins / 60} س" else "منذ ${mins / 1440} ي"
            }
        }
        return Triple(total, rate, lastLabel)
    }

    fun deployToGitHubPages(
        fileUri: Uri,
        fileName: String,
        createNewRepo: Boolean,
        newRepoName: String,
        existingRepoFullName: String,
        isPrivate: Boolean,
        buildMode: BuildBoxRepository.PagesBuildMode
    ) {
        viewModelScope.launch {
            _pagesState.update {
                it.copy(isDeploying = true, progressMessage = "جاري تجهيز ملفات الموقع...", error = null)
            }
            val res = repository.deployGitHubPagesSite(
                fileUri = fileUri,
                fileName = fileName,
                createNewRepo = createNewRepo,
                newRepoName = newRepoName,
                existingRepoFullName = existingRepoFullName,
                isPrivate = isPrivate,
                buildMode = buildMode
            ) { msg ->
                _pagesState.update { it.copy(progressMessage = msg) }
            }
            res.fold(
                onSuccess = { result ->
                    _pagesState.update {
                        it.copy(
                            isDeploying = false,
                            progressMessage = null,
                            lastRepoFullName = result.repoFullName,
                            lastPagesUrl = result.pagesUrl,
                            lastStatus = result.status,
                            lastRunId = result.runId,
                            lastWorkflowUrl = result.workflowHtmlUrl,
                            error = null
                        )
                    }
                    loadRepositories()
                    if (result.status != "deployed" && result.status != "failed") {
                        monitorPagesDeployment(result.repoFullName, result.runId)
                    }
                },
                onFailure = { err ->
                    _pagesState.update {
                        it.copy(
                            isDeploying = false,
                            progressMessage = null,
                            error = err.message ?: "فشل نشر الموقع على GitHub Pages"
                        )
                    }
                }
            )
        }
    }

    private fun monitorPagesDeployment(repoFullName: String, runId: Long?) {
        viewModelScope.launch {
            repeat(45) {
                kotlinx.coroutines.delay(4000L)
                val live = repository.getGitHubPagesStatus(repoFullName, runId).getOrNull() ?: return@repeat
                _pagesState.update {
                    it.copy(
                        lastPagesUrl = live.pagesUrl ?: it.lastPagesUrl,
                        lastStatus = live.status,
                        lastRunId = live.runId ?: it.lastRunId,
                        lastWorkflowUrl = live.workflowHtmlUrl ?: it.lastWorkflowUrl
                    )
                }
                if (live.status == "deployed" || live.status == "failed") {
                    return@launch
                }
            }
        }
    }

    fun refreshGitHubPagesStatus(repoFullName: String) {
        viewModelScope.launch {
            val currentRunId = _pagesState.value.lastRunId
            repository.getGitHubPagesStatus(repoFullName, currentRunId).fold(
                onSuccess = { live ->
                    _pagesState.update {
                        it.copy(
                            lastPagesUrl = live.pagesUrl ?: it.lastPagesUrl,
                            lastStatus = live.status,
                            lastRunId = live.runId ?: it.lastRunId,
                            lastWorkflowUrl = live.workflowHtmlUrl ?: it.lastWorkflowUrl,
                            error = null
                        )
                    }
                },
                onFailure = { err ->
                    _pagesState.update { it.copy(error = err.message ?: "تعذّر تحديث حالة GitHub Pages") }
                }
            )
        }
    }

    fun clearPagesError() {
        _pagesState.update { it.copy(error = null) }
    }


    fun loadReposForSecretPush() {
        if (_secretPushState.value.isLoadingRepos) return
        viewModelScope.launch {
            _secretPushState.update { it.copy(isLoadingRepos = true, statusMessage = null, isError = false) }
            repository.listRepositoriesForSigningSecrets().fold(
                onSuccess = { repos ->
                    _secretPushState.update { cur ->
                        val defaultRepo = cur.selectedRepoFullName.ifBlank {
                            projects.value.firstOrNull()?.repoFullName.orEmpty().ifBlank {
                                repos.firstOrNull()?.fullName.orEmpty()
                            }
                        }
                        cur.copy(
                            isLoadingRepos = false,
                            availableRepos = repos,
                            selectedRepoFullName = defaultRepo
                        )
                    }
                    val chosen = _secretPushState.value.selectedRepoFullName
                    if (chosen.contains("/")) {
                        checkSelectedRepoSecretStatus(chosen)
                    }
                },
                onFailure = { err ->
                    _secretPushState.update {
                        it.copy(
                            isLoadingRepos = false,
                            statusMessage = err.message ?: "تعذّر جلب قائمة المستودعات.",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun selectRepoForSecretPush(repoFullName: String) {
        val trimmed = repoFullName.trim()
        _secretPushState.update {
            it.copy(
                selectedRepoFullName = trimmed,
                secretExistsInRepo = null,
                secretUpdatedAt = null,
                statusMessage = null,
                isError = false
            )
        }
        if (trimmed.contains("/") && trimmed.substringAfter("/").isNotBlank()) {
            checkSelectedRepoSecretStatus(trimmed)
        }
    }

    private fun checkSelectedRepoSecretStatus(repoFullName: String) {
        viewModelScope.launch {
            _secretPushState.update { it.copy(isCheckingSecret = true) }
            repository.checkRepoSigningSecretStatus(repoFullName, "SIGNING_KEY_BASE64").fold(
                onSuccess = { status ->
                    _secretPushState.update {
                        if (it.selectedRepoFullName.equals(repoFullName, ignoreCase = true)) {
                            it.copy(
                                isCheckingSecret = false,
                                secretExistsInRepo = status.exists,
                                secretUpdatedAt = status.updatedAt
                            )
                        } else {
                            it.copy(isCheckingSecret = false)
                        }
                    }
                },
                onFailure = {
                    _secretPushState.update { it.copy(isCheckingSecret = false, secretExistsInRepo = null) }
                }
            )
        }
    }

    fun pushUnifiedKeyToRepoSecret(repoFullName: String, secretName: String = "SIGNING_KEY_BASE64") {
        val target = repoFullName.trim()
        if (!target.contains("/") || target.substringAfter("/").isBlank()) {
            _secretPushState.update {
                it.copy(statusMessage = "أدخل اسم المستودع بصيغة owner/repo.", isError = true)
            }
            return
        }
        if (_secretPushState.value.isPushingSecret) return
        viewModelScope.launch {
            _secretPushState.update {
                it.copy(isPushingSecret = true, statusMessage = null, isError = false)
            }
            repository.pushUnifiedSigningKeyToRepoSecret(target, secretName).fold(
                onSuccess = { result ->
                    _secretPushState.update {
                        it.copy(
                            isPushingSecret = false,
                            secretExistsInRepo = true,
                            statusMessage = if (result.createdNew) {
                                "تم تشفير وإضافة ${result.secretName} بنجاح في ${result.repoFullName}."
                            } else {
                                "تم تحديث ${result.secretName} بنجاح في ${result.repoFullName}."
                            },
                            isError = false
                        )
                    }
                    checkSelectedRepoSecretStatus(target)
                },
                onFailure = { err ->
                    _secretPushState.update {
                        it.copy(
                            isPushingSecret = false,
                            statusMessage = err.message ?: "تعذّر حفظ السر في GitHub Secrets.",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun clearSecretPushMessage() {
        _secretPushState.update { it.copy(statusMessage = null, isError = false) }
    }

}
