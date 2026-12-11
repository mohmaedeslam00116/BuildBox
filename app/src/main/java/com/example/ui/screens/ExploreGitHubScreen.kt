package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GitHubRepoItem
import com.example.data.model.GitHubRepoPreviewData
import com.example.data.model.GitHubRepoTreeEntry
import com.example.ui.components.GitHubMarkdownView
import com.example.ui.ExploreGitHubUiState
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxSearchField
import com.example.ui.components.BuildBoxTonalIcon
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.SemanticSuccess

private data class ExploreFilterOption(
    val key: String,
    val label: String,
    val accentColor: Color
)

private val exploreFilters = listOf(
    ExploreFilterOption("TRENDING", "الأكثر شهرة", Color(0xFF6B5CE7)),
    ExploreFilterOption("ANDROID", "أندرويد", Color(0xFF3DDC84)),
    ExploreFilterOption("FLUTTER", "Flutter", Color(0xFF02569B)),
    ExploreFilterOption("KOTLIN", "Kotlin", Color(0xFFA97BFF)),
    ExploreFilterOption("PYTHON", "Python", Color(0xFF3572A5)),
    ExploreFilterOption("WEB", "ويب JS/TS", Color(0xFF3178C6)),
    ExploreFilterOption("MY_REPOS", "مشاريعي", Color(0xFFF59E0B))
)

private data class LanguageVisualSpec(
    val color: Color,
    val emblem: String,
    val shapeKind: String = "MONOGRAM"
)

