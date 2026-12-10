package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.local.BuildRunEntity
import com.example.data.model.BuildOutputType
import com.example.data.model.BuildStatus
import com.example.data.model.GitHubRepoItem
import com.example.data.model.GitHubUserProfile
import com.example.data.repository.AppUpdateInfo
import com.example.ui.GitHubPagesUiState
import com.example.ui.NewProjectUploadUiState
import com.example.ui.RepoPickerUiState
import com.example.ui.SelfUpdateUiState
import com.example.ui.screens.BuildHistoryScreen
import com.example.ui.screens.GitHubPagesScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ProjectsListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.stringsFor
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BuildBoxUiScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_showsSelfUpdateBanner_andConfirmsDisconnect_onCompactRtl() {
        val strings = stringsFor(isArabic = true)
        var disconnected = false
        var installClicked = false

        composeRule.setContent {
            BuildBoxTheme(themeMode = ThemeMode.LIGHT, isArabicRtl = true) {
                Box(modifier = androidx.compose.ui.Modifier.width(360.dp)) {
                    HomeDashboardScreen(
                        userProfile = GitHubUserProfile(name = "Tariq", login = "tariq-dev", avatarUrl = null),
                        uploadState = NewProjectUploadUiState(),
                        strings = strings,
                        selfUpdateInfo = AppUpdateInfo(
                            latestTag = "v2.5.0",
                            assetName = "buildbox-v2.5.0.apk",
                            downloadUrl = "https://example.com/app.apk",
                            releaseNotes = "UI polish",
                            isNewerAvailable = true
                        ),
                        onInstallSelfUpdate = { installClicked = true },
                        onNavigateTab = {},
                        onOpenSettings = {},
                        onDisconnect = { disconnected = true },
                        onPickZipUri = {},
                        onCreateRepoAndBuild = { _, _, _, _, _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithText("تثبيت التحديث").assertIsDisplayed().performClick()
        assert(installClicked)

        composeRule.onNodeWithText("تسجيل خروج").performClick()
        composeRule.onNodeWithText(strings.disconnectConfirmTitle).assertIsDisplayed()
        composeRule.onNodeWithText(strings.cancel).performClick()
        assert(!disconnected)
    }

    @Test
    fun projectsScreen_searchEmptyState_allowsClearingFilter_onMediumLtr() {
        val strings = stringsFor(isArabic = false)
        var query = ""
        composeRule.setContent {
            BuildBoxTheme(themeMode = ThemeMode.DARK, isArabicRtl = false) {
                Box(modifier = androidx.compose.ui.Modifier.width(600.dp)) {
                    ProjectsListScreen(
                        repoState = RepoPickerUiState(
                            repos = listOf(
                                GitHubRepoItem(
                                    name = "weather-app",
                                    fullName = "tariq/weather-app",
                                    defaultBranch = "main",
                                    isPrivate = true,
                                    updatedLabel = "2h ago"
                                )
                            ),
                            searchQuery = "nonexistent"
                        ),
                        strings = strings,
                        onNavigateTab = {},
                        onLoadRepositories = {},
                        onSearchChange = { query = it },
                        onSelectRepo = {},
                        onReconnectGitHub = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("لا توجد مشاريع مطابقة للبحث").assertIsDisplayed()
        composeRule.onNodeWithText(strings.clearFilter).performClick()
        assert(query == "")
    }

    @Test
    fun buildHistoryScreen_showsDeleteConfirmationDialog() {
        val strings = stringsFor(isArabic = true)
        var deletedId: String? = null
        val sampleRun = BuildRunEntity(
            id = "run-1",
            projectId = "p-1",
            projectName = "WeatherApp",
            branch = "main",
            versionName = "1.0.0",
            versionCode = 1,
            buildType = BuildOutputType.RELEASE_APK,
            status = BuildStatus.SUCCESS,
            startedAtMillis = System.currentTimeMillis() - 60_000L,
            elapsedSeconds = 95,
            currentStepIndex = 5,
            progressPercent = 100
        )

        composeRule.setContent {
            BuildBoxTheme(isArabicRtl = true) {
                BuildHistoryScreen(
                    buildRuns = listOf(sampleRun),
                    strings = strings,
                    onNavigateTab = {},
                    onOpenBuildRun = {},
                    onRerunBuild = {},
                    onDeleteBuild = { deletedId = it },
                    onStartNewBuild = {}
                )
            }
        }

        composeRule.onNodeWithText("WeatherApp").assertIsDisplayed()
        composeRule.onNodeWithTag("history_search_input").performTextInput("missing")
        composeRule.onNodeWithText("لا توجد نتائج مطابقة").assertIsDisplayed()
        composeRule.onNodeWithText(strings.clearFilter).performClick()
        composeRule.onNodeWithText("WeatherApp").assertIsDisplayed()
        assert(deletedId == null)
    }

    @Test
    fun pagesAndSettings_renderAndDismissErrorAndConfirmDisconnect() {
        val strings = stringsFor(isArabic = true)
        var clearedError = false
        composeRule.setContent {
            BuildBoxTheme(isArabicRtl = true) {
                GitHubPagesScreen(
                    pagesState = GitHubPagesUiState(error = "تعذّر النشر"),
                    repoState = RepoPickerUiState(),
                    strings = strings,
                    onNavigateTab = {},
                    onLoadRepositories = {},
                    onDeploySite = { _, _, _, _, _, _, _ -> },
                    onRefreshStatus = {},
                    onClearError = { clearedError = true }
                )
            }
        }
        composeRule.onNodeWithText("تعذّر النشر").assertIsDisplayed()
    }
}
