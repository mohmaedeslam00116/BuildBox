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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.local.BuildRunEntity
import com.example.data.model.BuildBoxAssets
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

private data class ExtractedBuildError(
    val categoryTitle: String,
    val arabicTip: String,
    val extractedSnippet: String,
    val aiPromptPayload: String
)

private object BuildLogAnalyzer {
    private val timestampRegex = Regex("^\\d{4}-\\d{2}-\\d{2}T[0-9:.]+Z\\s*")
    private val errorKeywords = listOf(
        "##[error]",
        "FAILURE:",
        "* What went wrong:",
        "Execution failed for task",
        "Caused by:",
        "Unresolved reference",
        "Undefined name",
        "Could not resolve",
        "Could not find",
        "Exception:",
        "Error:",
        "ERROR:",
        "e: file://",
        "version solving failed",
        "Process completed with exit code"
    )

    fun analyze(
        projectName: String,
        branch: String,
        headline: String,
        detail: String,
        rawLogs: String?
    ): ExtractedBuildError {
        val cleanedLines = rawLogs
            .orEmpty()
            .lines()
            .map { it.replace(timestampRegex, "").trimEnd() }
            .filter { it.isNotBlank() }

        val selectedIndices = linkedSetOf<Int>()
        cleanedLines.forEachIndexed { idx, line ->
            if (errorKeywords.any { kw -> line.contains(kw, ignoreCase = true) }) {
                val start = (idx - 1).coerceAtLeast(0)
                val end = (idx + 3).coerceAtMost(cleanedLines.lastIndex)
                for (i in start..end) {
                    selectedIndices.add(i)
                }
            }
        }

        val extractedLines = if (selectedIndices.isNotEmpty()) {
            selectedIndices.sorted().take(36).map { cleanedLines[it] }
        } else if (cleanedLines.isNotEmpty()) {
            cleanedLines.takeLast(24)
        } else {
            listOf(headline, detail)
        }

        val snippet = extractedLines.joinToString("\n")
        val combinedLower = (snippet + "\n" + headline + "\n" + detail).lowercase()

        val (category, tip) = when {
            "unresolved reference" in combinedLower || "undefined name" in combinedLower || "e: file://" in combinedLower ->
                "خطأ برمجي في الكود أو الاستيراد (Import)" to
                    "يوجد اسم دالة أو متغير أو استيراد مفقود في أحد ملفات الكود. انسخ الملخص للذكاء الاصطناعي ليصحح الملف المتأثر فوراً."
            "could not resolve" in combinedLower || "could not find" in combinedLower || "version solving failed" in combinedLower ->
                "نقص مكتبة أو تعارض إصدارات" to
                    "تعذّر تنزيل إحدى المكتبات أو يوجد تعارض في الإصدارات داخل build.gradle أو pubspec.yaml."
            "unsupported class file major version" in combinedLower || "java_home" in combinedLower ->
                "تعارض إصدار Java مع Gradle" to
                    "إصدار Java في ملف الـ workflow لا يتوافق مع إصدار Gradle أو Android Gradle Plugin."
            "signing" in combinedLower || "keystore" in combinedLower ->
                "خطأ في مفتاح التوقيع (Keystore)" to
                    "تأكد من إعداد مفتاح التوقيع الموحّد في الإعدادات ومن صلاحية سر SIGNING_KEY_BASE64 للمشروع."
            "compilesdk" in combinedLower || "minsdk" in combinedLower || "ndk" in combinedLower ->
                "تعارض إصدار Android SDK" to
                    "إحدى المكتبات تتطلب رفع compileSdk أو minSdk أو تحديد إصدار NDK متوافق."
            "outofmemoryerror" in combinedLower || "metaspace" in combinedLower ->
                "نفاد ذاكرة البناء (Gradle Memory)" to
                    "زِد ذاكرة Gradle في gradle.properties باستخدام org.gradle.jvmargs=-Xmx2048m."
            else ->
                "ملخص سبب الفشل المستخرج من السجل" to
                    "تم استخلاص أهم سطور الخطأ لتوفير الوقت. انسخها وأرسلها للذكاء الاصطناعي لإصلاح المشكلة مباشرة."
        }

        val aiPayload = buildString {
            appendLine("أصلح خطأ البناء التالي في مشروع \"$projectName\" (الفرع: $branch)، وأرسل لي الملفات المعدّلة كاملة بدون اختصارات:")
            appendLine()
            appendLine("سبب الفشل الرئيسي: $headline")
            if (detail.isNotBlank()) {
                appendLine("التفاصيل: $detail")
            }
            appendLine()
            appendLine("سطور الخطأ المستخرجة من GitHub Actions:")
            appendLine("```")
            appendLine(snippet)
            appendLine("```")
        }.trim()

        return ExtractedBuildError(
            categoryTitle = category,
            arabicTip = tip,
            extractedSnippet = snippet,
            aiPromptPayload = aiPayload
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildFailedScreen(
    buildRun: BuildRunEntity?,
    onRetryBuild: (BuildRunEntity) -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showFullLogs by remember { mutableStateOf(false) }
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
                        shape = RoundedCornerShape(20.dp),
                        color = extended.surfaceLow,
                        border = BorderStroke(1.dp, extended.outlineVariant)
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

                // Smart Extracted Error + AI Fix Card
                item {
                    AnimatedEntrance(delayMillis = 120) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                            border = BorderStroke(1.dp, BrandTeal.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = BrandTeal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = analysis.categoryTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = suggestion?.takeIf { it.isNotBlank() } ?: analysis.arabicTip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = extended.codeBg
                                ) {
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
                                border = BorderStroke(1.dp, extended.outlineVariant),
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
                                border = BorderStroke(1.dp, extended.outlineVariant),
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
        ModalBottomSheet(onDismissRequest = { showFullLogs = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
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
                            clipboard.setText(AnnotatedString(buildRun?.logsText ?: ""))
                            Toast.makeText(context, "تم نسخ السجل الكامل", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ السجل")
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.codeBg
                ) {
                    Text(
                        text = buildRun?.logsText ?: "لا توجد مخرجات سجل مسجّلة.",
                        style = CodeTypography.CodeSmall,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
