package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FlutterDash
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BuildOutputType
import com.example.ui.WizardDraft
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.ProjectIconBadge
import com.example.ui.components.WizardStepHeader
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@Composable
fun BuildConfigurationScreen(
    draft: WizardDraft,
    onUpdateConfig: (
        appName: String?,
        packageName: String?,
        versionName: String?,
        versionCode: String?,
        buildType: BuildOutputType?,
        signApp: Boolean?,
        sdkVersion: String?,
        envVars: String?,
        iconKey: String?
    ) -> Unit,
    onOpenKeystoreManager: () -> Unit,
    onOpenYamlPreview: () -> Unit,
    onStartBuild: () -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var advancedExpanded by remember { mutableStateOf(false) }
    var showIconDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = extended.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenYamlPreview,
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, extended.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("open_yaml_button")
                        ) {
                            Text(
                                text = "YAML",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        PrimaryPillButton(
                            text = "بدء البناء",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            onClick = onStartBuild,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_build_button")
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
                .statusBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
            ) {
                WizardStepHeader(
                    step = 3,
                    title = "إعدادات البناء",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // App Identity Card
                    item {
                        BuildBoxCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .border(
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable { showIconDialog = true }
                                            .testTag("edit_app_icon_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            ProjectIconBadge(iconKey = draft.iconKey, size = 34.dp)
                                            Text(
                                                text = "تعديل",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "اسم التطبيق",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedTextField(
                                            value = draft.appName,
                                            onValueChange = { onUpdateConfig(it, null, null, null, null, null, null, null, null) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("app_name_input"),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedContainerColor = extended.surfaceLow,
                                                focusedContainerColor = extended.surfaceLow,
                                                unfocusedBorderColor = extended.outlineVariant
                                            )
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "معرف الحزمة (Package)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedTextField(
                                        value = draft.packageName,
                                        onValueChange = { onUpdateConfig(null, it, null, null, null, null, null, null, null) },
                                        singleLine = true,
                                        textStyle = CodeTypography.CodeMedium,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("package_name_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = extended.surfaceLow,
                                            focusedContainerColor = extended.surfaceLow,
                                            unfocusedBorderColor = extended.outlineVariant
                                        )
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "اسم الإصدار",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedTextField(
                                            value = draft.versionName,
                                            onValueChange = { onUpdateConfig(null, null, it, null, null, null, null, null, null) },
                                            singleLine = true,
                                            textStyle = CodeTypography.CodeMedium,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedContainerColor = extended.surfaceLow,
                                                focusedContainerColor = extended.surfaceLow,
                                                unfocusedBorderColor = extended.outlineVariant
                                            )
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "رقم الإصدار",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedTextField(
                                            value = draft.versionCode,
                                            onValueChange = { v ->
                                                onUpdateConfig(null, null, null, v.filter { it.isDigit() }, null, null, null, null, null)
                                            },
                                            singleLine = true,
                                            textStyle = CodeTypography.CodeMedium,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedContainerColor = extended.surfaceLow,
                                                focusedContainerColor = extended.surfaceLow,
                                                unfocusedBorderColor = extended.outlineVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Build Type Segmented Control
                    item {
                        BuildBoxCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "نوع البناء",
                                    style = MaterialTheme.typography.labelMedium,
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
                                    BuildOutputType.entries.forEach { type ->
                                        val selected = draft.buildType == type
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    onUpdateConfig(null, null, null, null, type, null, null, null, null)
                                                }
                                                .testTag("build_type_${type.name}"),
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shadowElevation = if (selected) 2.dp else 0.dp
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = type.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Signing Section
                    item {
                        BuildBoxCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "توقيع التطبيق",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "مطلوب لتثبيت حزم Release APK",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = draft.signApp,
                                        onCheckedChange = {
                                            onUpdateConfig(null, null, null, null, null, it, null, null, null)
                                        },
                                        modifier = Modifier.testTag("sign_app_switch")
                                    )
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenKeystoreManager)
                                        .testTag("change_keystore_row"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = extended.surfaceLow,
                                    border = BorderStroke(1.dp, extended.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = draft.keystoreName,
                                                style = CodeTypography.CodeMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "تغيير",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Advanced Collapsible Section
                    item {
                        BuildBoxCard(onClick = { advancedExpanded = !advancedExpanded }) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "خيارات متقدمة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = if (advancedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "تبديل الخيارات المتقدمة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(visible = advancedExpanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "إصدار SDK",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            OutlinedTextField(
                                                value = draft.sdkVersion,
                                                onValueChange = {
                                                    onUpdateConfig(null, null, null, null, null, null, it, null, null)
                                                },
                                                singleLine = true,
                                                textStyle = CodeTypography.CodeMedium,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedContainerColor = extended.surfaceLow,
                                                    focusedContainerColor = extended.surfaceLow,
                                                    unfocusedBorderColor = extended.outlineVariant
                                                )
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "متغيرات البيئة غير السرية (KEY=VALUE)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "لا تضع كلمات مرور أو مفاتيح API هنا؛ استخدم GitHub Secrets بصيغة ${"$"}{{ secrets.NAME }}.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            OutlinedTextField(
                                                value = draft.envVars,
                                                onValueChange = {
                                                    onUpdateConfig(null, null, null, null, null, null, null, it, null)
                                                },
                                                singleLine = true,
                                                textStyle = CodeTypography.CodeMedium,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedContainerColor = extended.surfaceLow,
                                                    focusedContainerColor = extended.surfaceLow,
                                                    unfocusedBorderColor = extended.outlineVariant
                                                )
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

    if (showIconDialog) {
        val iconOptions = listOf(
            "storefront" to "Storefront",
            "partly_cloudy_day" to "Weather",
            "checklist" to "Tasks",
            "flutter_dash" to "Flutter",
            "android" to "Android"
        )
        AlertDialog(
            onDismissRequest = { showIconDialog = false },
            title = { Text("اختر أيقونة التطبيق", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    iconOptions.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateConfig(null, null, null, null, null, null, null, null, key)
                                    showIconDialog = false
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProjectIconBadge(iconKey = key, size = 40.dp)
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconDialog = false }) { Text("إغلاق") }
            }
        )
    }
}