private fun languageVisualFor(language: String): LanguageVisualSpec {
    return when (language.trim().lowercase()) {
        "kotlin" -> LanguageVisualSpec(Color(0xFFA97BFF), "Kt", "KOTLIN")
        "java" -> LanguageVisualSpec(Color(0xFFB07219), "Jv", "JAVA")
        "dart" -> LanguageVisualSpec(Color(0xFF00B4AB), "Dt", "DART")
        "python" -> LanguageVisualSpec(Color(0xFF3572A5), "Py", "PYTHON")
        "javascript" -> LanguageVisualSpec(Color(0xFFF1E05A), "JS", "MONOGRAM")
        "typescript" -> LanguageVisualSpec(Color(0xFF3178C6), "TS", "MONOGRAM")
        "c++" -> LanguageVisualSpec(Color(0xFFF34B7D), "C+", "MONOGRAM")
        "c" -> LanguageVisualSpec(Color(0xFF555555), "C", "MONOGRAM")
        "c#" -> LanguageVisualSpec(Color(0xFF178600), "C#", "MONOGRAM")
        "swift" -> LanguageVisualSpec(Color(0xFFF05138), "Sw", "SWIFT")
        "go" -> LanguageVisualSpec(Color(0xFF00ADD8), "Go", "MONOGRAM")
        "rust" -> LanguageVisualSpec(Color(0xFFDEA584), "Rs", "MONOGRAM")
        "ruby" -> LanguageVisualSpec(Color(0xFF701516), "Rb", "DIAMOND")
        "php" -> LanguageVisualSpec(Color(0xFF4F5D95), "PHP", "MONOGRAM")
        "html" -> LanguageVisualSpec(Color(0xFFE34C26), "<>", "MONOGRAM")
        "css" -> LanguageVisualSpec(Color(0xFF563D7C), "#", "MONOGRAM")
        "scss", "sass" -> LanguageVisualSpec(Color(0xFFC6538C), "S", "MONOGRAM")
        "shell", "bash", "sh" -> LanguageVisualSpec(Color(0xFF89E051), "\$_", "MONOGRAM")
        "xml" -> LanguageVisualSpec(Color(0xFF0060AC), "XL", "MONOGRAM")
        "vue" -> LanguageVisualSpec(Color(0xFF41B883), "V", "MONOGRAM")
        "svelte" -> LanguageVisualSpec(Color(0xFFFF3E00), "Sv", "MONOGRAM")
        "gradle" -> LanguageVisualSpec(Color(0xFF02303A), "Gr", "MONOGRAM")
        "objective-c" -> LanguageVisualSpec(Color(0xFF438EFF), "OC", "MONOGRAM")
        "jupyter notebook" -> LanguageVisualSpec(Color(0xFFDA5B0B), "JN", "MONOGRAM")
        "dockerfile" -> LanguageVisualSpec(Color(0xFF384D54), "Dk", "MONOGRAM")
        else -> LanguageVisualSpec(Color(0xFF6B5CE7), language.take(2).uppercase().ifBlank { "</>" }, "MONOGRAM")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreGitHubScreen(
    state: ExploreGitHubUiState,
    onOpenDrawer: () -> Unit,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectFilter: (String) -> Unit,
    onSelectSort: (String) -> Unit,
    onLoadMore: () -> Unit = {},
    onOpenPreview: (GitHubRepoItem) -> Unit = {},
    onClosePreview: () -> Unit = {},
    onNavigatePreviewPath: (String) -> Unit = {},
    onOpenPreviewFile: (GitHubRepoTreeEntry) -> Unit = {},
    onClosePreviewFile: () -> Unit = {},
    onSearchTopic: (String) -> Unit = {},
    onDownloadRepoZip: (GitHubRepoItem) -> Unit,
    onDismissMessage: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        if (state.repos.isEmpty() && !state.isLoading) {
            onSearch()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "فتح القائمة الجانبية",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "استكشف GitHub",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "تصفّح المشاريع بألوان وشعارات اللغات ونزّلها ZIP بضغطة واحدة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search Bar + Search Trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    BuildBoxSearchField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholder = "ابحث عن مشروع، مكتبة، أو مطوّر...",
                        searchContentDescription = "بحث",
                        clearContentDescription = "مسح البحث"
                    )
                }
                Button(
                    onClick = onSearch,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "تنفيذ البحث",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بحث", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips with language/category dot color
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                exploreFilters.forEach { opt ->
                    val selected = state.selectedFilter == opt.key
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(opt.key) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(opt.accentColor)
                            )
                        },
                        label = {
                            Text(
                                text = opt.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = opt.accentColor.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = opt.accentColor.copy(alpha = 0.65f)
                        )
                    )
                }
            }

            // Sort Row + Count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "الترتيب:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilterChip(
                    selected = state.sortBy == "stars",
                    onClick = { onSelectSort("stars") },
                    label = { Text("الأكثر نجوماً") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                FilterChip(
                    selected = state.sortBy == "updated",
                    onClick = { onSelectSort("updated") },
                    label = { Text("الأحدث تحديثاً") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                if (state.repos.isNotEmpty()) {
                    Text(
                        text = "${state.repos.size} مشروع",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onSearch, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "تحديث النتائج",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Status Banners
            if (!state.infoMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SemanticSuccess.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.infoMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "إخفاء",
                            style = MaterialTheme.typography.labelMedium,
                            color = SemanticSuccess,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable { onDismissMessage() }
                        )
                    }
                }
            }

            if (!state.error.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "إعادة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable { onSearch() }
                        )
                    }
                }
            }

            // Content Area
            when {
                state.isLoading && state.repos.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "جاري جلب مستودعات GitHub...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                state.repos.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BuildBoxTonalIcon(
                                icon = Icons.Rounded.Explore,
                                iconColor = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "لا توجد مستودعات مطابقة حالياً",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "جرّب كلمة بحث أخرى أو اختر فلتر لغة مختلف.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.repos, key = { it.fullName }) { repo ->
                            ExploreRepoCard(
                                repo = repo,
                                isDownloading = state.downloadingRepoFullName == repo.fullName,
                                anyDownloading = state.downloadingRepoFullName != null,
                                onOpenPreview = { onOpenPreview(repo) },
                                onTopicClick = onSearchTopic,
                                onDownloadZip = { onDownloadRepoZip(repo) },
                                onOpenInBrowser = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(repo.htmlUrl))
                                    context.startActivity(intent)
                                }
                            )
                        }

                        if (state.canLoadMore) {
                            item(key = "load_more_btn") {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    enabled = !state.isLoadingMore,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("جاري تحميل المزيد...")
                                    } else {
                                        Text("تحميل المزيد من المشاريع", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Preview Modal Bottom Sheet
        val preview = state.preview
        if (preview != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = onClosePreview,
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                ExploreRepoPreviewSheet(
                    preview = preview,
                    isDownloading = state.downloadingRepoFullName == preview.repo.fullName,
                    anyDownloading = state.downloadingRepoFullName != null,
                    onNavigatePath = onNavigatePreviewPath,
                    onOpenFile = onOpenPreviewFile,
                    onCloseFile = onClosePreviewFile,
                    onDownloadZip = { onDownloadRepoZip(preview.repo) },
                    onCopyUrl = {
                        clipboard.setText(AnnotatedString(preview.repo.htmlUrl))
                    },
                    onOpenInBrowser = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(preview.repo.htmlUrl))
                        context.startActivity(intent)
                    },
                    onClose = onClosePreview
                )
            }
        }
    }
}

