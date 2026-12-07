package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.BuildBoxAssets
import com.example.data.model.EmptyErrorStateKind
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BuildBoxTheme

private data class StatePreviewSpec(
    val imageUrl: String,
    val badgeIcon: ImageVector,
    val badgeLabel: String,
    val title: String,
    val description: String,
    val ctaLabel: String,
    val ctaIcon: ImageVector
)

@Composable
fun EmptyErrorStatesScreen(
    onCreateFirstProject: () -> Unit,
    onReconnectGitHub: () -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val context = LocalContext.current
    var activeKind by remember { mutableStateOf(EmptyErrorStateKind.NO_PROJECTS) }

    val spec = when (activeKind) {
        EmptyErrorStateKind.NO_PROJECTS -> StatePreviewSpec(
            imageUrl = BuildBoxAssets.ILLUST_EMPTY_STATE,
            badgeIcon = Icons.Rounded.Inventory2,
            badgeLabel = "Empty Workspace",
            title = "No projects yet",
            description = "Pick a beginner-friendly template or connect a GitHub repository to build your first APK.",
            ctaLabel = "Create First Project",
            ctaIcon = Icons.Rounded.Add
        )
        EmptyErrorStateKind.NO_INTERNET -> StatePreviewSpec(
            imageUrl = BuildBoxAssets.ILLUST_EMPTY_STATE,
            badgeIcon = Icons.Rounded.WifiOff,
            badgeLabel = "Offline",
            title = "No internet connection",
            description = "BuildBox needs a connection to trigger GitHub Actions and download your APK.",
            ctaLabel = "Try Again",
            ctaIcon = Icons.Rounded.Refresh
        )
        EmptyErrorStateKind.TOKEN_EXPIRED -> StatePreviewSpec(
            imageUrl = BuildBoxAssets.ILLUST_BUILD_FAILED,
            badgeIcon = Icons.Rounded.KeyOff,
            badgeLabel = "Session Expired",
            title = "GitHub token expired",
            description = "Your Personal Access Token is no longer valid. Reconnect your account to continue building.",
            ctaLabel = "Reconnect GitHub",
            ctaIcon = Icons.AutoMirrored.Rounded.Login
        )
    }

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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header + State Switcher
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "State Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(extended.surfaceLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EmptyErrorStateKind.entries.forEach { kind ->
                        val selected = activeKind == kind
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .clickable { activeKind = kind }
                                .testTag("state_tab_${kind.name}"),
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = kind.tabLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Active State Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier
                        .width(256.dp)
                        .aspectRatio(4f / 3f),
                    shape = RoundedCornerShape(20.dp),
                    color = extended.surfaceLow,
                    border = BorderStroke(1.dp, extended.outlineVariant)
                ) {
                    SubcomposeAsyncImage(
                        model = spec.imageUrl,
                        contentDescription = spec.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = spec.badgeIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = spec.badgeIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = spec.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = spec.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                PrimaryPillButton(
                    text = spec.ctaLabel,
                    leadingIcon = spec.ctaIcon,
                    onClick = {
                        when (activeKind) {
                            EmptyErrorStateKind.NO_PROJECTS -> onCreateFirstProject()
                            EmptyErrorStateKind.NO_INTERNET -> {
                                Toast.makeText(context, "Checking network connection...", Toast.LENGTH_SHORT).show()
                            }
                            EmptyErrorStateKind.TOKEN_EXPIRED -> onReconnectGitHub()
                        }
                    },
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 280.dp)
                        .testTag("state_cta_button")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
