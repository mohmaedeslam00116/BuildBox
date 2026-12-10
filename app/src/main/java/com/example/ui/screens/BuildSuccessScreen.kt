package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BuildRunEntity
import com.example.data.model.BuildOutputType
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.AnimatedSuccessBurst
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.ProjectIconBadge
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@Composable
fun BuildSuccessScreen(
    buildRun: BuildRunEntity?,
    onDownloadArtifact: (BuildRunEntity) -> Unit,
    onInstallArtifact: (BuildRunEntity) -> Unit,
    onShareArtifact: (BuildRunEntity) -> Unit,
    onRerunBuild: (BuildRunEntity) -> Unit,
    onClose: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var showQrDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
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
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = extended.surfaceLow) {
                    IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = extended.successBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = extended.onSuccessBg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "نجح البناء",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.onSuccessBg
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Celebration Checkmark & Headline
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedSuccessBurst(
                            circleColor = extended.successBg,
                            checkColor = extended.onSuccessBg
                        )
                        Text(
                            text = "ملف APK جاهز!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "تم البناء بنجاح ويمكنك تنزيل الحزمة وتثبيتها الآن.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // File Info Card
                item {
                    AnimatedEntrance(delayMillis = 160) {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ProjectIconBadge(iconKey = buildRun?.iconKey ?: "storefront", size = 56.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildRun?.projectName ?: "MyShop App",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildRun?.artifactName ?: "myshop-v1.4.2-release.apk",
                                        style = CodeTypography.CodeSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.6f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetadataCell(
                                    label = "حجم الملف",
                                    value = buildRun?.artifactSizeMb ?: "18.4 MB",
                                    modifier = Modifier.weight(1f)
                                )
                                MetadataCell(
                                    label = "الإصدار",
                                    value = "${buildRun?.versionName ?: "1.4.2"} (${buildRun?.versionCode ?: 15})",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val secs = buildRun?.elapsedSeconds ?: 134
                                val duration = "${secs / 60}m ${secs % 60}s"
                                MetadataCell(
                                    label = "مدة البناء",
                                    value = duration,
                                    modifier = Modifier.weight(1f)
                                )
                                MetadataCell(
                                    label = "رقم التغيير",
                                    value = buildRun?.commitSha ?: "a8f39c1",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    }
                }

                // Primary Actions
                item {
                    val isWindowsBuild = buildRun?.buildType == BuildOutputType.WINDOWS_APP
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryPillButton(
                            text = if (isWindowsBuild) "تنزيل حزمة ويندوز" else "تنزيل APK",
                            leadingIcon = Icons.Rounded.Download,
                            onClick = { buildRun?.let(onDownloadArtifact) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("download_apk_button")
                        )
                        if (!isWindowsBuild) {
                            PrimaryPillButton(
                                text = "تثبيت على هذا الهاتف",
                                leadingIcon = Icons.Rounded.InstallMobile,
                                onClick = { buildRun?.let(onInstallArtifact) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("install_apk_button")
                            )
                        }
                    }
                }

                // Secondary 3-Column Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionTile(
                            icon = Icons.Rounded.Share,
                            label = "Share link",
                            onClick = { buildRun?.let(onShareArtifact) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionTile(
                            icon = Icons.Rounded.QrCode2,
                            label = "Show QR",
                            onClick = { showQrDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionTile(
                            icon = Icons.Rounded.Replay,
                            label = "Re-run",
                            onClick = { buildRun?.let(onRerunBuild) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        val seed = (buildRun?.artifactName ?: "myshop-v1.4.2-release.apk").hashCode()
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Scan to Download APK", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, extended.outlineVariant)
                    ) {
                        DeterministicQrMatrix(
                            seed = seed,
                            modifier = Modifier
                                .size(180.dp)
                                .padding(16.dp)
                        )
                    }
                    Text(
                        text = buildRun?.artifactName ?: "myshop-v1.4.2-release.apk",
                        style = CodeTypography.CodeSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) { Text("تم") }
            }
        )
    }
}

@Composable
private fun MetadataCell(label: String, value: String, modifier: Modifier = Modifier) {
    val extended = BuildBoxTheme.extended
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = extended.surfaceLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = CodeTypography.CodeMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecondaryActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BuildBoxCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DeterministicQrMatrix(seed: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 15
        val cell = size.width / grid
        fun drawFinder(startX: Int, startY: Int) {
            for (y in 0..4) {
                for (x in 0..4) {
                    val border = x == 0 || x == 4 || y == 0 || y == 4
                    val center = x == 2 && y == 2
                    if (border || center) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset((startX + x) * cell, (startY + y) * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(grid - 5, 0)
        drawFinder(0, grid - 5)

        var state = seed xor 0x5F3759DF
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val inTopLeft = x < 6 && y < 6
                val inTopRight = x >= grid - 6 && y < 6
                val inBottomLeft = x < 6 && y >= grid - 6
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    state = state * 1664525 + 1013904223
                    if ((state ushr 16) and 1 == 1) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(x * cell, y * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
    }
}
