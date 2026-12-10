package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.GitHubUserProfile
import com.example.ui.BuildBoxStrings
import com.example.ui.SelfUpdateUiState
import com.example.ui.components.BottomTab
import com.example.ui.components.BuildBoxBottomBar
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxScreenHeader
import com.example.ui.components.BuildBoxTonalIcon
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Storage
import com.example.ui.components.LocalTourRegistry
import com.example.ui.components.tourTarget
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    userProfile: GitHubUserProfile?,
    themeMode: ThemeMode,
    isArabicRtl: Boolean,
    notifyFinished: Boolean,
    notifyFailed: Boolean,
    storageUsedLabel: String,
    selfUpdateState: SelfUpdateUiState = SelfUpdateUiState(),
    onCheckSelfUpdate: (String) -> Unit = {},
    onInstallSelfUpdate: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    strings: BuildBoxStrings,
    onNavigateTab: (BottomTab) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetArabicRtl: (Boolean) -> Unit,
    onSetNotifyFinished: (Boolean) -> Unit,
    onSetNotifyFailed: (Boolean) -> Unit,
    onOpenKeystoreManager: () -> Unit,
    onOpenAboutStates: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onDisconnect: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    val tourRegistry = LocalTourRegistry.current

    androidx.compose.runtime.LaunchedEffect(tourRegistry?.activeTargetKey) {
        when (tourRegistry?.activeTargetKey) {
            "settings_keystore_row", "settings_guide_row" -> listState.animateScrollToItem(6)
        }
    }

    fun checkInstallPerm(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.packageManager.canRequestPackageInstalls() else true

    fun checkNotifPerm(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

    var confirmDisconnect by remember { mutableStateOf(false) }
    var hasInstallPerm by remember { mutableStateOf(checkInstallPerm()) }
    var hasNotifPerm by remember { mutableStateOf(checkNotifPerm()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasInstallPerm = checkInstallPerm()
                hasNotifPerm = checkNotifPerm()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }
    val displayName = userProfile?.name ?: "مستخدم GitHub"
    val handle = userProfile?.login ?: "tariq-dev"
    val connectionBadge = if (userProfile?.isDemo == true) "تجريبي" else "متصل"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BuildBoxBottomBar(
                selectedTab = BottomTab.SETTINGS,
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    BuildBoxScreenHeader(
                        title = strings.settingsTitle,
                        subtitle = if (strings.isArabic) "المظهر، التنبيهات، ومفاتيح التوقيع" else "Appearance, Notifications & Signing"
                    )
                }

                // Sleek Tonal GitHub Profile Strip
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extended.surfaceLow,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    SubcomposeAsyncImage(
                                        model = userProfile?.avatarUrl,
                                        contentDescription = "$displayName GitHub avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        error = {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@$handle · $connectionBadge",
                                        style = CodeTypography.CodeSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable { confirmDisconnect = true }
                                    .testTag("disconnect_github_button")
                            ) {
                                Text(
                                    text = strings.disconnect,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Appearance & Language
                item {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.appearance,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(extended.surfaceLow)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val modes = listOf(
                                        ThemeMode.LIGHT to strings.light,
                                        ThemeMode.DARK to strings.dark,
                                        ThemeMode.SYSTEM to strings.system
                                    )
                                    modes.forEach { (mode, label) ->
                                        val selected = themeMode == mode
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .clip(CircleShape)
                                                .clickable { onSetThemeMode(mode) }
                                                .testTag("theme_${mode.name}"),
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.6f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.language,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "يدعم العربية (RTL) والإنجليزية",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LanguageChip(
                                        label = "English",
                                        selected = !isArabicRtl,
                                        onClick = { onSetArabicRtl(false) },
                                        modifier = Modifier.testTag("lang_en")
                                    )
                                    LanguageChip(
                                        label = "العربية",
                                        selected = isArabicRtl,
                                        onClick = { onSetArabicRtl(true) },
                                        modifier = Modifier.testTag("lang_ar")
                                    )
                                }
                            }
                        }
                    }
                }

                // Permissions & App Installation
                item {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "الصلاحيات وتثبيت التطبيقات",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تثبيت التطبيقات (مصادر غير معروفة)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (hasInstallPerm) "مفعّلة وجاهزة" else "مطلوبة لتثبيت ملفات APK",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasInstallPerm) extended.semanticSuccess else extended.semanticWarning
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            val intent = Intent(
                                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                Uri.parse("package:${context.packageName}")
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            runCatching { context.startActivity(intent) }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (hasInstallPerm) "الإعدادات" else "تفعيل")
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "إشعارات حالة البناء",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (hasNotifPerm) "مفعّلة" else "غير مفعّلة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (hasNotifPerm) extended.semanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!hasNotifPerm) {
                                        FilledTonalButton(
                                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("سماح")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Notifications
                item {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.notifications,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.buildFinished,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = notifyFinished,
                                    onCheckedChange = onSetNotifyFinished
                                )
                            }
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.buildFailed,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = notifyFailed,
                                    onCheckedChange = onSetNotifyFailed
                                )
                            }
                        }
                    }
                }

                // BuildBox Self-Update via GitHub Releases
                item {
                    var updateRepo by remember(selfUpdateState.repoFullName) {
                        mutableStateOf(selfUpdateState.repoFullName)
                    }
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "تحديثات BuildBox (GitHub Releases)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "الإصدار الحالي: v${com.example.BuildConfig.VERSION_NAME} (${com.example.BuildConfig.VERSION_CODE})",
                                style = CodeTypography.CodeSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = updateRepo,
                                onValueChange = { updateRepo = it },
                                label = { Text("مستودع التطبيق (owner/repo)") },
                                singleLine = true,
                                textStyle = CodeTypography.CodeSmall,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = onOpenWhatsNew,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("ما الجديد في هذا الإصدار؟")
                            }
                            FilledTonalButton(
                                onClick = { onCheckSelfUpdate(updateRepo) },
                                enabled = !selfUpdateState.isChecking && updateRepo.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (selfUpdateState.isChecking) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جاري التحقق من الإصدارات...")
                                } else {
                                    Text("التحقق من وجود تحديث")
                                }
                            }
                            val info = selfUpdateState.updateInfo
                            if (info != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (info.isNewerAvailable) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (info.isNewerAvailable) {
                                                "يتوفر إصدار جديد: ${info.latestTag}"
                                            } else {
                                                "أنت على أحدث إصدار (${info.latestTag})"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (info.isNewerAvailable) MaterialTheme.colorScheme.onPrimaryContainer else extended.semanticSuccess
                                        )
                                        Text(
                                            text = "${info.assetName} · ${info.releaseNotes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Button(
                                            onClick = onInstallSelfUpdate,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("تنزيل وتثبيت ${info.latestTag}")
                                        }
                                    }
                                }
                            }
                            if (selfUpdateState.error != null) {
                                Text(
                                    text = selfUpdateState.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Storage, About & Keystore
                item {
                    BuildBoxCard {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clickable(onClick = onOpenKeystoreManager)
                                    .padding(horizontal = 14.dp)
                                    .testTag("settings_keystore_row")
                                    .tourTarget("settings_keystore_row"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BuildBoxTonalIcon(icon = Icons.Rounded.Key, size = 34.dp, iconSize = 18.dp)
                                    Text(
                                        text = strings.keystoreManager,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BuildBoxTonalIcon(
                                        icon = Icons.Rounded.Storage,
                                        containerColor = extended.surfaceLow,
                                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 34.dp,
                                        iconSize = 18.dp
                                    )
                                    Text(
                                        text = strings.storageAndCache,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = storageUsedLabel,
                                    style = CodeTypography.CodeSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clickable(onClick = onOpenGuide)
                                    .tourTarget("settings_guide_row")
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BuildBoxTonalIcon(
                                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        size = 34.dp,
                                        iconSize = 18.dp
                                    )
                                    Text(
                                        text = "دليل استخدام التطبيق",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clickable(onClick = onOpenAboutStates)
                                    .padding(horizontal = 14.dp)
                                    .testTag("settings_about_row"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BuildBoxTonalIcon(
                                        icon = Icons.Rounded.Info,
                                        containerColor = extended.surfaceLow,
                                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 34.dp,
                                        iconSize = 18.dp
                                    )
                                    Text(
                                        text = strings.aboutAndHelp,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "v${com.example.BuildConfig.VERSION_NAME} (${com.example.BuildConfig.VERSION_CODE})",
                                    style = CodeTypography.CodeSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(strings.disconnectConfirmTitle) },
            text = { Text(strings.disconnectConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDisconnect = false
                        onDisconnect()
                    }
                ) {
                    Text(strings.disconnect)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = BuildBoxTheme.extended
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else extended.surfaceContainer,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