@Composable
private fun LanguageLogoBadge(language: String) {
    val spec = remember(language) { languageVisualFor(language) }
    val textColor = if (spec.color == Color(0xFFF1E05A) || spec.color == Color(0xFF89E051) || spec.color == Color(0xFFDEA584)) {
        Color(0xFF121316)
    } else {
        Color.White
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = spec.color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, spec.color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Custom vector/monogram language logo box
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(spec.color),
                contentAlignment = Alignment.Center
            ) {
                when (spec.shapeKind) {
                    "KOTLIN" -> {
                        Canvas(modifier = Modifier.size(12.dp)) {
                            val p = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(0f, size.height)
                                close()
                                moveTo(0f, size.height)
                                lineTo(size.width, size.height * 0.45f)
                                lineTo(size.width, size.height)
                                close()
                            }
                            drawPath(p, color = Color.White)
                        }
                    }
                    "DART" -> {
                        Canvas(modifier = Modifier.size(12.dp)) {
                            val p = Path().apply {
                                moveTo(size.width * 0.2f, 0f)
                                lineTo(size.width, size.height * 0.35f)
                                lineTo(size.width * 0.7f, size.height)
                                lineTo(0f, size.height * 0.55f)
                                close()
                            }
                            drawPath(p, color = Color.White)
                        }
                    }
                    "PYTHON" -> {
                        Canvas(modifier = Modifier.size(12.dp)) {
                            drawCircle(
                                color = Color(0xFFFFD43B),
                                radius = size.minDimension * 0.22f,
                                center = Offset(size.width * 0.32f, size.height * 0.32f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = size.minDimension * 0.22f,
                                center = Offset(size.width * 0.68f, size.height * 0.68f)
                            )
                        }
                    }
                    "DIAMOND" -> {
                        Canvas(modifier = Modifier.size(11.dp)) {
                            val p = Path().apply {
                                moveTo(size.width / 2f, 0f)
                                lineTo(size.width, size.height * 0.4f)
                                lineTo(size.width / 2f, size.height)
                                lineTo(0f, size.height * 0.4f)
                                close()
                            }
                            drawPath(p, color = Color.White)
                        }
                    }
                    else -> {
                        Text(
                            text = spec.emblem,
                            color = textColor,
                            fontSize = if (spec.emblem.length >= 3) 7.sp else 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }

            // Official language color dot + name
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(spec.color)
                    )
                    Text(
                        text = language,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExploreRepoCard(
    repo: GitHubRepoItem,
    isDownloading: Boolean,
    anyDownloading: Boolean,
    onOpenPreview: () -> Unit,
    onTopicClick: (String) -> Unit,
    onDownloadZip: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    val spec = remember(repo.language) { languageVisualFor(repo.language) }

    BuildBoxCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenPreview() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Top Row: Repo Full Name + Language Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = repo.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (repo.isPrivate) "خاص" else "عام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (repo.archived) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "مؤرشف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (repo.licenseName.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = spec.color.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = repo.licenseName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                LanguageLogoBadge(language = repo.language)
            }

            if (repo.description.isNotBlank()) {
                Text(
                    text = repo.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Topics pills (tap to search topic)
            if (repo.topics.isNotEmpty()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repo.topics.take(3).forEach { topic ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onTopicClick(topic) }
                            ) {
                                Text(
                                    text = "#$topic",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Stats Row: Stars, Forks, Branch, Updated
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = formatCompactCount(repo.starsCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallSplit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatCompactCount(repo.forksCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountTree,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = repo.defaultBranch,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = repo.updatedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onDownloadZip,
                    enabled = !anyDownloading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري التنزيل...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنزيل المشروع (ZIP)", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = onOpenPreview,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("معاينة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onOpenInBrowser,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "فتح في GitHub",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreRepoPreviewSheet(
    preview: GitHubRepoPreviewData,
    isDownloading: Boolean,
    anyDownloading: Boolean,
    onNavigatePath: (String) -> Unit,
    onOpenFile: (GitHubRepoTreeEntry) -> Unit,
    onCloseFile: () -> Unit,
    onDownloadZip: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(preview.repo.fullName) { mutableIntStateOf(0) }
    val repo = preview.repo

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Sheet Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = repo.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguageLogoBadge(language = repo.language)
                    if (repo.licenseName.isNotBlank()) {
                        Text(
                            text = repo.licenseName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "★ ${formatCompactCount(repo.starsCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF59E0B),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "إغلاق")
            }
        }

        if (repo.description.isNotBlank()) {
            Text(
                text = repo.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Switcher: README / Files
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("README", fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("الملفات (${preview.entries.size})", fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            )
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                preview.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                !preview.error.isNullOrBlank() && selectedTab == 1 -> {
                    Text(
                        text = preview.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                selectedTab == 0 -> {
                    var showRawReadme by remember(preview.repo.fullName) { mutableStateOf(false) }
                    val hasReadme = preview.readmeMarkdown.isNotBlank()
                    val readme = preview.readmeMarkdown.ifBlank { "لا يوجد ملف README متاح في هذا المستودع." }
                    val rawBaseUrl = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch.ifBlank { "main" }}/"

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp)
                    ) {
                        if (hasReadme) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                FilterChip(
                                    selected = !showRawReadme,
                                    onClick = { showRawReadme = false },
                                    label = { Text("عرض منسّق", style = MaterialTheme.typography.labelSmall) }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                FilterChip(
                                    selected = showRawReadme,
                                    onClick = { showRawReadme = true },
                                    label = { Text("كود خام", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        if (!hasReadme) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = readme,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else if (showRawReadme) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = readme,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                GitHubMarkdownView(
                                    markdown = readme,
                                    rawBaseUrl = rawBaseUrl,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
                selectedTab == 1 && preview.openedFilePath != null -> {
                    val filePath = preview.openedFilePath
                    val isMarkdownFile = filePath.endsWith(".md", ignoreCase = true) ||
                        filePath.endsWith(".markdown", ignoreCase = true)
                    var showRawFile by remember(filePath) { mutableStateOf(false) }
                    val fileDir = filePath.substringBeforeLast("/", "")
                    val rawBaseUrl = if (fileDir.isBlank()) {
                        "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch.ifBlank { "main" }}/"
                    } else {
                        "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch.ifBlank { "main" }}/$fileDir/"
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.clickable { onCloseFile() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "رجوع للملفات",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (isMarkdownFile) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = !showRawFile,
                                        onClick = { showRawFile = false },
                                        label = { Text("منسّق", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = showRawFile,
                                        onClick = { showRawFile = true },
                                        label = { Text("خام", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = filePath,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        if (preview.isLoadingFile) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            val content = preview.openedFileContent.orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 12.dp)
                            ) {
                                if (isMarkdownFile && !showRawFile) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        GitHubMarkdownView(
                                            markdown = content.ifBlank { "الملف فارغ." },
                                            rawBaseUrl = rawBaseUrl,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                } else {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = content.ifBlank { "الملف فارغ." },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (preview.currentPath.isNotBlank()) {
                            item(key = "up_dir") {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val parent = preview.currentPath.substringBeforeLast("/", "")
                                            onNavigatePath(parent)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = ".. (الرجوع للأعلى من /${preview.currentPath})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        items(preview.entries, key = { it.path }) { entry: GitHubRepoTreeEntry ->
                            val isDir = entry.type == "dir"
                            val isMd = !isDir && (entry.name.endsWith(".md", ignoreCase = true) || entry.name.endsWith(".markdown", ignoreCase = true))
                            val isPreviewableText = isMd || (!isDir && listOf(
                                ".txt", ".kt", ".java", ".xml", ".json", ".yml", ".yaml",
                                ".gradle", ".kts", ".py", ".dart", ".js", ".ts", ".html",
                                ".css", ".sh", ".properties", ".toml", ".gitignore"
                            ).any { ext -> entry.name.endsWith(ext, ignoreCase = true) })
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isDir || isPreviewableText) {
                                        if (isDir) onNavigatePath(entry.path) else onOpenFile(entry)
                                    }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isDir -> Icons.Rounded.Folder
                                                isMd -> Icons.Rounded.Description
                                                else -> Icons.Rounded.Code
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                isDir -> Color(0xFFF59E0B)
                                                isMd -> Color(0xFF38BDF8)
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isDir) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!isDir && entry.sizeBytes > 0) {
                                            Text(
                                                text = formatByteSize(entry.sizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Fixed Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDownloadZip,
                enabled = !anyDownloading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("جاري التنزيل...")
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تنزيل ZIP", fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedButton(
                onClick = onCopyUrl,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الرابط", modifier = Modifier.size(17.dp))
            }

            OutlinedButton(
                onClick = onOpenInBrowser,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "فتح في GitHub", modifier = Modifier.size(17.dp))
            }
        }
    }
}

private fun formatCompactCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format("%.1fk", count / 1_000f)
        else -> count.toString()
    }
}

private fun formatByteSize(bytes: Long): String {
    return when {
        bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576f)
        bytes >= 1_024 -> "${bytes / 1_024} KB"
        else -> "$bytes B"
    }
}
