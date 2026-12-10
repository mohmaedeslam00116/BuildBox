package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.BorderStroke
import com.example.ui.components.BuildBoxTonalIcon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.rotate
import com.example.ui.components.RepoListSkeletonLoader
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.GitHubRepoItem
import com.example.ui.BuildBoxStrings
import com.example.ui.RepoPickerUiState
import com.example.ui.components.BottomTab
import com.example.ui.components.BuildBoxBottomBar
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxScreenHeader
import com.example.ui.components.BuildBoxSearchField
import com.example.ui.components.tourTarget
import com.example.ui.theme.BuildBoxTheme

@Composable
fun ProjectsListScreen(
    repoState: RepoPickerUiState,
    strings: BuildBoxStrings,
    onNavigateTab: (BottomTab) -> Unit,
    onLoadRepositories: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectRepo: (GitHubRepoItem) -> Unit,
    onToggleVisibility: (GitHubRepoItem, Boolean) -> Unit = { _, _ -> },
    onReconnectGitHub: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var pendingVisibilityRepo by remember { mutableStateOf<GitHubRepoItem?>(null) }
    var visibilityFilter by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        if (repoState.repos.isEmpty() && !repoState.isLoading) {
            onLoadRepositories()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BuildBoxBottomBar(
                selectedTab = BottomTab.PROJECTS,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
            ) {
                // Header
                val refreshTransition = rememberInfiniteTransition(label = "refresh_spin")
                val refreshAngle by refreshTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "refresh_angle"
                )
                BuildBoxScreenHeader(
                    title = "مشاريعي",
                    subtitle = if (strings.isArabic) "مستودعات GitHub المتصلة" else "Connected GitHub Repositories",
                    countBadge = repoState.repos.size,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = extended.surfaceLow
                        ) {
                            IconButton(
                                onClick = onLoadRepositories,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "تحديث المستودعات",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = if (repoState.isLoading) Modifier.rotate(refreshAngle) else Modifier
                                )
                            }
                        }
                    }
                )

                // Modern Pill Search Bar
                BuildBoxSearchField(
                    value = repoState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = "ابحث باسم المشروع...",
                    searchContentDescription = "بحث",
                    clearContentDescription = "مسح البحث",
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .tourTarget("projects_search_bar")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Visibility Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(null to "الكل", true to "خاص", false to "عام")
                    filters.forEach { (filterVal, label) ->
                        val selected = visibilityFilter == filterVal
                        Surface(
                            onClick = { visibilityFilter = filterVal },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else extended.surfaceLowest,
                            border = if (selected) null else BorderStroke(1.dp, extended.outlineVariant)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val listUiState = when {
                    repoState.isLoading -> 0
                    repoState.error != null -> 1
                    else -> 2
                }
                Crossfade(targetState = listUiState, modifier = Modifier.tourTarget("projects_list_area"), label = "projects_state") { state ->
                when (state) {
                    0 -> {
                        RepoListSkeletonLoader(count = 5)
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = repoState.error ?: "تعذّر تحميل المستودعات",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (repoState.tokenExpired) {
                                Button(onClick = onReconnectGitHub) {
                                    Text("إعادة تسجيل الدخول")
                                }
                            } else {
                                Button(onClick = onLoadRepositories) {
                                    Text("إعادة المحاولة")
                                }
                            }
                        }
                    }

                    else -> {
                        val filtered = repoState.repos.filter {
                            val matchesQuery = repoState.searchQuery.isBlank() ||
                                it.name.contains(repoState.searchQuery, ignoreCase = true) ||
                                it.fullName.contains(repoState.searchQuery, ignoreCase = true)
                            val matchesVis = visibilityFilter == null || it.isPrivate == visibilityFilter
                            matchesQuery && matchesVis
                        }
                        if (filtered.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (repoState.searchQuery.isNotBlank()) "لا توجد مشاريع مطابقة للبحث" else "لا توجد مستودعات بعد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (repoState.searchQuery.isNotBlank()) {
                                        "جرّب كلمة بحث أخرى أو امسح البحث لعرض جميع المشاريع."
                                    } else {
                                        "أنشئ مشروعاً جديداً من الرئيسية أو حدّث القائمة."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                if (repoState.searchQuery.isNotBlank()) {
                                    Button(onClick = { onSearchChange("") }) {
                                        Text(strings.clearFilter)
                                    }
                                } else {
                                    Button(onClick = onLoadRepositories) {
                                        Text("تحديث")
                                    }
                                }
                            }
                        } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
                        ) {
                            item {
                                BuildBoxCard {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        filtered.forEachIndexed { idx, repo ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSelectRepo(repo) }
                                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    BuildBoxTonalIcon(
                                                        icon = if (repo.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                                                        containerColor = if (repo.isPrivate) extended.surfaceLow else MaterialTheme.colorScheme.primaryContainer,
                                                        iconColor = if (repo.isPrivate) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                                                        size = 42.dp,
                                                        iconSize = 20.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = repo.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${repo.defaultBranch} · ${repo.updatedLabel}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (repo.isPrivate) extended.surfaceLow else MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .clickable { pendingVisibilityRepo = repo }
                                                    ) {
                                                        Text(
                                                            text = if (repo.isPrivate) "خاص" else "عام",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (repo.isPrivate) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (idx < filtered.lastIndex) {
                                                HorizontalDivider(
                                                    color = extended.outlineVariant.copy(alpha = 0.5f),
                                                    modifier = Modifier.padding(horizontal = 14.dp)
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
                }
            }
        }
    }

    val targetRepo = pendingVisibilityRepo
    if (targetRepo != null) {
        val makePrivate = !targetRepo.isPrivate
        AlertDialog(
            onDismissRequest = { pendingVisibilityRepo = null },
            title = { Text(if (makePrivate) "تحويل المستودع إلى خاص" else "تحويل المستودع إلى عام") },
            text = {
                Text(
                    if (makePrivate) {
                        "سيصبح المستودع ${targetRepo.name} خاصاً ومقتصراً على حسابك فقط."
                    } else {
                        "سيصبح المستودع ${targetRepo.name} عاماً ومرئياً للجميع على GitHub (مناسب لنشر التحديثات عبر Releases)."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingVisibilityRepo = null
                        onToggleVisibility(targetRepo, makePrivate)
                    }
                ) {
                    Text(if (makePrivate) "تحويل إلى خاص" else "تحويل إلى عام")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVisibilityRepo = null }) { Text("إلغاء") }
            }
        )
    }
}
