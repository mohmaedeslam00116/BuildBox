package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.BuildStatus
import com.example.ui.BuildBoxViewModel
import com.example.ui.components.ApkInstallAndPermissionsSheet
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.components.BottomTab
import com.example.ui.components.InAppTourOverlay
import com.example.ui.components.LocalTourRegistry
import com.example.ui.components.TourTargetRegistry
import com.example.ui.components.buildBoxTourSteps
import com.example.ui.screens.BuildConfigurationScreen
import com.example.ui.screens.BuildFailedScreen
import com.example.ui.screens.BuildHistoryScreen
import com.example.ui.screens.BuildInProgressScreen
import com.example.ui.screens.BuildSuccessScreen
import com.example.ui.screens.ConnectGitHubScreen
import com.example.ui.screens.CreateNewProjectScreen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.ui.screens.EmptyErrorStatesScreen
import com.example.ui.screens.ExploreGitHubScreen
import kotlinx.coroutines.launch
import com.example.ui.screens.GitHubPagesScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LearningCenterScreen
import com.example.ui.screens.KeystoreManagerScreen
import com.example.ui.screens.AppGuideScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProjectDetailsScreen
import com.example.ui.screens.ProjectsListScreen
import com.example.ui.screens.SelectRepositoryBranchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WorkflowPreviewScreen
import com.example.ui.stringsFor
import com.example.ui.theme.BuildBoxTheme

object BuildBoxRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val APP_GUIDE = "app_guide"
    const val LEARNING_CENTER = "learning_center"
    const val CONNECT_GITHUB = "connect_github"
    const val HOME = "home"
    const val EXPLORE_GITHUB = "explore_github"
    const val PROJECTS = "projects"
    const val PAGES = "pages"
    const val PROJECT_DETAILS = "project_details"
    const val BUILDS = "builds"
    const val SETTINGS = "settings"
    const val CREATE_PROJECT = "create_project"
    const val SELECT_REPO = "select_repo"
    const val BUILD_CONFIG = "build_config"
    const val KEYSTORE_MANAGER = "keystore_manager"
    const val WORKFLOW_PREVIEW = "workflow_preview"
    const val BUILD_IN_PROGRESS = "build_in_progress"
    const val BUILD_SUCCESS = "build_success"
    const val BUILD_FAILED = "build_failed"
    const val EMPTY_ERROR_STATES = "empty_error_states"
}

data class PendingOAuthCallback(val code: String, val state: String?)

class MainActivity : ComponentActivity() {
    private val pendingOAuthCallback = androidx.compose.runtime.mutableStateOf<PendingOAuthCallback?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleOAuthIntent(intent)
        enableEdgeToEdge()
        setContent {
            BuildBoxApp(
                pendingOAuthCallback = pendingOAuthCallback.value,
                onOAuthCodeConsumed = { pendingOAuthCallback.value = null }
            )
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun handleOAuthIntent(intent: android.content.Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "buildbox" && data.host == "oauth" && data.path?.startsWith("/callback") == true) {
            val code = data.getQueryParameter("code")
            val state = data.getQueryParameter("state")
            if (!code.isNullOrBlank()) {
                pendingOAuthCallback.value = PendingOAuthCallback(code = code, state = state)
            }
        }
    }
}

