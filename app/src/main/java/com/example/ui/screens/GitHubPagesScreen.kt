package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.BuildBoxRepository.PagesBuildMode
import com.example.ui.BuildBoxStrings
import com.example.ui.GitHubPagesUiState
import com.example.ui.RepoPickerUiState
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.BottomTab
import com.example.ui.components.BuildBoxBottomBar
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxOrbitalLoader
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.LocalTourRegistry
import com.example.ui.components.tourTarget
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubPagesScreen(
    pagesState: GitHubPagesUiState,
    repoState: RepoPickerUiState,
    strings: BuildBoxStrings,
    onNavigateTab: (BottomTab) -> Unit,
    onLoadRepositories: () -> Unit,
    onDeploySite: (
        fileUri: Uri,
        fileName: String,
        createNewRepo: Boolean,
        newRepoName: String,
        existingRepoFullName: String,
        isPrivate: Boolean,
        buildMode: PagesBuildMode
    ) -> Unit,
    onRefreshStatus: (String) -> Unit,
    onClearError: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val tourRegistry = LocalTourRegistry.current

    LaunchedEffect(tourRegistry?.activeTargetKey) {
        when (tourRegistry?.activeTargetKey) {
            "pages_file_picker" -> listState.animateScrollToItem(2)
            "pages_deploy_btn" -> listState.animateScrollToItem(4)
        }
    }

    var createNewRepo by remember { mutableStateOf(true) }
    var newRepoName by remember { mutableStateOf("") }
    var selectedExistingRepo by remember { mutableStateOf("") }
    var repoDropdownExpanded by remember { mutableStateOf(false) }
    var isPrivate by remember { mutableStateOf(false) }
    var buildMode by remember { mutableStateOf(PagesBuildMode.AUTO) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedFileSize by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (repoState.repos.isEmpty() && !repoState.isLoading) {
            onLoadRepositories()
        }
    }

    LaunchedEffect(repoState.repos) {
        if (selectedExistingRepo.isBlank() && repoState.repos.isNotEmpty()) {
            selectedExistingRepo = repoState.repos.first().fullName
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            var name = "website.zip"
            var sizeStr = ""
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) {
                        val bytes = cursor.getLong(sizeIdx)
                        sizeStr = if (bytes >= 1024 * 1024) {
                            String.format(java.util.Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
                        } else {
                            "${(bytes / 1024.0).toInt().coerceAtLeast(1)} KB"
                        }
                    }
                }
            }
            selectedFileName = name
            selectedFileSize = sizeStr
            if (newRepoName.isBlank()) {
                newRepoName = name.substringBeforeLast(".")
                    .lowercase()
                    .replace(Regex("[^a-z0-9-]"), "-")
                    .trim('-')
                    .ifBlank { "my-web-site" }
            }
            onClearError()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BuildBoxBottomBar(
                selectedTab = BottomTab.PAGES,
                strings = strings,
                onSelectTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub Pages",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ارفع موقعك (ZIP أو HTML) لبنائه ونشره على رابط مجاني مباشر",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Target Mode Selector
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { createNewRepo = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (createNewRepo) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLow,
                            border = if (createNewRepo) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Text(
                                text = "إنشاء موقع جديد",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (createNewRepo) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp)
                            )
                        }
                        Surface(
                            onClick = { createNewRepo = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (!createNewRepo) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLow,
                            border = if (!createNewRepo) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Text(
                                text = "مستودع حالي",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (!createNewRepo) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp)
                            )
                        }
                    }
                }

                // Upload File Card
                item {
                    BuildBoxCard(
                        modifier = Modifier.tourTarget("pages_file_picker"),
                        selected = selectedUri != null,
                        onClick = {
                            filePickerLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "text/html",
                                    "*/*"
                                )
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selectedUri != null) extended.successBg else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selectedUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = if (selectedUri != null) extended.onSuccessBg else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedUri != null) selectedFileName else "اختر ملف الموقع (.zip أو .html)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (selectedUri != null) {
                                        "جاهز للنشر${if (selectedFileSize.isNotBlank()) " · $selectedFileSize" else ""} (اضغط للتغيير)"
                                    } else {
                                        "يدعم مواقع HTML/CSS/JS ومشاريع React / Vite / Astro"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Repo Settings
                item {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (createNewRepo) {
                                OutlinedTextField(
                                    value = newRepoName,
                                    onValueChange = { newRepoName = it },
                                    label = { Text("اسم المستودع / الموقع") },
                                    placeholder = { Text("my-portfolio") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "مستودع خاص (Private)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "يتطلب حساب GitHub Pro لـ Pages الخاصة؛ الحساب المجاني يتطلب عام (Public)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isPrivate,
                                        onCheckedChange = { isPrivate = it }
                                    )
                                }
                            } else {
                                ExposedDropdownMenuBox(
                                    expanded = repoDropdownExpanded,
                                    onExpandedChange = { repoDropdownExpanded = !repoDropdownExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = selectedExistingRepo.ifBlank { "اختر المستودع" },
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("المستودع المستهدف") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = repoDropdownExpanded) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = repoDropdownExpanded,
                                        onDismissRequest = { repoDropdownExpanded = false }
                                    ) {
                                        repoState.repos.forEach { repo ->
                                            DropdownMenuItem(
                                                text = { Text(repo.fullName) },
                                                onClick = {
                                                    selectedExistingRepo = repo.fullName
                                                    repoDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "طريقة البناء",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    PagesBuildMode.AUTO to "تلقائي (ذكي)",
                                    PagesBuildMode.STATIC_HTML to "HTML ثابت",
                                    PagesBuildMode.NODE_BUILD to "React / Vite"
                                ).forEach { (mode, label) ->
                                    val active = buildMode == mode
                                    Surface(
                                        onClick = { buildMode = mode },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else extended.surfaceLow
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Deploy Action / Progress
                item {
                    if (pagesState.isDeploying) {
                        BuildBoxCard(selected = true) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BuildBoxOrbitalLoader(
                                    label = pagesState.progressMessage ?: "جاري بناء ونشر الموقع..."
                                )
                            }
                        }
                    } else {
                        PrimaryPillButton(
                            text = "بناء ونشر على GitHub Pages",
                            leadingIcon = Icons.Rounded.RocketLaunch,
                            enabled = selectedUri != null && (createNewRepo || selectedExistingRepo.isNotBlank()),
                            onClick = {
                                val uri = selectedUri ?: return@PrimaryPillButton
                                onDeploySite(
                                    uri,
                                    selectedFileName.ifBlank { "website.zip" },
                                    createNewRepo,
                                    newRepoName,
                                    selectedExistingRepo,
                                    isPrivate,
                                    buildMode
                                )
                            },
                            modifier = Modifier.fillMaxWidth().tourTarget("pages_deploy_btn")
                        )
                    }
                }

                // Error Banner
                if (pagesState.error != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pagesState.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onClearError,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "إغلاق التنبيه",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Result Card
                val deployedUrl = pagesState.lastPagesUrl
                val deployedRepo = pagesState.lastRepoFullName
                if (!deployedUrl.isNullOrBlank() && !deployedRepo.isNullOrBlank()) {
                    item {
                        AnimatedEntrance {
                            BuildBoxCard(selected = true) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val isDeployed = pagesState.lastStatus == "deployed"
                                    val isFailed = pagesState.lastStatus == "failed"
                                    val statusBadgeText = when {
                                        isDeployed -> "تم النشر بنجاح ✓"
                                        isFailed -> "فشل النشر"
                                        else -> "جاري البناء والنشر..."
                                    }
                                    val statusBg = when {
                                        isDeployed -> extended.successBg
                                        isFailed -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                    val statusFg = when {
                                        isDeployed -> extended.onSuccessBg
                                        isFailed -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Public,
                                                contentDescription = null,
                                                tint = if (isDeployed) extended.semanticSuccess else MaterialTheme.colorScheme.primary
                                            )
                                            Surface(shape = CircleShape, color = statusBg) {
                                                Text(
                                                    text = statusBadgeText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusFg,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onRefreshStatus(deployedRepo) }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "تحديث الحالة")
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extended.surfaceLow
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = deployedUrl,
                                                    style = CodeTypography.CodeSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(deployedUrl))
                                                    Toast.makeText(context, "تم نسخ رابط الموقع", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ContentCopy,
                                                    contentDescription = "نسخ",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = when (pagesState.lastStatus) {
                                            "deployed" -> "الموقع منشور ومتاح الآن عبر الرابط أعلاه."
                                            "failed" -> "تعذّر إكمال النشر — افتح سجل النشر لمعرفة السبب."
                                            else -> "جاري البناء على GitHub Actions (يُحدّث تلقائياً كل 4 ثوانٍ)..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(deployedUrl)))
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("فتح الموقع")
                                        }
                                        if (!pagesState.lastWorkflowUrl.isNullOrBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pagesState.lastWorkflowUrl)))
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("سجل النشر")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
