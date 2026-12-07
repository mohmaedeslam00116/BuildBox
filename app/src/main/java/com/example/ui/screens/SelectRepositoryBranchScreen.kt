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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GitHubRepoItem
import com.example.ui.RepoPickerUiState
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.WizardStepHeader
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectRepositoryBranchScreen(
    repoState: RepoPickerUiState,
    selectedRepo: GitHubRepoItem?,
    selectedBranch: String,
    onSearchChange: (String) -> Unit,
    onSelectRepo: (GitHubRepoItem) -> Unit,
    onSelectBranch: (String) -> Unit,
    onRetryLoad: () -> Unit,
    onReconnectGitHub: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var branchExpanded by remember { mutableStateOf(false) }

    val filteredRepos = remember(repoState.repos, repoState.searchQuery) {
        if (repoState.searchQuery.isBlank()) repoState.repos
        else repoState.repos.filter {
            it.fullName.contains(repoState.searchQuery, ignoreCase = true) ||
                it.language.contains(repoState.searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = extended.outlineVariant)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PrimaryPillButton(
                            text = "Continue",
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            onClick = onContinue,
                            enabled = selectedRepo != null || repoState.repos.isEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .testTag("wizard_step2_continue")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
            ) {
                WizardStepHeader(
                    step = 2,
                    title = "Select Repository & Branch",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Search Bar
                    item {
                        OutlinedTextField(
                            value = repoState.searchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("repo_search_input"),
                            placeholder = {
                                Text(
                                    text = "Search your GitHub repositories...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search repositories",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = extended.surfaceLowest,
                                focusedContainerColor = extended.surfaceLowest,
                                unfocusedBorderColor = extended.outlineVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    if (repoState.isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (repoState.error != null) {
                        item {
                            BuildBoxCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = repoState.error,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    OutlinedButton(
                                        onClick = if (repoState.tokenExpired) onReconnectGitHub else onRetryLoad,
                                        shape = RoundedCornerShape(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(if (repoState.tokenExpired) "Reconnect GitHub" else "Retry")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredRepos, key = { it.fullName }) { repo ->
                            val isSelected = selectedRepo?.fullName == repo.fullName
                            BuildBoxCard(
                                selected = isSelected,
                                onClick = { onSelectRepo(repo) },
                                modifier = Modifier.testTag("repo_card_${repo.name}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = repo.fullName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = if (repo.isPrivate) extended.surfaceContainer
                                                else MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = if (repo.isPrivate) "Private" else "Public",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (repo.isPrivate) MaterialTheme.colorScheme.onSurfaceVariant
                                                    else MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val dotColor = if (repo.language.equals("Dart", true)) BrandTeal else BrandIndigo
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                                Text(
                                                    text = repo.language,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = repo.updatedLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected repository",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Target Branch Dropdown
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Target Branch",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ExposedDropdownMenuBox(
                                expanded = branchExpanded,
                                onExpandedChange = { branchExpanded = !branchExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedBranch,
                                    onValueChange = {},
                                    readOnly = true,
                                    textStyle = CodeTypography.CodeMedium,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AltRoute,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .testTag("branch_dropdown"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = extended.surfaceLowest,
                                        focusedContainerColor = extended.surfaceLowest,
                                        unfocusedBorderColor = extended.outlineVariant,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = branchExpanded,
                                    onDismissRequest = { branchExpanded = false }
                                ) {
                                    repoState.branches.forEach { branch ->
                                        DropdownMenuItem(
                                            text = { Text(text = branch, style = CodeTypography.CodeMedium) },
                                            onClick = {
                                                onSelectBranch(branch)
                                                branchExpanded = false
                                            }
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
