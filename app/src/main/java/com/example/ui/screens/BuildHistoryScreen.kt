package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButtonButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.local.BuildRunEntity
import com.example.data.model.BuildBoxAssets
import com.example.data.model.BuildStatus
import com.example.ui.BuildBoxStrings
import com.example.ui.components.BottomTab
import com.example.ui.components.BuildBoxBottomBar
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildStatusBadge
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.tourTarget
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

private enum class HistoryFilter(val label: String) {
    ALL("الكل"),
    SUCCESS("ناجح"),
    FAILED("فشل"),
    RUNNING("قيد التشغيل")
}

@Composable
fun BuildHistoryScreen(
    buildRuns: List<BuildRunEntity>,
    strings: BuildBoxStrings,
    onNavigateTab: (BottomTab) -> Unit,
    onOpenBuildRun: (BuildRunEntity) -> Unit,
    onRerunBuild: (BuildRunEntity) -> Unit,
    onDeleteBuild: (String) -> Unit,
    onStartNewBuild: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var pendingDeleteRun by remember { mutableStateOf<BuildRunEntity?>(null) }

    val filteredRuns = remember(buildRuns, searchQuery, selectedFilter) {
        buildRuns.filter { run ->
            val matchesQuery = searchQuery.isBlank() ||
                run.projectName.contains(searchQuery, ignoreCase = true) ||
                run.branch.contains(searchQuery, ignoreCase = true)
            val matchesStatus = when (selectedFilter) {
                HistoryFilter.ALL -> true
                HistoryFilter.SUCCESS -> run.status == BuildStatus.SUCCESS
                HistoryFilter.FAILED -> run.status == BuildStatus.FAILED
                HistoryFilter.RUNNING -> run.status == BuildStatus.RUNNING
            }
            matchesQuery && matchesStatus
        }
    }

    val now = System.currentTimeMillis()
    val oneDayMs = 24 * 60 * 60_000L
    val twoDaysMs = 48 * 60 * 60_000L
    val todayRuns = remember(filteredRuns) {
        filteredRuns.filter { now - it.startedAtMillis < oneDayMs }
    }
    val yesterdayRuns = remember(filteredRuns) {
        filteredRuns.filter { (now - it.startedAtMillis) in oneDayMs until twoDaysMs }
    }
    val earlierRuns = remember(filteredRuns) {
        filteredRuns.filter { now - it.startedAtMillis >= twoDaysMs }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BuildBoxBottomBar(
                selectedTab = BottomTab.BUILDS,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.buildHistory,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (buildRuns.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${buildRuns.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Search & Chips
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input"),
                        placeholder = {
                            Text("ابحث باسم التطبيق أو الفرع...", style = MaterialTheme.typography.bodyMedium)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "بحث في السجل",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = extended.surfaceLowest,
                            focusedContainerColor = extended.surfaceLowest,
                            unfocusedBorderColor = extended.outlineVariant
                        )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .tourTarget("builds_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else extended.surfaceLowest,
                                border = if (selected) null else BorderStroke(1.dp, extended.outlineVariant),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedFilter = filter }
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredRuns.isEmpty()) {
                    val hasAnyBuilds = buildRuns.isNotEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(220.dp)
                                .aspectRatio(4f / 3f),
                            shape = RoundedCornerShape(20.dp),
                            color = extended.surfaceLow
                        ) {
                            SubcomposeAsyncImage(
                                model = BuildBoxAssets.ILLUST_EMPTY_STATE,
                                contentDescription = "No builds yet",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Rounded.Inventory2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (hasAnyBuilds) "لا توجد نتائج مطابقة" else "لا توجد عمليات بناء بعد",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (hasAnyBuilds) {
                                "جرّب تغيير الفلتر أو مسح كلمة البحث لعرض السجل."
                            } else {
                                "ابدأ أول بناء لتطبيقك لمشاهدة السجلات وملفات الـ APK هنا."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 260.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        if (hasAnyBuilds) {
                            PrimaryPillButton(
                                text = strings.clearFilter,
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = HistoryFilter.ALL
                                }
                            )
                        } else {
                            PrimaryPillButton(
                                text = strings.startNewBuild,
                                leadingIcon = Icons.Rounded.Add,
                                onClick = onStartNewBuild
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (todayRuns.isNotEmpty()) {
                            item {
                                Text(
                                    text = "اليوم",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                )
                            }
                            items(todayRuns, key = { it.id }) { run ->
                                HistoryRunCard(
                                    run = run,
                                    onOpen = { onOpenBuildRun(run) },
                                    onRerun = { onRerunBuild(run) },
                                    onDelete = { pendingDeleteRun = run }
                                )
                            }
                        }

                        if (yesterdayRuns.isNotEmpty()) {
                            item {
                                Text(
                                    text = "أمس",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(yesterdayRuns, key = { it.id }) { run ->
                                HistoryRunCard(
                                    run = run,
                                    onOpen = { onOpenBuildRun(run) },
                                    onRerun = { onRerunBuild(run) },
                                    onDelete = { pendingDeleteRun = run }
                                )
                            }
                        }

                        if (earlierRuns.isNotEmpty()) {
                            item {
                                Text(
                                    text = "سابقاً",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(earlierRuns, key = { it.id }) { run ->
                                HistoryRunCard(
                                    run = run,
                                    onOpen = { onOpenBuildRun(run) },
                                    onRerun = { onRerunBuild(run) },
                                    onDelete = { pendingDeleteRun = run }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val deleteTarget = pendingDeleteRun
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteRun = null },
            title = { Text("حذف سجل البناء؟") },
            text = { Text("سيتم حذف سجل "${deleteTarget.projectName}" من السجل المحلي على الهاتف فقط.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteRun = null
                        onDeleteBuild(deleteTarget.id)
                    }
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRun = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun HistoryRunCard(
    run: BuildRunEntity,
    onOpen: () -> Unit,
    onRerun: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    BuildBoxCard(onClick = onOpen) {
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
                val (bg, fg, icon) = when (run.status) {
                    BuildStatus.SUCCESS -> Triple(extended.successBg, extended.onSuccessBg, Icons.Rounded.CheckCircle)
                    BuildStatus.RUNNING -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Rounded.Sync)
                    else -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Rounded.Error)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = run.projectName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val durationStr = if (run.status == BuildStatus.RUNNING) {
                        val m = run.elapsedSeconds / 60
                        val s = run.elapsedSeconds % 60
                        String.format(java.util.Locale.US, "%02d:%02d", m, s)
                    } else {
                        val m = run.elapsedSeconds / 60
                        val s = run.elapsedSeconds % 60
                        if (m > 0) "${m}m ${s}s" else "${s}s"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BuildStatusBadge(status = run.status)
                        Text(
                            text = "v${run.versionName} · $durationStr",
                            style = CodeTypography.CodeSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (run.status == BuildStatus.RUNNING) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(onClick = onOpen)
                ) {
                    Text(
                        text = "عرض",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRerun, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "إعادة البناء",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "حذف السجل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
