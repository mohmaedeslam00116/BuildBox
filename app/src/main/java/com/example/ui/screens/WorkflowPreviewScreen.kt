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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Commit
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning

@Composable
fun WorkflowPreviewScreen(
    autoGenerate: Boolean,
    yamlContent: String,
    onToggleAutoGenerate: (Boolean) -> Unit,
    onManualYamlChange: (String) -> Unit,
    onCommitAndBuild: () -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var isEditing by remember { mutableStateOf(!autoGenerate) }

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
                            text = "حفظ الـ Workflow وبدء البناء",
                            leadingIcon = Icons.Rounded.Commit,
                            onClick = onCommitAndBuild,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .testTag("commit_workflow_button")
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
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = CircleShape, color = extended.surfaceLow) {
                        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "معاينة ملف البناء (Workflow)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ".github/workflows/buildbox.yml",
                            style = CodeTypography.CodeSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Auto-generated Toggle Card
                    item {
                        BuildBoxCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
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
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "تم توليده تلقائياً",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "متزامن مع إعدادات البناء",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = autoGenerate,
                                    onCheckedChange = { checked ->
                                        onToggleAutoGenerate(checked)
                                        if (checked) isEditing = false
                                    }
                                )
                            }
                        }
                    }

                    // Dark Syntax-Highlighted YAML Card (always LTR for code)
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = extended.codeBg,
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEditing) "YAML · وضع التعديل" else "YAML · للعرض فقط",
                                        style = CodeTypography.CodeSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF1E293B),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                isEditing = !isEditing
                                                if (isEditing) onToggleAutoGenerate(false)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                tint = Color(0xFFF1F5F9),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isEditing) "تم" else "تعديل يدوي",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFF1F5F9)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color(0xFF1E293B))

                                androidx.compose.runtime.CompositionLocalProvider(
                                    LocalLayoutDirection provides LayoutDirection.Ltr
                                ) {
                                    if (isEditing) {
                                        BasicTextField(
                                            value = yamlContent,
                                            onValueChange = onManualYamlChange,
                                            textStyle = CodeTypography.CodeMedium.copy(color = extended.codeText),
                                            cursorBrush = SolidColor(BrandTeal),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                        )
                                    } else {
                                        Text(
                                            text = highlightYaml(yamlContent, extended.codeText),
                                            style = CodeTypography.CodeMedium,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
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

private fun highlightYaml(yaml: String, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        yaml.lines().forEachIndexed { index, line ->
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("name:") || trimmed.startsWith("on:") || trimmed.startsWith("jobs:") -> {
                    val colon = line.indexOf(':')
                    if (colon != -1) {
                        pushStyle(SpanStyle(color = BrandTeal))
                        append(line.substring(0, colon + 1))
                        pop()
                        pushStyle(SpanStyle(color = baseColor))
                        append(line.substring(colon + 1))
                        pop()
                    } else {
                        append(line)
                    }
                }
                trimmed.startsWith("- run:") || trimmed.startsWith("run:") -> {
                    val colon = line.indexOf(':')
                    pushStyle(SpanStyle(color = DarkPrimary))
                    append(line.substring(0, colon + 1))
                    pop()
                    pushStyle(SpanStyle(color = SemanticWarning))
                    append(line.substring(colon + 1))
                    pop()
                }
                line.contains(":") -> {
                    val colon = line.indexOf(':')
                    pushStyle(SpanStyle(color = DarkPrimary))
                    append(line.substring(0, colon + 1))
                    pop()
                    pushStyle(SpanStyle(color = SemanticSuccess))
                    append(line.substring(colon + 1))
                    pop()
                }
                else -> {
                    pushStyle(SpanStyle(color = baseColor))
                    append(line)
                    pop()
                }
            }
            if (index < yaml.lines().lastIndex) append("\n")
        }
    }
}
