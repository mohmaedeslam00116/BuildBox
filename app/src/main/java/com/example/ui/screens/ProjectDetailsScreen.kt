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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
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
import com.example.data.model.BuildStatus
import com.example.data.remote.GitTreeItemDto
import com.example.ui.RepoFilesUiState
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildStatusBadge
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
    onUploadZipUpdate: (ProjectEntity, Uri) -> Unit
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

    val displayedRun = remember(projectBuilds, activeBuildRun) {
        if (activeBuildRun != null && projectBuilds.any { it.id == activeBuildRun.id }) {
            activeBuildRun
        } else {
            projectBuilds.firstOrNull()
        }
    }

    LaunchedEffect(selectedProject?.id) {
        currentFolder = ""
        if (selectedProject != null) {
            onSyncRuns(selectedProject)
            onLoadFiles(selectedProject)
        }
    }

    val zipUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && selectedProject != null) {
            onUploadZipUpdate(selectedProject, uri)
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
                                IconButton(onClick = onBack) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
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
                            IconButton(onClick = {
                                onSyncRuns(selectedProject)
                                onLoadFiles(selectedProject)
                            }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث")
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
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (displayedRun.status == BuildStatus.RUNNING) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                            }
                                            Column {
                                                Text(
                                                    text = when (displayedRun.status) {
                                                        BuildStatus.RUNNING -> "قيد التشغيل"
                                                        BuildStatus.SUCCESS -> "نجح البناء ✅"
                                                        BuildStatus.FAILED -> "فشل البناء ❌"
                                                        BuildStatus.CANCELLED -> "تم الإيقاف"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "المحاولة #${displayedRun.runNumber} · ${displayedRun.commitSha} · ${displayedRun.branch}",
                                                    style = CodeTypography.CodeSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        val mins = displayedRun.elapsedSeconds / 60
                                        val secs = displayedRun.elapsedSeconds % 60
                                        Text(
                                            text = String.format(java.util.Locale.US, "%02d:%02d", mins, secs),
                                            style = CodeTypography.CodeSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
                                    if (projectBuilds.isEmpty()) {
                                        Text(
                                            text = "لا توجد تشغيلات سابقة لهذا المستودع.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        projectBuilds.forEach { run ->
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
                        // FILES TAB (like reference 1511.jpg)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        newFilePath = if (currentFolder.isBlank()) "" else "$currentFolder/"
                                        newFileContent = ""
                                        showNewFileDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إضافة")
                                }
                                OutlinedButton(
                                    onClick = {
                                        zipUpdateLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("رفع ZIP")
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

                        // Breadcrumb Navigation (like reference 1511.jpg)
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

                        if (repoFilesState.isLoadingFiles) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else if (repoFilesState.searchQuery.isNotBlank()) {
                            // Flat search results
                            val matched = repoFilesState.files.filter {
                                it.path.contains(repoFilesState.searchQuery, ignoreCase = true)
                            }
                            items(matched, key = { it.path }) { item ->
                                FileRowCard(
                                    name = item.path,
                                    sizeBytes = item.size,
                                    onClick = { onOpenFile(selectedProject, item.path) }
                                )
                            }
                        } else {
                            // Folder Browser at currentFolder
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
                                BuildBoxCard(onClick = { currentFolder = folder.fullPath }) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = Color(0xFFFFB300),
                                                modifier = Modifier.size(24.dp)
                                            )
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
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            items(sortedFiles, key = { "file_${it.dto.path}" }) { fileEntry ->
                                FileRowCard(
                                    name = fileEntry.name,
                                    sizeBytes = fileEntry.dto.size,
                                    onClick = { onOpenFile(selectedProject, fileEntry.dto.path) }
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

    // File Viewer & Editor Sheet
    val openedPath = repoFilesState.openedFilePath
    if (openedPath != null && selectedProject != null) {
        var editedText by remember(openedPath, repoFilesState.openedFileContent) {
            mutableStateOf(repoFilesState.openedFileContent)
        }
        var commitMsg by remember(openedPath) { mutableStateOf("update: $openedPath") }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(onDismissRequest = onCloseFile, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = openedPath,
                        style = CodeTypography.CodeMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (repoFilesState.openedFileSha != null) {
                        IconButton(onClick = { confirmDeleteFile = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف الملف", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                if (repoFilesState.isLoadingFileContent) {
                    Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        textStyle = CodeTypography.CodeSmall,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 380.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp)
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
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (confirmDeleteFile && openedPath != null && selectedProject != null && repoFilesState.openedFileSha != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteFile = false },
            title = { Text("تأكيد حذف الملف") },
            text = { Text("هل أنت متأكد من حذف $openedPath من المستودع؟") },
            confirmButton = {
                Button(onClick = {
                    confirmDeleteFile = false
                    onDeleteFile(selectedProject, openedPath, repoFilesState.openedFileSha)
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFile = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun FileRowCard(
    name: String,
    sizeBytes: Long?,
    onClick: () -> Unit
) {
    BuildBoxCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isCode = name.endsWith(".kt") || name.endsWith(".dart") || name.endsWith(".yml") ||
                name.endsWith(".yaml") || name.endsWith(".kts") || name.endsWith(".xml")
            Icon(
                imageVector = if (isCode) Icons.Rounded.Code else Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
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
        }
    }
}
