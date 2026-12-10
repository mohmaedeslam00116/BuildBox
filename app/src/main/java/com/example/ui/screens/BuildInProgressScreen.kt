package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.BuildRunEntity
import com.example.data.model.BuildStatus
import com.example.data.model.LogFilter
import com.example.ui.components.BuildBoxCard
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticWarning
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight

private val buildStepLabels = listOf(
    "في الانتظار" to "4s",
    "تجهيز بيئة البناء" to "18s",
    "تثبيت المكتبات" to "32s",
    "ترجمة الكود والبناء" to "48s",
    "توقيع الحزمة" to "14s",
    "رفع ملف APK" to "8s"
)

@Composable
fun BuildInProgressScreen(
    buildRun: BuildRunEntity?,
    onCancelBuild: (String) -> Unit,
    onBuildSucceeded: (BuildRunEntity) -> Unit,
    onBuildFailed: (BuildRunEntity) -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    var selectedLogFilter by remember { mutableStateOf(LogFilter.ALL) }

    LaunchedEffect(buildRun?.status) {
        if (buildRun != null) {
            when (buildRun.status) {
                BuildStatus.SUCCESS -> onBuildSucceeded(buildRun)
                BuildStatus.FAILED -> onBuildFailed(buildRun)
                else -> Unit
            }
        }
    }

    val run = buildRun
    val progressPct = run?.progressPercent ?: 67
    val animatedSweep by animateFloatAsState(
        targetValue = (progressPct / 100f) * 360f,
        animationSpec = tween(500),
        label = "ring_sweep"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "step_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )
    val animatedPct by animateIntAsState(
        targetValue = progressPct,
        animationSpec = tween(500),
        label = "animated_pct"
    )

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
                        OutlinedButton(
                            onClick = {
                                if (run != null) onCancelBuild(run.id)
                                onBack()
                            },
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .widthIn(max = 520.dp)
                                .testTag("cancel_build_button")
                        ) {
                            Text(
                                text = "إلغاء البناء",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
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
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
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
                                text = run?.projectName ?: "Weather Lite",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "المحاولة #${run?.runNumber ?: 412} · ${run?.branch ?: "main"} · ${run?.buildType?.label ?: "Release APK"}",
                                style = CodeTypography.CodeSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val elapsed = run?.elapsedSeconds ?: 102
                    val timerText = String.format(java.util.Locale.US, "%02d:%02d", elapsed / 60, elapsed % 60)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = timerText,
                            style = CodeTypography.CodeSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Progress Overview Card
                    item {
                        val trackColor = extended.surfaceContainer
                        val arcColor = MaterialTheme.colorScheme.primary
                        BuildBoxCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(104.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(104.dp)) {
                                        val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                        drawArc(
                                            color = trackColor,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        drawArc(
                                            color = arcColor,
                                            startAngle = -90f,
                                            sweepAngle = animatedSweep,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$animatedPct%",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "تقديري",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val stepName = buildStepLabels.getOrNull(run?.currentStepIndex ?: 3)?.first ?: "ترجمة الكود والبناء"
                                    Text(
                                        text = "$stepName...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "يعمل البناء السحابي على GitHub Actions — يمكنك متابعة استخدام التطبيق بأمان",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 6-Step Vertical Stepper
                    item {
                        val currentStep = run?.currentStepIndex ?: 3
                        BuildBoxCard {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                buildStepLabels.forEachIndexed { index, (title, durationHint) ->
                                    val isDone = index < currentStep
                                    val isActive = index == currentStep
                                    val isLast = index == buildStepLabels.lastIndex
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            when {
                                                isDone -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(extended.successBg),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Done",
                                                            tint = extended.onSuccessBg,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                                isActive -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Sync,
                                                            contentDescription = "Running",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier
                                                                .size(15.dp)
                                                                .rotate(spinAngle)
                                                        )
                                                    }
                                                }
                                                else -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(extended.surfaceContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.outline)
                                                        )
                                                    }
                                                }
                                            }
                                            if (!isLast) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .height(22.dp)
                                                        .background(
                                                            if (isDone) extended.semanticSuccess.copy(alpha = 0.65f)
                                                            else extended.outlineVariant
                                                        )
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(top = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = title,
                                                style = if (isActive) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isActive -> MaterialTheme.colorScheme.primary
                                                    isDone -> MaterialTheme.colorScheme.onSurface
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isDone || isActive) {
                                                Text(
                                                    text = durationHint,
                                                    style = CodeTypography.CodeSmall,
                                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Live Log Panel
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = extended.codeBg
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
                                        text = "سجلات البناء المباشرة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFE8EAED)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        LogFilter.entries.forEach { filter ->
                                            val selected = selectedLogFilter == filter
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF1F2024),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { selectedLogFilter = filter }
                                            ) {
                                                Text(
                                                    text = filter.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else Color(0xFF9AA0A6),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                val rawLines = (run?.logsText ?: "[01:12] > Task :app:compileReleaseKotlin").lines()
                                val filteredLines = when (selectedLogFilter) {
                                    LogFilter.ALL -> rawLines
                                    LogFilter.WARNINGS -> rawLines.filter { it.contains("WARN", ignoreCase = true) }
                                    LogFilter.ERRORS -> rawLines.filter { it.contains("ERR", ignoreCase = true) || it.contains("FAIL", ignoreCase = true) }
                                }.ifEmpty { listOf("لا توجد سجلات مطابقة لهذا الفلتر حالياً.") }

                                androidx.compose.runtime.CompositionLocalProvider(
                                    LocalLayoutDirection provides LayoutDirection.Ltr
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 180.dp)
                                            .verticalScroll(rememberScrollState())
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = buildAnnotatedString {
                                                filteredLines.forEachIndexed { i, line ->
                                                    val color = when {
                                                        line.contains("ERR", ignoreCase = true) -> SemanticDanger
                                                        line.contains("WARN", ignoreCase = true) -> SemanticWarning
                                                        line.contains("%") || line.contains("succeeded", true) -> BrandTeal
                                                        else -> extended.codeText
                                                    }
                                                    withStyle(SpanStyle(color = color)) {
                                                        append(line)
                                                    }
                                                    if (i < filteredLines.lastIndex) append("\n")
                                                }
                                            },
                                            style = CodeTypography.CodeSmall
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
