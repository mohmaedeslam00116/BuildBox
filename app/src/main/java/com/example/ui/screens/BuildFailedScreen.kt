package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.local.BuildRunEntity
import com.example.data.model.BuildBoxAssets
import com.example.data.model.BuildLogAnalyzer
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.BuildBoxSearchField
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildFailedScreen(
    buildRun: BuildRunEntity?,
    onRetryBuild: (BuildRunEntity) -> Unit,
    onBack: () -> Unit,
    isRefreshingLogs: Boolean = false,
    onRefreshLogs: ((BuildRunEntity) -> Unit)? = null
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showFullLogs by remember { mutableStateOf(false) }
    var logErrorsOnly by remember { mutableStateOf(true) }
    var logSearchQuery by remember { mutableStateOf("") }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        for (target in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
            shakeOffset.animateTo(target, tween(45))
        }
    }

    val projectName = buildRun?.projectName ?: "BuildBox Project"
    val branch = buildRun?.branch ?: "main"
    val headline = buildRun?.errorHeadline ?: "فشل بناء التطبيق"
    val detail = buildRun?.errorDetail
        ?: "تعذّر إكمال خطوة البناء السحابي في مشروع $projectName."
    val suggestion = buildRun?.errorSuggestion

    val analysis = remember(projectName, branch, headline, detail, buildRun?.logsText) {
        BuildLogAnalyzer.analyze(
            projectName = projectName,
            branch = branch,
            headline = headline,
            detail = detail,
            rawLogs = buildRun?.logsText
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
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "فشل البناء",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Friendly Error Illustration
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .graphicsLayer { translationX = shakeOffset.value },
                        shape = RoundedCornerShape(24.dp),
                        color = extended.surfaceLow,
                        border = BorderStroke(0.75.dp, extended.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        SubcomposeAsyncImage(
                            model = BuildBoxAssets.ILLUST_BUILD_FAILED,
                            contentDescription = "توضيح خطأ البناء",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BugReport,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }
                        )
                    }
                }

                // Plain-Language Explanation
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Smart Extracted Error + Diagnostic Entries Card
                item {
                    AnimatedEntrance(delayMillis = 120) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = extended.surfaceLow,
                            border = BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = analysis.categoryTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Text(
                                    text = suggestion?.takeIf { it.isNotBlank() && analysis.hasFullRemoteLogs.not() }
                                        ?: analysis.arabicTip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (!analysis.failedTaskName.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "Task: ${analysis.failedTaskName}",
                                                style = CodeTypography.CodeSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (analysis.errorEntries.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        analysis.errorEntries.take(5).forEach { entry ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = extended.codeBg,
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    extended.outlineVariant.copy(alpha = 0.45f)
                                                )
                                            ) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        if (!entry.filePath.isNullOrBlank()) {
                                                            val loc = if (entry.lineNumber != null) {
                                                                "${entry.filePath}:${entry.lineNumber}"
                                                            } else {
                                                                entry.filePath
                                                            }
                                                            Text(
                                                                text = loc,
                                                                style = CodeTypography.CodeSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Text(
                                                            text = entry.summary,
                                                            style = CodeTypography.CodeSmall,
                                                            color = Color(0xFFFCA5A5)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = extended.codeBg
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = analysis.extractedSnippet,
                                                style = CodeTypography.CodeSmall,
                                                color = Color(0xFFFCA5A5),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 170.dp)
                                                    .verticalScroll(rememberScrollState())
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(12.dp)
                                            )
                                        }
                                    }
                                }

                                if (buildRun?.githubRunId != null && onRefreshLogs != null) {
                                    OutlinedButton(
                                        onClick = { onRefreshLogs(buildRun) },
                                        enabled = !isRefreshingLogs,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(0.75.dp, extended.outlineVariant.copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isRefreshingLogs) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isRefreshingLogs) {
                                                "جاري جلب سجل GitHub..."
                                            } else if (analysis.hasFullRemoteLogs) {
                                                "تحديث السجل من GitHub"
                                            } else {
                                                "جلب السجل الكامل من GitHub"
                                            },
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(analysis.aiPromptPayload))
                                        Toast.makeText(
                                            context,
                                            "تم نسخ ملخص الخطأ جاهزاً للذكاء الاصطناعي",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "نسخ ملخص الخطأ للذكاء الاصطناعي",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryPillButton(
                            text = "إعادة المحاولة",
                            leadingIcon = Icons.Rounded.Replay,
                            onClick = { buildRun?.let(onRetryBuild) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("retry_build_button")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showFullLogs = true },
                                shape = RoundedCornerShape(28.dp),
                                border = BorderStroke(0.75.dp, extended.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("عرض السجل الكامل", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString("$headline\n$detail\n\n${buildRun?.logsText.orEmpty()}"))
                                    Toast.makeText(context, "تم نسخ السجل الكامل", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(28.dp),
                                border = BorderStroke(0.75.dp, extended.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ السجل", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullLogs) {
        val filteredLogs = remember(buildRun?.logsText, logErrorsOnly, logSearchQuery) {
            BuildLogAnalyzer.filterLogLines(
                rawLogs = buildRun?.logsText,
                errorsOnly = logErrorsOnly,
                query = logSearchQuery
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showFullLogs = false },
            containerColor = extended.surfaceLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سجل البناء الكامل", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = {
                            val toCopy = filteredLogs.ifBlank { buildRun?.logsText.orEmpty() }
                            clipboard.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, "تم نسخ السجل المعروض", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ السجل")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = logErrorsOnly,
                        onClick = { logErrorsOnly = true },
                        label = { Text("الأخطاء فقط") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    FilterChip(
                        selected = !logErrorsOnly,
                        onClick = { logErrorsOnly = false },
                        label = { Text("كل السطور") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                BuildBoxSearchField(
                    value = logSearchQuery,
                    onValueChange = { logSearchQuery = it },
                    placeholder = "ابحث في السجل (مثل: Gradle, Unresolved)...",
                    searchContentDescription = "بحث في السجل",
                    clearContentDescription = "مسح البحث",
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.codeBg,
                    border = BorderStroke(0.75.dp, extended.outlineVariant.copy(alpha = 0.5f))
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = filteredLogs.ifBlank {
                                if (logErrorsOnly && !buildRun?.logsText.isNullOrBlank()) {
                                    "لا توجد أسطر خطأ مطابقة. بدّل إلى \"كل السطور\" لعرض السجل الكامل."
                                } else {
                                    "لا توجد مخرجات سجل مسجّلة."
                                }
                            },
                            style = CodeTypography.CodeSmall,
                            color = Color(0xFFE8EAED),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