@Composable
fun BuildBoxApp(
    viewModel: BuildBoxViewModel = viewModel(),
    pendingOAuthCallback: PendingOAuthCallback? = null,
    onOAuthCodeConsumed: () -> Unit = {}
) {
    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()
    val hasSeenAppGuide by viewModel.hasSeenAppGuide.collectAsStateWithLifecycle()
    val tourRegistry = remember { TourTargetRegistry() }
    var isTourActive by remember { mutableStateOf(false) }
    var tourStepIndex by remember { mutableIntStateOf(0) }
    val isAuthenticated by viewModel.isAuthenticated.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val oauthClientId by viewModel.oauthClientId.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isArabicRtl by viewModel.isArabicRtl.collectAsStateWithLifecycle()
    val notifyFinished by viewModel.notifyFinished.collectAsStateWithLifecycle()
    val notifyFailed by viewModel.notifyFailed.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val buildRuns by viewModel.buildRuns.collectAsStateWithLifecycle()
    val keystores by viewModel.keystores.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val repoPickerState by viewModel.repoPickerState.collectAsStateWithLifecycle()
    val repoFilesState by viewModel.repoFilesState.collectAsStateWithLifecycle()
    val newProjectUploadState by viewModel.newProjectUploadState.collectAsStateWithLifecycle()
    val wizardDraft by viewModel.wizardDraft.collectAsStateWithLifecycle()
    val selectedProject by viewModel.selectedProject.collectAsStateWithLifecycle()
    val activeBuildRun by viewModel.activeBuildRun.collectAsStateWithLifecycle()
    val exploreGitHubState by viewModel.exploreGitHubState.collectAsStateWithLifecycle()
    val isRefreshingLogs by viewModel.isRefreshingLogs.collectAsStateWithLifecycle()
    val apkInstallState by viewModel.apkInstallState.collectAsStateWithLifecycle()
    val pagesState by viewModel.pagesState.collectAsStateWithLifecycle()
    val selfUpdateState by viewModel.selfUpdateState.collectAsStateWithLifecycle()
    val whatsNewState by viewModel.whatsNewState.collectAsStateWithLifecycle()
    val isSyncingUnifiedKey by viewModel.isSyncingUnifiedKey.collectAsStateWithLifecycle()
    val secretPushState by viewModel.secretPushState.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    LaunchedEffect(actionError) {
        if (actionError != null) {
            Toast.makeText(context, actionError, Toast.LENGTH_LONG).show()
            viewModel.clearActionError()
        }
    }

    val strings = remember(isArabicRtl) { stringsFor(isArabicRtl) }

    BuildBoxTheme(
        themeMode = themeMode,
        isArabicRtl = isArabicRtl
    ) {
        val navController = rememberNavController()

        LaunchedEffect(isTourActive, tourStepIndex) {
            tourRegistry.activeTargetKey = if (isTourActive) {
                buildBoxTourSteps.getOrNull(tourStepIndex)?.targetKey
            } else {
                null
            }
        if (isTourActive) {
            val step = buildBoxTourSteps.getOrNull(tourStepIndex)
            if (step != null) {
                val route = when (step.tab) {
                    BottomTab.HOME -> BuildBoxRoutes.HOME
                    BottomTab.PROJECTS -> BuildBoxRoutes.PROJECTS
                    BottomTab.PAGES -> BuildBoxRoutes.PAGES
                    BottomTab.BUILDS -> BuildBoxRoutes.BUILDS
                    BottomTab.SETTINGS -> BuildBoxRoutes.SETTINGS
                }
                if (navController.currentDestination?.route != route) {
                    navController.navigate(route) {
                        popUpTo(BuildBoxRoutes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    }

    LaunchedEffect(pendingOAuthCallback) {
            if (pendingOAuthCallback != null) {
                val cb = pendingOAuthCallback
                onOAuthCodeConsumed()
                viewModel.handleWebOAuthCallback(code = cb.code, state = cb.state) {
                    navController.navigate(BuildBoxRoutes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }

        fun navigateBottomTab(tab: BottomTab) {
            val dest = when (tab) {
                BottomTab.HOME -> BuildBoxRoutes.HOME
                BottomTab.PROJECTS -> BuildBoxRoutes.PROJECTS
                BottomTab.PAGES -> BuildBoxRoutes.PAGES
                BottomTab.BUILDS -> BuildBoxRoutes.BUILDS
                BottomTab.SETTINGS -> BuildBoxRoutes.SETTINGS
            }
            navController.navigate(dest) {
                popUpTo(BuildBoxRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun openBuildRunScreen(runId: String, status: BuildStatus) {
            viewModel.selectBuildRun(runId)
            val route = when (status) {
                BuildStatus.RUNNING -> BuildBoxRoutes.BUILD_IN_PROGRESS
                BuildStatus.SUCCESS -> BuildBoxRoutes.BUILD_SUCCESS
                BuildStatus.FAILED, BuildStatus.CANCELLED -> BuildBoxRoutes.BUILD_FAILED
            }
            navController.navigate(route)
        }

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val drawerScope = rememberCoroutineScope()
        val currentBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = currentBackStackEntry?.destination?.route
        val drawerEnabled = currentRoute !in setOf(
            BuildBoxRoutes.SPLASH,
            BuildBoxRoutes.ONBOARDING,
            BuildBoxRoutes.APP_GUIDE,
            BuildBoxRoutes.CONNECT_GITHUB
        )

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerEnabled,
            drawerContent = {
                BuildBoxSidebarDrawer(
                    currentRoute = currentRoute,
                    userLogin = userProfile?.login,
                    projects = projects,
                    onNavigateRoute = { route ->
                        drawerScope.launch { drawerState.close() }
                        when (route) {
                            BuildBoxRoutes.HOME -> navigateBottomTab(BottomTab.HOME)
                            BuildBoxRoutes.PROJECTS -> navigateBottomTab(BottomTab.PROJECTS)
                            BuildBoxRoutes.BUILDS -> navigateBottomTab(BottomTab.BUILDS)
                            BuildBoxRoutes.PAGES -> navigateBottomTab(BottomTab.PAGES)
                            BuildBoxRoutes.SETTINGS -> navigateBottomTab(BottomTab.SETTINGS)
                            else -> {
                                if (currentRoute != route) {
                                    navController.navigate(route) {
                                        popUpTo(BuildBoxRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }
                    },
                    onOpenProject = { projectId ->
                        drawerScope.launch { drawerState.close() }
                        viewModel.selectProject(projectId)
                        navController.navigate(BuildBoxRoutes.PROJECT_DETAILS) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        ) {
        CompositionLocalProvider(LocalTourRegistry provides tourRegistry) {
            Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = BuildBoxRoutes.SPLASH,
            enterTransition = {
                fadeIn(animationSpec = tween(240)) + slideInHorizontally(
                    initialOffsetX = { it / 10 },
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(180)) + slideOutHorizontally(
                    targetOffsetX = { -it / 12 },
                    animationSpec = tween(220)
                )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(240)) + slideInHorizontally(
                    initialOffsetX = { -it / 10 },
                    animationSpec = tween(260)
                )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(180)) + slideOutHorizontally(
                    targetOffsetX = { it / 10 },
                    animationSpec = tween(220)
                )
            }
        ) {
            composable(BuildBoxRoutes.SPLASH) {
                SplashScreen(
                    hasCompletedOnboarding = hasCompletedOnboarding,
                    isAuthenticated = isAuthenticated,
                    onNavigateToOnboarding = {
                        navController.navigate(BuildBoxRoutes.ONBOARDING) {
                            popUpTo(BuildBoxRoutes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToConnect = {
                        navController.navigate(BuildBoxRoutes.CONNECT_GITHUB) {
                            popUpTo(BuildBoxRoutes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(BuildBoxRoutes.HOME) {
                            popUpTo(BuildBoxRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(BuildBoxRoutes.ONBOARDING) {
                OnboardingScreen(
                    onFinished = {
                        viewModel.completeOnboarding()
                        navController.navigate(BuildBoxRoutes.CONNECT_GITHUB) {
                            popUpTo(BuildBoxRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(BuildBoxRoutes.CONNECT_GITHUB) {
                val finishLogin = {
                    if (!hasSeenAppGuide) {
                        tourStepIndex = 0
                        isTourActive = true
                    }
                    navController.navigate(BuildBoxRoutes.HOME) {
                        popUpTo(BuildBoxRoutes.CONNECT_GITHUB) { inclusive = true }
                    }
                }
                ConnectGitHubScreen(
                    authState = authState,
                    savedClientId = oauthClientId,
                    onStartOAuth = { clientId ->
                        viewModel.startOAuthLogin(clientId) { finishLogin() }
                    },
                    onCancelOAuth = { viewModel.cancelOAuthLogin() },
                    onCheckOAuthNow = {
                        viewModel.checkOAuthNow { finishLogin() }
                    },
                    onConnectWithToken = { token ->
                        viewModel.connectWithToken(token) { finishLogin() }
                    },
                    onClearError = { viewModel.clearAuthError() }
                )
            }

            composable(BuildBoxRoutes.LEARNING_CENTER) {
                LearningCenterScreen(
                    onBack = { navController.popBackStack() },
                    onReplayTour = {
                        navController.popBackStack()
                        tourStepIndex = 0
                        isTourActive = true
                    }
                )
            }

            composable(BuildBoxRoutes.APP_GUIDE) {
                val isFirstPostLogin = !hasSeenAppGuide || navController.previousBackStackEntry == null
                AppGuideScreen(
                    isPostLoginFlow = isFirstPostLogin,
                    onFinish = {
                        viewModel.markAppGuideSeen()
                        if (isFirstPostLogin) {
                            navController.navigate(BuildBoxRoutes.HOME) {
                                popUpTo(BuildBoxRoutes.APP_GUIDE) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(BuildBoxRoutes.HOME) {
                HomeDashboardScreen(
                    userProfile = userProfile,
                    uploadState = newProjectUploadState,
                    strings = strings,
                    selfUpdateInfo = selfUpdateState.updateInfo,
                    onInstallSelfUpdate = { viewModel.installSelfUpdateFromRelease() },
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onNavigateTab = ::navigateBottomTab,
                    onOpenSettings = { navigateBottomTab(BottomTab.SETTINGS) },
                    onOpenLearningCenter = { navController.navigate(BuildBoxRoutes.LEARNING_CENTER) },
                    onDisconnect = {
                        viewModel.disconnectGitHub {
                            navController.navigate(BuildBoxRoutes.CONNECT_GITHUB) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onPickZipUri = viewModel::inspectSelectedZip,
                    onCreateRepoAndBuild = { repoName, isPrivate, buildType, enableGitHubReleases, autoBumpVersion, releaseNotes ->
                        viewModel.createNewRepoAndBuild(
                            repoName = repoName,
                            description = "",
                            isPrivate = isPrivate,
                            framework = wizardDraft.framework,
                            buildType = buildType,
                            useExistingWorkflowIfPresent = true,
                            enableGitHubReleases = enableGitHubReleases,
                            autoBumpVersion = autoBumpVersion,
                            releaseNotes = releaseNotes
                        ) {
                            navController.navigate(BuildBoxRoutes.PROJECT_DETAILS)
                        }
                    }
                )
            }

            composable(BuildBoxRoutes.CREATE_PROJECT) {
                CreateNewProjectScreen(
                    uploadState = newProjectUploadState,
                    onPickZipUri = viewModel::inspectSelectedZip,
                    onCreateRepoAndBuild = { repoName, description, isPrivate ->
                        viewModel.createNewRepoAndBuild(
                            repoName = repoName,
                            description = description,
                            isPrivate = isPrivate,
                            framework = wizardDraft.framework,
                            buildType = com.example.data.model.BuildOutputType.DEBUG_APK,
                            useExistingWorkflowIfPresent = true
                        ) {
                            navController.navigate(BuildBoxRoutes.BUILD_IN_PROGRESS) {
                                popUpTo(BuildBoxRoutes.HOME)
                            }
                        }
                    },
                    onImportExistingRepo = {
                        viewModel.loadRepositories()
                        navController.navigate(BuildBoxRoutes.SELECT_REPO)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(BuildBoxRoutes.SELECT_REPO) {
                SelectRepositoryBranchScreen(
                    repoState = repoPickerState,
                    selectedRepo = wizardDraft.selectedRepo,
                    selectedBranch = wizardDraft.branch,
                    onSearchChange = viewModel::updateRepoSearch,
                    onSelectRepo = viewModel::selectRepository,
                    onSelectBranch = viewModel::selectBranch,
                    onRetryLoad = viewModel::loadRepositories,
                    onReconnectGitHub = {
                        navController.navigate(BuildBoxRoutes.CONNECT_GITHUB)
                    },
                    onBack = { navController.popBackStack() },
                    onContinue = { navController.navigate(BuildBoxRoutes.BUILD_CONFIG) }
                )
            }

            composable(BuildBoxRoutes.BUILD_CONFIG) {
                BuildConfigurationScreen(
                    draft = wizardDraft,
                    onUpdateConfig = { appName, pkg, vName, vCode, bType, sign, sdk, env, icon ->
                        viewModel.updateWizardConfig(
                            appName = appName,
                            packageName = pkg,
                            versionName = vName,
                            versionCode = vCode,
                            buildType = bType,
                            signApp = sign,
                            sdkVersion = sdk,
                            envVars = env,
                            iconKey = icon
                        )
                    },
                    onOpenKeystoreManager = {
                        navController.navigate(BuildBoxRoutes.KEYSTORE_MANAGER)
                    },
                    onOpenYamlPreview = {
                        navController.navigate(BuildBoxRoutes.WORKFLOW_PREVIEW)
                    },
                    onStartBuild = {
                        viewModel.triggerBuildFromWizard(commitWorkflow = true) { _ ->
                            navController.navigate(BuildBoxRoutes.BUILD_IN_PROGRESS) {
                                popUpTo(BuildBoxRoutes.HOME)
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(BuildBoxRoutes.KEYSTORE_MANAGER) {
                KeystoreManagerScreen(
                    keystores = keystores,
                    userLogin = userProfile?.login,
                    isSyncingUnifiedKey = isSyncingUnifiedKey,
                    secretPushState = secretPushState,
                    onSyncUnifiedKey = { viewModel.syncUnifiedAccountKeystore(silent = false) },
                    onOpenSecretPushSheet = { viewModel.loadReposForSecretPush() },
                    onSelectSecretTargetRepo = viewModel::selectRepoForSecretPush,
                    onPushSecretToRepo = { repo -> viewModel.pushUnifiedKeyToRepoSecret(repo) },
                    onClearSecretPushMessage = viewModel::clearSecretPushMessage,
                    onSelectKeystore = viewModel::selectKeystore,
                    onExportKeystore = viewModel::exportKeystore,
                    onCreateKeystore = viewModel::createKeystore,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(BuildBoxRoutes.WORKFLOW_PREVIEW) {
                WorkflowPreviewScreen(
                    autoGenerate = wizardDraft.autoGenerateWorkflow,
                    yamlContent = viewModel.currentWorkflowYaml(),
                    onToggleAutoGenerate = viewModel::setAutoGenerateWorkflow,
                    onManualYamlChange = viewModel::updateManualYaml,
                    onCommitAndBuild = {
                        viewModel.triggerBuildFromWizard(commitWorkflow = true) { _ ->
                            navController.navigate(BuildBoxRoutes.BUILD_IN_PROGRESS) {
                                popUpTo(BuildBoxRoutes.HOME)
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(BuildBoxRoutes.BUILD_IN_PROGRESS) {
                BuildInProgressScreen(
                    buildRun = activeBuildRun,
                    onCancelBuild = viewModel::cancelBuild,
                    onBuildSucceeded = { run ->
                        viewModel.selectBuildRun(run.id)
                        navController.navigate(BuildBoxRoutes.BUILD_SUCCESS) {
                            popUpTo(BuildBoxRoutes.BUILD_IN_PROGRESS) { inclusive = true }
                        }
                    },
                    onBuildFailed = { run ->
                        viewModel.selectBuildRun(run.id)
                        navController.navigate(BuildBoxRoutes.BUILD_FAILED) {
                            popUpTo(BuildBoxRoutes.BUILD_IN_PROGRESS) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(BuildBoxRoutes.BUILD_SUCCESS) {
                BuildSuccessScreen(
                    buildRun = activeBuildRun,
                    onDownloadArtifact = { run -> viewModel.openApkInstallSheet(run, startDownloadImmediately = true) },
                    onInstallArtifact = { run -> viewModel.openApkInstallSheet(run, startDownloadImmediately = true) },
                    onShareArtifact = { run -> viewModel.downloadOrShareArtifact(run, isShare = true) },
                    onRerunBuild = { run ->
                        viewModel.rerunBuild(run) {
                            navController.navigate(BuildBoxRoutes.BUILD_IN_PROGRESS) {
                                popUpTo(BuildBoxRoutes.BUILD_SUCCESS) { inclusive = true }
                            }
                        }
                    },
                    onClose = {
                        navController.navigate(BuildBoxRoutes.HOME) {
                            popUpTo(BuildBoxRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }

            composable(BuildBoxRoutes.BUILD_FAILED) {
                BuildFailedScreen(
                    buildRun = activeBuildRun,
                    isRefreshingLogs = isRefreshingLogs,
                    onRefreshLogs = { run -> viewModel.refreshFailedRunLogs(run) },
                    onRetryBuild = { run ->
                        viewModel.rerunBuild(run) {
                            navController.navigate(BuildBoxRoutes.BUILD_IN_PROGRESS) {
                                popUpTo(BuildBoxRoutes.BUILD_FAILED) { inclusive = true }
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(BuildBoxRoutes.PAGES) {
                GitHubPagesScreen(
                    pagesState = pagesState,
                    repoState = repoPickerState,
                    strings = strings,
                    onNavigateTab = ::navigateBottomTab,
                    onLoadRepositories = { viewModel.loadRepositories() },
                    onDeploySite = viewModel::deployToGitHubPages,
                    onRefreshStatus = viewModel::refreshGitHubPagesStatus,
                    onClearError = viewModel::clearPagesError
                )
            }

            composable(BuildBoxRoutes.BUILDS) {
                BuildHistoryScreen(
                    buildRuns = buildRuns,
                    strings = strings,
                    onNavigateTab = ::navigateBottomTab,
                    onOpenBuildRun = { run -> openBuildRunScreen(run.id, run.status) },
                    onRerunBuild = { run ->
                        viewModel.rerunBuild(run) {
                            navController.navigate(BuildBoxRoutes.BUILD_IN_PROGRESS)
                        }
                    },
                    onDeleteBuild = viewModel::deleteBuildRun,
                    onStartNewBuild = {
                        viewModel.startNewWizard()
                        navController.navigate(BuildBoxRoutes.CREATE_PROJECT)
                    }
                )
            }

            composable(BuildBoxRoutes.EXPLORE_GITHUB) {
                ExploreGitHubScreen(
                    state = exploreGitHubState,
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onBack = { navController.popBackStack() },
                    onQueryChange = viewModel::updateExploreQuery,
                    onSearch = {
                        viewModel.loadExploreGitHub(
                            query = exploreGitHubState.query,
                            filterKey = exploreGitHubState.selectedFilter,
                            sortBy = exploreGitHubState.sortBy
                        )
                    },
                    onSelectFilter = { filterKey ->
                        viewModel.loadExploreGitHub(
                            query = exploreGitHubState.query,
                            filterKey = filterKey,
                            sortBy = exploreGitHubState.sortBy
                        )
                    },
                    onSelectSort = { sortBy ->
                        viewModel.loadExploreGitHub(
                            query = exploreGitHubState.query,
                            filterKey = exploreGitHubState.selectedFilter,
                            sortBy = sortBy
                        )
                    },
                    onLoadMore = {
                        viewModel.loadExploreGitHub(
                            query = exploreGitHubState.query,
                            filterKey = exploreGitHubState.selectedFilter,
                            sortBy = exploreGitHubState.sortBy,
                            append = true
                        )
                    },
                    onOpenPreview = viewModel::openExploreRepoPreview,
                    onClosePreview = viewModel::closeExploreRepoPreview,
                    onNavigatePreviewPath = viewModel::navigateExplorePreviewPath,
                    onOpenPreviewFile = viewModel::openExploreFilePreview,
                    onClosePreviewFile = viewModel::closeExploreFilePreview,
                    onSearchTopic = { topic ->
                        viewModel.loadExploreGitHub(
                            query = topic,
                            filterKey = "TRENDING",
                            sortBy = exploreGitHubState.sortBy
                        )
                    },
                    onDownloadRepoZip = viewModel::downloadExploreRepoZip,
                    onDismissMessage = viewModel::clearExploreMessages
                )
            }

            composable(BuildBoxRoutes.PROJECTS) {
                ProjectsListScreen(
                    repoState = repoPickerState,
                    strings = strings,
                    onNavigateTab = ::navigateBottomTab,
                    onLoadRepositories = viewModel::loadRepositories,
                    onSearchChange = viewModel::updateRepoSearch,
                    onSelectRepo = { repo ->
                        viewModel.openGitHubRepoAsProject(repo) {
                            navController.navigate(BuildBoxRoutes.PROJECT_DETAILS)
                        }
                    },
                    onToggleVisibility = { repo, makePrivate ->
                        viewModel.toggleRepoVisibility(repo.fullName, makePrivate)
                    },
                    onReconnectGitHub = {
                        navController.navigate(BuildBoxRoutes.CONNECT_GITHUB)
                    }
                )
            }

            composable(BuildBoxRoutes.PROJECT_DETAILS) {
                val projectRuns = remember(buildRuns, selectedProject) {
                    buildRuns.filter { it.projectId == selectedProject?.id }
                }
                ProjectDetailsScreen(
                    selectedProject = selectedProject,
                    projectBuilds = projectRuns,
                    activeBuildRun = activeBuildRun,
                    repoFilesState = repoFilesState,
                    onBack = { navController.popBackStack() },
                    onSelectRun = { run -> viewModel.selectBuildRun(run.id) },
                    onTriggerBuild = { proj ->
                        viewModel.triggerBuildForProject(proj) {}
                    },
                    onRerunBuild = { run ->
                        viewModel.rerunBuild(run) {}
                    },
                    onCancelBuild = viewModel::cancelBuild,
                    onDeleteBuild = viewModel::deleteBuildRun,
                    onDownloadArtifact = { run -> viewModel.openApkInstallSheet(run, startDownloadImmediately = true) },
                    onInstallArtifact = { run -> viewModel.openApkInstallSheet(run, startDownloadImmediately = true) },
                    onShareArtifact = { run -> viewModel.downloadOrShareArtifact(run, isShare = true) },
                    onSyncRuns = viewModel::syncProjectRuns,
                    onLoadFiles = viewModel::loadProjectFiles,
                    onSearchFiles = viewModel::updateFileSearch,
                    onOpenFile = viewModel::openRepoFile,
                    onCloseFile = viewModel::closeRepoFile,
                    onSaveFile = { proj, path, content, msg, sha ->
                        viewModel.saveRepoFile(proj, path, content, msg, sha) {}
                    },
                    onDeleteFile = viewModel::deleteRepoFile,
                    onDeleteMultipleFiles = viewModel::deleteMultipleFiles,
                    onDeleteAllFiles = viewModel::deleteAllFiles,
                    onToggleRepoVisibility = { proj, makePrivate ->
                        viewModel.toggleRepoVisibility(proj.repoFullName, makePrivate)
                    },
                    onClearInfoMessage = viewModel::clearRepoInfoMessage,
                    onUploadZipUpdate = { proj, uri, buildType, enableReleases, autoBump, pushCodeOnly, releaseNotes ->
                        viewModel.uploadZipUpdateForProject(
                            project = proj,
                            zipUri = uri,
                            buildType = buildType,
                            enableGitHubReleases = enableReleases,
                            autoBumpVersion = autoBump,
                            pushCodeOnly = pushCodeOnly,
                            releaseNotes = releaseNotes
                        ) {}
                    }
                )
            }

            composable(BuildBoxRoutes.SETTINGS) {
                val storageLabel = remember(buildRuns, keystores) { viewModel.computeStorageUsedLabel() }
                SettingsScreen(
                    userProfile = userProfile,
                    themeMode = themeMode,
                    isArabicRtl = isArabicRtl,
                    notifyFinished = notifyFinished,
                    notifyFailed = notifyFailed,
                    storageUsedLabel = storageLabel,
                    selfUpdateState = selfUpdateState,
                    onCheckSelfUpdate = viewModel::checkForSelfUpdate,
                    onInstallSelfUpdate = viewModel::installSelfUpdateFromRelease,
                    onOpenWhatsNew = { viewModel.openWhatsNew("") },
                    strings = strings,
                    onNavigateTab = ::navigateBottomTab,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetArabicRtl = viewModel::setArabicRtl,
                    onSetNotifyFinished = viewModel::setNotifyFinished,
                    onSetNotifyFailed = viewModel::setNotifyFailed,
                    onOpenKeystoreManager = {
                        navController.navigate(BuildBoxRoutes.KEYSTORE_MANAGER)
                    },
                    onOpenAboutStates = {
                        navController.navigate(BuildBoxRoutes.EMPTY_ERROR_STATES)
                    },
                    onOpenGuide = {
                        tourStepIndex = 0
                        isTourActive = true
                    },
                    onDisconnect = {
                        viewModel.disconnectGitHub {
                            navController.navigate(BuildBoxRoutes.CONNECT_GITHUB) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(BuildBoxRoutes.EMPTY_ERROR_STATES) {
                EmptyErrorStatesScreen(
                    onCreateFirstProject = {
                        viewModel.startNewWizard()
                        navController.navigate(BuildBoxRoutes.CREATE_PROJECT)
                    },
                    onReconnectGitHub = {
                        navController.navigate(BuildBoxRoutes.CONNECT_GITHUB)
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
                if (isTourActive) {
                    val activeStep = buildBoxTourSteps.getOrElse(tourStepIndex) { buildBoxTourSteps.first() }
                    InAppTourOverlay(
                        stepIndex = tourStepIndex,
                        totalSteps = buildBoxTourSteps.size,
                        step = activeStep,
                        registry = tourRegistry,
                        onPrev = {
                            if (tourStepIndex > 0) tourStepIndex -= 1
                        },
                        onNext = {
                            if (tourStepIndex < buildBoxTourSteps.lastIndex) {
                                tourStepIndex += 1
                            } else {
                                isTourActive = false
                                viewModel.markAppGuideSeen()
                                navigateBottomTab(BottomTab.HOME)
                            }
                        },
                        onSkip = {
                            isTourActive = false
                            viewModel.markAppGuideSeen()
                            navigateBottomTab(BottomTab.HOME)
                        }
                    )
                }
            }
        }
        }

        if (whatsNewState.showModal) {
            WhatsNewAndroidDialog(
                state = whatsNewState,
                onDismiss = viewModel::dismissWhatsNew
            )
        }

        ApkInstallAndPermissionsSheet(
            state = apkInstallState,
            onDismiss = viewModel::closeApkInstallSheet,
            onRefreshPermissions = viewModel::refreshInstallPermissions,
            onOpenInstallSettings = { viewModel.openInstallUnknownSourcesSettings(markPendingAutoInstall = false) },
            onInstallClick = viewModel::launchInstallFromSheet,
            onShareClick = viewModel::shareDownloadedApkFromSheet,
            onSaveToUri = viewModel::saveDownloadedApkToUri,
            onRetryDownload = viewModel::retryApkDownload
        )
    }
}

@Composable
private fun WhatsNewAndroidDialog(
    state: com.example.ui.WhatsNewUiState,
    onDismiss: () -> Unit
) {
    val currentVer = com.example.BuildConfig.VERSION_NAME
    val remoteLines = remember(state.releaseNotes) {
        state.releaseNotes
            .lineSequence()
            .map { it.trim().trimStart('-', '*', '•', '#').trim() }
            .filter { it.isNotBlank() }
            .take(8)
            .toList()
    }
    val highlights = remember {
        listOf(
            "ما الجديد بعد التحديث" to "تظهر هذه النافذة تلقائياً بعد كل تحديث لعرض أهم التحسينات وملاحظات الإصدار.",
            "ملاحظات الإصدار مع رفع ZIP" to "يمكنك الآن كتابة ملاحظات الإصدار عند رفع ملف ZIP ونشرها مباشرة على GitHub Releases.",
            "تحسينات الرفع والبناء السحابي" to "تجربة أكثر استقراراً لرفع المشاريع الجديدة وتحديث المستودعات الحالية من الهاتف."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.previousVersion.isNotBlank()) "تم التحديث إلى v$currentVer" else "ما الجديد في v$currentVer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (state.previousVersion.isNotBlank()) {
                    Text(
                        text = "تمت الترقية من v${state.previousVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("جاري جلب ملاحظات الإصدار...", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (remoteLines.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ملاحظات الإصدار (${state.releaseTag.ifBlank { "v$currentVer" }})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            remoteLines.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                highlights.forEach { (title, desc) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("ابدأ الاستخدام")
            }
        }
    )
}


@Composable
private fun BuildBoxSidebarDrawer(
    currentRoute: String?,
    userLogin: String?,
    projects: List<com.example.data.local.ProjectEntity>,
    onNavigateRoute: (String) -> Unit,
    onOpenProject: (String) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BuildBox",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (!userLogin.isNullOrBlank()) "@$userLogin" else "متصل بـ GitHub",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val navItems = listOf(
                Triple(BuildBoxRoutes.EXPLORE_GITHUB, "استكشف GitHub", Icons.Rounded.Explore),
                Triple(BuildBoxRoutes.HOME, "الرئيسية", Icons.Rounded.Home),
                Triple(BuildBoxRoutes.PROJECTS, "المشاريع", Icons.Rounded.Folder),
                Triple(BuildBoxRoutes.BUILDS, "سجل البناء", Icons.Rounded.Build),
                Triple(BuildBoxRoutes.PAGES, "GitHub Pages", Icons.Rounded.Public),
                Triple(BuildBoxRoutes.SETTINGS, "الإعدادات", Icons.Rounded.Settings)
            )

            navItems.forEach { (route, label, icon) ->
                val selected = currentRoute == route
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = selected,
                    onClick = { onNavigateRoute(route) },
                    icon = { Icon(imageVector = icon, contentDescription = label) },
                    shape = RoundedCornerShape(14.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "المشاريع الأخيرة",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )

            if (projects.isEmpty()) {
                Text(
                    text = "لا توجد مشاريع محفوظة بعد",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(projects.take(15), key = { it.id }) { project ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenProject(project.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = project.repoFullName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
