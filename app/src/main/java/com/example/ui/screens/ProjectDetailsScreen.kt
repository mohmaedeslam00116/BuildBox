package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BuildRunEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.BuildOutputType
import com.example.data.model.BuildStatus
import androidx.compose.material3.Switch
import com.example.data.remote.GitTreeItemDto
import com.example.ui.RepoFilesUiState
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxOrbitalLoader
import com.example.ui.components.CodeEditorSkeletonLoader
import com.example.ui.components.FileTreeSkeletonLoader
import com.example.ui.components.BuildBoxTonalIcon
import com.example.ui.components.BuildStatusBadge
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticWarning
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.SemanticSuccess

private enum class ProjectDetailTab(val label: String) {
    BUILD("البناء"),
    FILES("الملفات")
}

private data class ParsedStep(
    val statusTag: String,
    val name: String
)

private sealed interface BrowserEntry {
    data class Folder(val name: String, val fullPath: String, val childCount: Int) : BrowserEntry
    data class FileItem(val name: String, val dto: GitTreeItemDto) : BrowserEntry
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
    selectedProject: ProjectEntity?,
    projectBuilds: List<BuildRunEntity>,
    activeBuildRun: BuildRunEntity?,
    repoFilesState: RepoFilesUiState,
    onBack: () -> Unit,
    onSelectRun: (BuildRunEntity) -> Unit,
    onTriggerBuild: (ProjectEntity) -> Unit,
    onRerunBuild: (BuildRunEntity) -> Unit,
    onCancelBuild: (String) -> Unit,
    onDeleteBuild: (String) -> Unit,
    onDownloadArtifact: (BuildRunEntity) -> Unit,
    onInstallArtifact: (BuildRunEntity) -> Unit,
    onShareArtifact: (BuildRunEntity) -> Unit,
    onSyncRuns: (ProjectEntity) -> Unit,
    onLoadFiles: (ProjectEntity) -> Unit,
    onSearchFiles: (String) -> Unit,
    onOpenFile: (ProjectEntity, String) -> Unit,
    onCloseFile: () -> Unit,
    onSaveFile: (ProjectEntity, String, String, String, String?) -> Unit,
    onDeleteFile: (ProjectEntity, String, String) -> Unit,

