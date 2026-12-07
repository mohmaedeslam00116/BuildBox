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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BuildRunEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.BuildStatus
import com.example.data.workflow.WorkflowYamlGenerator
import com.example.ui.BuildBoxStrings
import com.example.ui.components.BottomTab
import com.example.ui.components.BuildBoxBottomBar
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.ProjectIconBadge
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

private enum class ProjectDetailTab(val label: String) {
    BUILDS("عمليات البناء"),
    WORKFLOW("ملف البناء"),
    SETTINGS("الإعدادات")
}

@Composable
fun ProjectDetailsScreen(
    projects: List<ProjectEntity>,
    selectedProject: ProjectEntity?,
    projectBuilds: List<BuildRunEntity>,
    strings: BuildBoxStrings,
    onSelectProject: (String) -> Unit,
    onNavigateTab: (BottomTab) -> Unit,
    onTriggerBuild: (ProjectEntity) -> Unit,
    onToggleAutoBuild: (String, Boolean) -> Unit,
    onOpenArtifact: (BuildRunEntity) -> Unit,
    onOpenWorkflowEditor: (ProjectEntity) -> Unit,
    onOpenBuildConfig: (ProjectEntity) -> Unit,
    onCreateNewProject: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var activeTab by remember { mutableStateOf(ProjectDetailTab.BUILDS) }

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
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (selectedProject == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "لا توجد مشاريع بعد",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "أنشئ مشروعاً جديداً برفع ملف ZIP أو استورد مستودع GitHub للبدء.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    PrimaryPillButton(
                        text = strings.createProject,
                        leadingIcon = Icons.Rounded.Add,
                        onClick = onCreateNewProject
                    )
                }
            } else {
                val successArtifacts = projectBuilds.filter { it.status == BuildStatus.SUCCESS }
                val avgSecs = projectBuilds.map { it.elapsedSeconds }.average().takeIf { !it.isNaN() }?.toInt() ?: 128

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Project switcher if more than 1 project
                    if (projects.size > 1) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                projects.forEach { proj ->
                                    val selected = proj.id == selectedProject.id
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLowest,
                                        border = if (selected) null else BorderStroke(1.dp, extended.outlineVariant),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onSelectProject(proj.id) }
                                    ) {
                                        Text(
                                            text = proj.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Project Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProjectIconBadge(iconKey = selectedProject.iconKey, size = 48.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedProject.name,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${selectedProject.repoFullName} · ${selectedProject.branch}",
                                        style = CodeTypography.CodeSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onTriggerBuild(selectedProject) },
                                shape = RoundedCornerShape(28.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("project_quick_build_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بناء الآن", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Quick Stats
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                label = "عمليات البناء",
                                value = projectBuilds.size.coerceAtLeast(1).toString(),
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "متوسط الوقت",
                                value = "${avgSecs / 60}m ${avgSecs % 60}s",
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "Version",
                                value = selectedProject.versionName,
                                isMono = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Auto-build on push Toggle
                    item {
                        BuildBoxCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "بناء تلقائي عند الرفع (Push)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Trigger APK build on every commit to ${selectedProject.branch}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = selectedProject.autoBuildOnPush,
                                    onCheckedChange = { onToggleAutoBuild(selectedProject.id, it) }
                                )
                            }
                        }
                    }

                    // Tabs: Builds / Workflow / Settings
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                ProjectDetailTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { activeTab = tab },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier.height(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = extended.outlineVariant)
                        }
                    }

                    when (activeTab) {
                        ProjectDetailTab.BUILDS -> {
                            item {
                                Text(
                                    text = "Downloadable Artifacts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (successArtifacts.isEmpty()) {
                                item {
                                    BuildBoxCard {
                                        Text(
                                            text = "No completed artifacts yet. Tap Build above to compile an APK or AAB.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(successArtifacts, key = { it.id }) { artifactRun ->
                                    BuildBoxCard(onClick = { onOpenArtifact(artifactRun) }) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = artifactRun.artifactName,
                                                    style = CodeTypography.CodeMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${artifactRun.artifactSizeMb} · ${artifactRun.buildType.label}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = "Download ${artifactRun.artifactName}",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProjectDetailTab.WORKFLOW -> {
                            item {
                                val yaml = selectedProject.customWorkflowYaml
                                    ?: WorkflowYamlGenerator.generate(selectedProject)
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = extended.codeBg
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = ".github/workflows/buildbox.yml",
                                            style = CodeTypography.CodeSmall,
                                            color = Color(0xFF94A3B8)
                                        )
                                        Text(
                                            text = yaml,
                                            style = CodeTypography.CodeSmall,
                                            color = extended.codeText
                                        )
                                        OutlinedButton(
                                            onClick = { onOpenWorkflowEditor(selectedProject) },
                                            shape = RoundedCornerShape(28.dp),
                                            border = BorderStroke(1.dp, Color(0xFF334155))
                                        ) {
                                            Text("Open Full Workflow Editor", color = Color(0xFFF1F5F9))
                                        }
                                    }
                                }
                            }
                        }

                        ProjectDetailTab.SETTINGS -> {
                            item {
                                BuildBoxCard {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Package: ${selectedProject.packageName}",
                                            style = CodeTypography.CodeMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Framework: ${selectedProject.framework.title} (${selectedProject.sdkVersion})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Keystore: ${selectedProject.keystoreName}",
                                            style = CodeTypography.CodeMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        PrimaryPillButton(
                                            text = "Edit Build Configuration",
                                            leadingIcon = Icons.Rounded.Tune,
                                            onClick = { onOpenBuildConfig(selectedProject) },
                                            modifier = Modifier.fillMaxWidth()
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

@Composable
private fun StatCard(
    label: String,
    value: String,
    isMono: Boolean = false,
    modifier: Modifier = Modifier
) {
    val extended = BuildBoxTheme.extended
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = extended.surfaceLowest,
        border = BorderStroke(1.dp, extended.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = if (isMono) CodeTypography.CodeMedium else MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