    onDeleteMultipleFiles: (ProjectEntity, Set<String>) -> Unit = { _, _ -> },
    onDeleteAllFiles: (ProjectEntity) -> Unit = {},
    onToggleRepoVisibility: (ProjectEntity, Boolean) -> Unit = { _, _ -> },
    onClearInfoMessage: () -> Unit = {},
    onUploadZipUpdate: (ProjectEntity, Uri, BuildOutputType, Boolean, Boolean, Boolean, String) -> Unit
) {
    val extended = BuildBoxTheme.extended
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var activeTab by remember { mutableStateOf(ProjectDetailTab.BUILD) }
    var currentFolder by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFilePath by remember { mutableStateOf("") }
    var newFileContent by remember { mutableStateOf("") }
    var confirmDeleteFile by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf(setOf<String>()) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var confirmToggleVisibility by remember { mutableStateOf(false) }
    var pendingDeleteBatch by remember { mutableStateOf<Set<String>?>(null) }
    var pendingDeleteLabel by remember { mutableStateOf("") }

    val sortedProjectBuilds = remember(projectBuilds) {
        projectBuilds
            .filterNot { it.branch == "gh-pages" || it.branch == "gh-pages-site" }
            .sortedWith(
                compareByDescending<BuildRunEntity> { it.githubRunId ?: 0L }
                    .thenByDescending { it.startedAtMillis }
            )
    }

    val displayedRun = remember(sortedProjectBuilds, activeBuildRun) {
        if (activeBuildRun != null && sortedProjectBuilds.any { it.id == activeBuildRun.id }) {
            activeBuildRun
        } else {
            sortedProjectBuilds.firstOrNull()
        }
    }

    LaunchedEffect(selectedProject?.id) {
        currentFolder = ""
        selectionMode = false
        selectedPaths = emptySet()
        if (selectedProject != null) {
            onSyncRuns(selectedProject)
            onLoadFiles(selectedProject)
        }
    }

    var pendingZipUri by remember { mutableStateOf<Uri?>(null) }
    var zipBuildType by remember(selectedProject?.id) {
        mutableStateOf(selectedProject?.buildType ?: BuildOutputType.DEBUG_APK)
    }
    var zipAutoBumpVersion by remember { mutableStateOf(false) }
    var zipEnableReleases by remember { mutableStateOf(false) }
            var zipReleaseNotes by remember { mutableStateOf("") }

    val zipUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && selectedProject != null) {
            pendingZipUri = uri
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (selectedProject == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لم يتم تحديد مشروع")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Bar (like reference 1507.jpg & 1511.jpg)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = CircleShape, color = extended.surfaceLow) {
                                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                                    }
                                }
                                Text(
                                    text = selectedProject.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val isCurrentlyPrivate = selectedProject.iconKey == "lock"
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCurrentlyPrivate) extended.surfaceLow else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { confirmToggleVisibility = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrentlyPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isCurrentlyPrivate) "خاص" else "عام",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                Surface(shape = CircleShape, color = extended.surfaceLow) {
                                    IconButton(
                                        onClick = {
                                            onSyncRuns(selectedProject)
                                            onLoadFiles(selectedProject)
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "تحديث")
                                    }
                                }
                            }
                        }
                    }

                    // Two clean segmented tabs: البناء | الملفات (like reference 1507.jpg & 1511.jpg)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extended.surfaceLow,
                            border = BorderStroke(1.dp, extended.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ProjectDetailTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { activeTab = tab },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) extended.surfaceLowest else Color.Transparent,
                                        shadowElevation = if (selected && !extended.isDark) 1.dp else 0.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (repoFilesState.infoMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SemanticSuccess.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SemanticSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = repoFilesState.infoMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticSuccess,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = onClearInfoMessage, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = SemanticSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
        if (repoFilesState.isUpdatingZip && repoFilesState.zipProgress != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = repoFilesState.zipProgress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (repoFilesState.error != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = repoFilesState.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                    }

                    if (activeTab == ProjectDetailTab.BUILD) {
                        // Status Banner
                        if (displayedRun != null) {
                            item {
                                BuildBoxCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            when (displayedRun.status) {
                                                BuildStatus.RUNNING -> CircularProgressIndicator(
                                                    modifier = Modifier.size(24.dp),
                                                    strokeWidth = 2.5.dp
                                                )
                                                BuildStatus.SUCCESS -> BuildBoxTonalIcon(
                                                    icon = Icons.Rounded.CheckCircle,
                                                    containerColor = extended.successBg,
                                                    iconColor = extended.onSuccessBg,
                                                    size = 40.dp,
                                                    iconSize = 20.dp
                                                )
                                                BuildStatus.FAILED -> BuildBoxTonalIcon(
                                                    icon = Icons.Rounded.Error,
                                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                                    iconColor = MaterialTheme.colorScheme.onErrorContainer,
                                                    size = 40.dp,
                                                    iconSize = 20.dp
                                                )
                                                BuildStatus.CANCELLED -> BuildBoxTonalIcon(
                                                    icon = Icons.Rounded.StopCircle,
                                                    containerColor = extended.surfaceLow,
                                                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    size = 40.dp,
                                                    iconSize = 20.dp
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = when (displayedRun.status) {
                                                        BuildStatus.RUNNING -> "قيد التشغيل"
                                                        BuildStatus.SUCCESS -> "نجح البناء"
                                                        BuildStatus.FAILED -> "فشل البناء"
                                                        BuildStatus.CANCELLED -> "تم الإيقاف"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "#${displayedRun.runNumber} · ${displayedRun.commitSha} · ${displayedRun.branch}",
                                                    style = CodeTypography.CodeSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        val mins = displayedRun.elapsedSeconds / 60
                                        val secs = displayedRun.elapsedSeconds % 60
                                        Surface(
                                            shape = CircleShape,
                                            color = extended.surfaceLow
                                        ) {
                                            Text(
                                                text = String.format(java.util.Locale.US, "%02d:%02d", mins, secs),
                                                style = CodeTypography.CodeSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Download / Install / Share APK when Success
                            if (displayedRun.status == BuildStatus.SUCCESS) {
                                item {
                                    BuildBoxCard {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "${displayedRun.artifactName} (${displayedRun.artifactSizeMb})",
                                                style = CodeTypography.CodeSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onInstallArtifact(displayedRun) },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("تثبيت APK")
                                                }
                                                OutlinedButton(
                                                    onClick = { onDownloadArtifact(displayedRun) },
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Download, contentDescription = "تنزيل", modifier = Modifier.size(18.dp))
                                                }
                                                OutlinedButton(
                                                    onClick = { onShareArtifact(displayedRun) },
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Real GitHub Actions Steps Card (like reference 1507.jpg)
                            val stepsSection = displayedRun.logsText.substringBefore("\n--- سجل البناء الكامل ---")
                            val parsedSteps = stepsSection.lines().mapNotNull { line ->
                                val match = Regex("""^(?:\[\d+:\d+\]\s*)?\[(تم|خطأ|جاري|انتظار|تخطي|OK|ERROR|RUN|WAIT)\]\s+(.+)$""").find(line.trim())
                                if (match != null) ParsedStep(match.groupValues[1], match.groupValues[2]) else null
                            }
                            if (parsedSteps.isNotEmpty()) {
                                item {
                                    BuildBoxCard {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "خطوات البناء",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            parsedSteps.forEach { step ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = step.name,
                                                        style = CodeTypography.CodeSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    when (step.statusTag) {
                                                        "تم", "OK" -> Icon(
                                                            Icons.Rounded.CheckCircle,
                                                            contentDescription = "تم",
                                                            tint = SemanticSuccess,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        "خطأ", "ERROR" -> Icon(
                                                            Icons.Rounded.Error,
                                                            contentDescription = "خطأ",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        "جاري", "RUN" -> CircularProgressIndicator(
                                                            modifier = Modifier.size(16.dp),
                                                            strokeWidth = 2.dp
                                                        )
                                                        else -> Icon(
                                                            Icons.Rounded.RadioButtonUnchecked,
                                                            contentDescription = "انتظار",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Full Failure Logs Card (shown automatically on failure!)
                            val fullLogBody = if (displayedRun.logsText.contains("--- سجل البناء الكامل ---")) {
                                displayedRun.logsText.substringAfter("--- سجل البناء الكامل ---\n")
                            } else if (displayedRun.status == BuildStatus.FAILED) {
                                displayedRun.logsText
                            } else {
                                ""
                            }
                            if (fullLogBody.isNotBlank()) {
                                item {
                                    BuildBoxCard {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "سجل البناء الكامل",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                                TextButton(onClick = {
                                                    clipboard.setText(AnnotatedString(fullLogBody))
                                                    Toast.makeText(context, "تم نسخ السجل الكامل", Toast.LENGTH_SHORT).show()
                                                }) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("نسخ السجل")
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = extended.codeBg
                                            ) {
                                                Text(
                                                    text = fullLogBody,
                                                    style = CodeTypography.CodeSmall,
                                                    color = extended.codeText,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(max = 360.dp)
                                                        .padding(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Actions Card (like reference 1507.jpg)
                        item {
                            BuildBoxCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "الإجراءات",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onTriggerBuild(selectedProject) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ابدأ بناء")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (displayedRun != null) onRerunBuild(displayedRun) else onTriggerBuild(selectedProject)
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("إعادة التشغيل")
                                        }
                                    }
                                    if (displayedRun != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (displayedRun.status == BuildStatus.RUNNING) {
                                                OutlinedButton(
                                                    onClick = { onCancelBuild(displayedRun.id) },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                ) {
                                                    Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("إيقاف")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onDeleteBuild(displayedRun.id) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("حذف التشغيلة")
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${selectedProject.repoFullName}/actions"))
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("فتح في GitHub")
                                    }
                                }
                            }
                        }

                        // Run History Card (like reference 1507.jpg)
                        item {
                            BuildBoxCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "سجل التشغيلات",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (sortedProjectBuilds.isEmpty()) {
                                        Text(
                                            text = "لا توجد تشغيلات سابقة لهذا المستودع.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        sortedProjectBuilds.forEach { run ->
                                            val isSelected = run.id == displayedRun?.id
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else extended.surfaceLow,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onSelectRun(run) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "#${run.runNumber} · ${run.commitSha}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = run.branch,
                                                            style = CodeTypography.CodeSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    BuildStatusBadge(status = run.status)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // FILES TAB (Enhanced: Multi-select, Delete Folder/All, Full-Screen LTR Editor)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        newFilePath = if (currentFolder.isBlank()) "" else "$currentFolder/"
                                        newFileContent = ""
                                        showNewFileDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إضافة", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        zipUpdateLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("رفع ZIP", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        selectionMode = !selectionMode
                                        if (!selectionMode) selectedPaths = emptySet()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    colors = if (selectionMode) ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    ) else ButtonDefaults.outlinedButtonColors()
                                ) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (selectionMode) "إنهاء" else "تحديد", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { confirmDeleteAll = true },
                                    enabled = repoFilesState.files.isNotEmpty() && !repoFilesState.isSavingFile,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "حذف الكل", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (selectionMode) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "المحدد: ${selectedPaths.size} ملف",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val allBlobPaths = repoFilesState.files.filter { it.type == "blob" }.map { it.path }.toSet()
                                            val allSelected = allBlobPaths.isNotEmpty() && selectedPaths.containsAll(allBlobPaths)
                                            TextButton(
                                                onClick = {
                                                    selectedPaths = if (allSelected) emptySet() else allBlobPaths
                                                }
                                            ) {
                                                Text(if (allSelected) "إلغاء الكل" else "تحديد الكل")
                                            }
                                            Button(
                                                onClick = {
                                                    pendingDeleteBatch = selectedPaths
                                                    pendingDeleteLabel = "${selectedPaths.size} ملف محدد"
                                                },
                                                enabled = selectedPaths.isNotEmpty() && !repoFilesState.isSavingFile,
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("حذف (${selectedPaths.size})")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = repoFilesState.searchQuery,
                                onValueChange = onSearchFiles,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("ابحث عن ملف أو مجلد...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp)
                            )
                        }

                        // Breadcrumb Navigation
                        if (repoFilesState.searchQuery.isBlank()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (currentFolder.isBlank()) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLow,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { currentFolder = "" }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Home, contentDescription = "الجذر", modifier = Modifier.size(16.dp))
                                            Text("/", style = CodeTypography.CodeSmall)
                                        }
                                    }
                                    if (currentFolder.isNotBlank()) {
                                        val segments = currentFolder.split("/")
                                        segments.forEachIndexed { idx, seg ->
                                            val targetPath = segments.take(idx + 1).joinToString("/")
                                            Text("/", style = CodeTypography.CodeSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Surface(
                                                shape = CircleShape,
                                                color = if (idx == segments.lastIndex) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLow,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { currentFolder = targetPath }
                                            ) {
                                                Text(
                                                    text = seg,
                                                    style = CodeTypography.CodeSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (repoFilesState.isSavingFile) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BuildBoxOrbitalLoader(label = "جاري حفظ التغييرات على GitHub...")
                                }
                            }
                        } else if (repoFilesState.isLoadingFiles) {
                            item {
                                FileTreeSkeletonLoader(count = 6)
                            }
                        } else if (repoFilesState.files.isEmpty()) {
                            item {
                                BuildBoxCard {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "المستودع فارغ حالياً",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "اضغط على «إضافة» لإنشاء ملف أو «رفع ZIP» لرفع مشروع كامل.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else if (repoFilesState.searchQuery.isNotBlank()) {
                            val matched = repoFilesState.files.filter {
                                it.path.contains(repoFilesState.searchQuery, ignoreCase = true)
                            }
                            items(matched, key = { it.path }) { item ->
                                FileRowCard(
                                    name = item.path,
                                    sizeBytes = item.size,
                                    selectionMode = selectionMode,
                                    isSelected = item.path in selectedPaths,
                                    onToggleSelect = {
                                        selectedPaths = if (item.path in selectedPaths) {
                                            selectedPaths - item.path
                                        } else {
                                            selectedPaths + item.path
                                        }
                                    },
                                    onEdit = { onOpenFile(selectedProject, item.path) },
                                    onDelete = {
                                        pendingDeleteBatch = setOf(item.path)
                                        pendingDeleteLabel = item.path
                                    }
                                )
                            }
                        } else {
                            val prefix = if (currentFolder.isBlank()) "" else "$currentFolder/"
                            val underPrefix = repoFilesState.files.filter { it.path.startsWith(prefix) }
                            val folderCounts = linkedMapOf<String, Int>()
                            val directFiles = mutableListOf<BrowserEntry.FileItem>()

                            for (item in underPrefix) {
                                val rel = item.path.removePrefix(prefix)
                                if (rel.contains("/")) {
                                    val folderName = rel.substringBefore("/")
                                    folderCounts[folderName] = (folderCounts[folderName] ?: 0) + 1
                                } else if (rel.isNotBlank()) {
                                    directFiles.add(BrowserEntry.FileItem(rel, item))
                                }
                            }

                            val folders = folderCounts.entries.map { (name, count) ->
                                BrowserEntry.Folder(name, prefix + name, count)
                            }.sortedBy { it.name.lowercase() }

                            val sortedFiles = directFiles.sortedBy { it.name.lowercase() }

                            items(folders, key = { "folder_${it.fullPath}" }) { folder ->
                                val folderPrefix = "${folder.fullPath}/"
                                val folderFilePaths = remember(repoFilesState.files, folderPrefix) {
                                    repoFilesState.files.filter { it.path.startsWith(folderPrefix) }.map { it.path }.toSet()
                                }
                                val isFolderSelected = folderFilePaths.isNotEmpty() && selectedPaths.containsAll(folderFilePaths)
                                var showFolderMenu by remember { mutableStateOf(false) }

                                BuildBoxCard(
                                    selected = selectionMode && isFolderSelected,
                                    onClick = {
                                        if (selectionMode) {
                                            selectedPaths = if (isFolderSelected) {
                                                selectedPaths - folderFilePaths
                                            } else {
                                                selectedPaths + folderFilePaths
                                            }
                                        } else {
                                            currentFolder = folder.fullPath
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (selectionMode) {
                                                Checkbox(
                                                    checked = isFolderSelected,
                                                    onCheckedChange = { checked ->
                                                        selectedPaths = if (checked) {
                                                            selectedPaths + folderFilePaths
                                                        } else {
                                                            selectedPaths - folderFilePaths
                                                        }
                                                    }
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Folder,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFB300),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = folder.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${folder.childCount} ملف",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (!selectionMode) {
                                            Box {
                                                IconButton(onClick = { showFolderMenu = true }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "خيارات المجلد",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = showFolderMenu,
                                                    onDismissRequest = { showFolderMenu = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("فتح المجلد") },
                                                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                                                        onClick = {
                                                            showFolderMenu = false
                                                            currentFolder = folder.fullPath
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("حذف المجلد (${folder.childCount} ملف)", color = MaterialTheme.colorScheme.error) },
                                                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                        onClick = {
                                                            showFolderMenu = false
                                                            pendingDeleteBatch = folderFilePaths
                                                            pendingDeleteLabel = "مجلد ${folder.name} (${folder.childCount} ملف)"
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            items(sortedFiles, key = { "file_${it.dto.path}" }) { fileEntry ->
                                FileRowCard(
                                    name = fileEntry.name,
                                    sizeBytes = fileEntry.dto.size,
                                    selectionMode = selectionMode,
                                    isSelected = fileEntry.dto.path in selectedPaths,
                                    onToggleSelect = {
                                        selectedPaths = if (fileEntry.dto.path in selectedPaths) {
                                            selectedPaths - fileEntry.dto.path
                                        } else {
                                            selectedPaths + fileEntry.dto.path
                                        }
                                    },
                                    onEdit = { onOpenFile(selectedProject, fileEntry.dto.path) },
                                    onDelete = {
                                        pendingDeleteBatch = setOf(fileEntry.dto.path)
                                        pendingDeleteLabel = fileEntry.dto.path
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Create New File Dialog
    if (showNewFileDialog && selectedProject != null) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("إنشاء ملف جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newFilePath,
                        onValueChange = { newFilePath = it },
                        label = { Text("مسار الملف (مثال: lib/main.dart)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = newFileContent,
                            onValueChange = { newFileContent = it },
                            label = { Text("محتوى الملف") },
                            textStyle = CodeTypography.CodeSmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 280.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewFileDialog = false
                        onSaveFile(selectedProject, newFilePath, newFileContent, "feat: add $newFilePath", null)
                    },
                    enabled = newFilePath.isNotBlank() && !repoFilesState.isSavingFile
                ) {
                    Text("حفظ ورفع")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Full-Screen Spacious Code Editor Dialog
    val openedPath = repoFilesState.openedFilePath
    if (openedPath != null && selectedProject != null) {
        var editedText by remember(openedPath, repoFilesState.openedFileContent) {
            mutableStateOf(repoFilesState.openedFileContent)
        }
        var commitMsg by remember(openedPath) { mutableStateOf("update: $openedPath") }
        val isModified = editedText != repoFilesState.openedFileContent
        val lineCount = remember(editedText) { if (editedText.isEmpty()) 0 else editedText.count { it == '\n' } + 1 }

        Dialog(
            onDismissRequest = onCloseFile,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Editor Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onCloseFile) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = openedPath,
                                    style = CodeTypography.CodeMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isModified) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "معدّل",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$lineCount سطر · ${editedText.length} حرف",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (repoFilesState.openedFileSha != null) {
                            IconButton(onClick = { confirmDeleteFile = true }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف الملف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    // Quick Editor Tools Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(editedText))
                                Toast.makeText(context, "تم نسخ محتوى الملف", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نسخ الكل")
                        }
                        OutlinedButton(
                            onClick = {
                                val clip = clipboard.getText()?.text
                                if (!clip.isNullOrEmpty()) {
                                    editedText = clip
                                    Toast.makeText(context, "تم لصق واستبدال المحتوى", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "الحافظة فارغة", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("لصق واستبدال")
                        }
                        if (isModified) {
                            OutlinedButton(
                                onClick = { editedText = repoFilesState.openedFileContent },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تراجع")
                            }
                        }
                    }

                    if (repoFilesState.isLoadingFileContent) {
                        CodeEditorSkeletonLoader(modifier = Modifier.weight(1f))
                    } else {
                        // LTR Code Editor filling available height
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = editedText,
                                onValueChange = { editedText = it },
                                textStyle = CodeTypography.CodeSmall,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }

                        OutlinedTextField(
                            value = commitMsg,
                            onValueChange = { commitMsg = it },
                            label = { Text("رسالة التعديل") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Button(
                            onClick = {
                                onSaveFile(selectedProject, openedPath, editedText, commitMsg, repoFilesState.openedFileSha)
                            },
                            enabled = !repoFilesState.isSavingFile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (repoFilesState.isSavingFile) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("حفظ ورفع التعديل")
                        }
                    }
                }
            }
        }
    }

    // Confirm Single File Delete (from Editor)
    if (confirmDeleteFile && openedPath != null && selectedProject != null && repoFilesState.openedFileSha != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteFile = false },
            title = { Text("تأكيد حذف الملف") },
            text = { Text("هل أنت متأكد من حذف $openedPath من المستودع؟") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteFile = false
                        onDeleteFile(selectedProject, openedPath, repoFilesState.openedFileSha)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFile = false }) { Text("إلغاء") }
            }
        )
    }

    // Confirm Batch / Folder Delete
    val batchToDelete = pendingDeleteBatch
    if (batchToDelete != null && selectedProject != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteBatch = null },
            title = { Text("تأكيد الحذف") },
            text = { Text("هل أنت متأكد من حذف $pendingDeleteLabel؟ سيتم الحذف من الفرع ${selectedProject.branch} في التزام واحد.") },
            confirmButton = {
                Button(
                    onClick = {
                        val targets = batchToDelete
                        pendingDeleteBatch = null
                        selectionMode = false
                        selectedPaths = emptySet()
                        onDeleteMultipleFiles(selectedProject, targets)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("حذف نهائياً") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBatch = null }) { Text("إلغاء") }
            }
        )
    }

    // Confirm Toggle Repo Visibility
    if (confirmToggleVisibility && selectedProject != null) {
        val isCurrentlyPrivate = selectedProject.iconKey == "lock"
        val makePrivate = !isCurrentlyPrivate
        AlertDialog(
            onDismissRequest = { confirmToggleVisibility = false },
            title = { Text(if (makePrivate) "تحويل المستودع إلى خاص" else "تحويل المستودع إلى عام") },
            text = {
                Text(
                    if (makePrivate) {
                        "سيصبح المستودع ${selectedProject.name} خاصاً ومقتصراً على حسابك."
                    } else {
                        "سيصبح المستودع ${selectedProject.name} عاماً ومرئياً للجميع على GitHub."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmToggleVisibility = false
                        onToggleRepoVisibility(selectedProject, makePrivate)
                    }
                ) { Text(if (makePrivate) "تحويل إلى خاص" else "تحويل إلى عام") }
            },
            dismissButton = {
                TextButton(onClick = { confirmToggleVisibility = false }) { Text("إلغاء") }
            }
        )
    }

    // Confirm Delete All Files (Clear Repo)
    if (confirmDeleteAll && selectedProject != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("تفريغ المستودع بالكامل") },
            text = {
                Text("سيتم حذف جميع الملفات (${repoFilesState.files.size} ملف) من الفرع ${selectedProject.branch} في التزام واحد مع إبقاء المستودع جاهزاً لرفع ملف ZIP جديد. هل تريد المتابعة؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAll = false
                        selectionMode = false
                        selectedPaths = emptySet()
                        currentFolder = ""
                        onDeleteAllFiles(selectedProject)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("حذف الكل") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) { Text("إلغاء") }
            }
        )
    }

    val activeZipUri = pendingZipUri
    if (activeZipUri != null && selectedProject != null) {
        ModalBottomSheet(
            onDismissRequest = { pendingZipUri = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "خيارات رفع التحديث والبناء",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "اختر إعدادات البناء لهذا التحديث قبل رفعه إلى ${selectedProject.repoFullName}:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isDebug = zipBuildType == BuildOutputType.DEBUG_APK
                    Surface(
                        onClick = { zipBuildType = BuildOutputType.DEBUG_APK },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDebug) MaterialTheme.colorScheme.primaryContainer else BuildBoxTheme.extended.surfaceLow
                    ) {
                        Text(
                            text = "Debug",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDebug) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
                        )
                    }
                    val isRelease = zipBuildType == BuildOutputType.RELEASE_APK
                    val isWindows = zipBuildType == BuildOutputType.WINDOWS_APP
                    Surface(
                        onClick = { zipBuildType = BuildOutputType.RELEASE_APK },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isRelease) MaterialTheme.colorScheme.primaryContainer else BuildBoxTheme.extended.surfaceLow
                    ) {
                        Text(
                            text = "Release",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isRelease) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
                        )
                    }
                    Surface(
                        onClick = { zipBuildType = BuildOutputType.WINDOWS_APP },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isWindows) MaterialTheme.colorScheme.primaryContainer else BuildBoxTheme.extended.surfaceLow
                    ) {
                        Text(
                            text = "Windows",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isWindows) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BuildBoxTheme.extended.surfaceLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "رفع الإصدار تلقائياً (+0.0.1)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "يزيد versionCode وversionName قبل البناء",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = zipAutoBumpVersion,
                            onCheckedChange = { zipAutoBumpVersion = it }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BuildBoxTheme.extended.surfaceLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نشر على GitHub Releases",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ينشر الـ APK في Releases لدعم التحديث المباشر",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = zipEnableReleases,
                            onCheckedChange = { zipEnableReleases = it }
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(visible = zipEnableReleases) {
                    OutlinedTextField(
                        value = zipReleaseNotes,
                        onValueChange = { zipReleaseNotes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ملاحظات الإصدار (تُنشر على GitHub Releases)") },
                        placeholder = { Text("اكتب ما الجديد في هذا التحديث...") },
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Button(
                    onClick = {
                        val uriToUpload = activeZipUri
                        pendingZipUri = null
                        onUploadZipUpdate(
                            selectedProject,
                            uriToUpload,
                            zipBuildType,
                            zipEnableReleases,
                            zipAutoBumpVersion,
                            false,
                            zipReleaseNotes
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("رفع التحديث وتشغيل البناء", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val uriToUpload = activeZipUri
                        pendingZipUri = null
                        onUploadZipUpdate(
                            selectedProject,
                            uriToUpload,
                            zipBuildType,
                            false,
                            false,
                            true,
                            ""
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("رفع الكود فقط (بدون بناء أو Release)", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun FileRowCard(
    name: String,
    sizeBytes: Long?,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    BuildBoxCard(
        selected = selectionMode && isSelected,
        onClick = { if (selectionMode) onToggleSelect() else onEdit() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() }
                )
            } else {
                val isCode = name.endsWith(".kt") || name.endsWith(".dart") || name.endsWith(".yml") ||
                    name.endsWith(".yaml") || name.endsWith(".kts") || name.endsWith(".xml")
                Icon(
                    imageVector = if (isCode) Icons.Rounded.Code else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = CodeTypography.CodeSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sizeBytes != null && sizeBytes > 0) {
                    val sizeText = if (sizeBytes >= 1024) "${sizeBytes / 1024} كيلوبايت" else "$sizeBytes بايت"
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!selectionMode) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "خيارات الملف",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("تعديل الملف") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("حذف الملف", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }

}
