package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberShimmerBrush(): Brush {
    val extended = BuildBoxTheme.extended
    val baseColor = extended.surfaceContainer
    val highlightColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateAnim by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    return Brush.linearGradient(
        colors = listOf(
            baseColor,
            baseColor.copy(alpha = 0.65f).let { highlightColor },
            baseColor
        ),
        start = Offset(translateAnim, 0f),
        end = Offset(translateAnim + 420f, 220f)
    )
}

@Composable
fun BuildBoxShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    brush: Brush = rememberShimmerBrush()
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun RepoListSkeletonLoader(
    count: Int = 5,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            BuildBoxCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BuildBoxShimmerBox(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            brush = brush
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BuildBoxShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.58f)
                                    .height(14.dp),
                                brush = brush
                            )
                            BuildBoxShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.38f)
                                    .height(10.dp),
                                brush = brush
                            )
                        }
                    }
                    BuildBoxShimmerBox(
                        modifier = Modifier
                            .width(56.dp)
                            .height(24.dp),
                        shape = CircleShape,
                        brush = brush
                    )
                }
            }
        }
    }
}

@Composable
fun FileTreeSkeletonLoader(
    count: Int = 6,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val widths = remember { listOf(0.65f, 0.48f, 0.74f, 0.55f, 0.80f, 0.42f) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) { index ->
            BuildBoxCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BuildBoxShimmerBox(
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        brush = brush
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BuildBoxShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(widths[index % widths.size])
                                .height(13.dp),
                            brush = brush
                        )
                        BuildBoxShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.28f)
                                .height(9.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CodeEditorSkeletonLoader(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    val lineWidths = remember {
        listOf(0.45f, 0.78f, 0.62f, 0.88f, 0.35f, 0.72f, 0.91f, 0.54f, 0.68f, 0.40f, 0.83f, 0.58f)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BuildBoxTheme.extended.surfaceLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            lineWidths.forEach { w ->
                BuildBoxShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(w)
                        .height(12.dp),
                    shape = RoundedCornerShape(6.dp),
                    brush = brush
                )
            }
        }
    }
}

@Composable
fun BuildBoxOrbitalLoader(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = BrandTeal,
    label: String? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbital_loader")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_angle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_angle"
    )
    val dotScale by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeOuter = this.size.minDimension * 0.085f
            val strokeInner = this.size.minDimension * 0.07f
            val insetOuter = strokeOuter / 2f
            val insetInner = this.size.minDimension * 0.22f

            drawArc(
                color = primaryColor.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(insetOuter, insetOuter),
                size = Size(this.size.width - strokeOuter, this.size.height - strokeOuter),
                style = Stroke(width = strokeOuter)
            )
            drawArc(
                color = primaryColor,
                startAngle = outerAngle,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(insetOuter, insetOuter),
                size = Size(this.size.width - strokeOuter, this.size.height - strokeOuter),
                style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
            )

            drawArc(
                color = secondaryColor,
                startAngle = innerAngle,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(insetInner, insetInner),
                size = Size(this.size.width - insetInner * 2, this.size.height - insetInner * 2),
                style = Stroke(width = strokeInner, cap = StrokeCap.Round)
            )

            drawCircle(
                color = primaryColor,
                radius = (this.size.minDimension * 0.11f) * dotScale,
                center = Offset(this.size.width / 2f, this.size.height / 2f)
            )
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BuildBoxIndeterminateBar(
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    barColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = BrandTeal
) {
    val transition = rememberInfiniteTransition(label = "indeterminate_bar")
    val fraction by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bar_fraction"
    )

    Canvas(
        modifier = modifier
            .height(6.dp)
            .clip(CircleShape)
    ) {
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )
        val barWidth = size.width * 0.38f
        val startX = fraction * size.width
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(barColor.copy(alpha = 0.25f), barColor, accentColor),
                startX = startX,
                endX = startX + barWidth
            ),
            topLeft = Offset(startX, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )
    }
}

@Composable
fun AnimatedSuccessBurst(
    modifier: Modifier = Modifier,
    circleColor: Color,
    checkColor: Color,
    accentColor: Color = BrandTeal
) {
    val scaleAnim = remember { Animatable(0.45f) }
    val checkProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    LaunchedEffect(Unit) {
        delay(120L)
        checkProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(150L)
        burstProgress.animateTo(1f, animationSpec = tween(850, easing = FastOutSlowInEasing))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "success_halo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    Box(
        modifier = modifier.size(116.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(116.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f

            // Breathing outer aura
            drawCircle(
                color = checkColor.copy(alpha = 0.10f),
                radius = baseRadius * haloScale * 1.18f,
                center = center
            )

            // Expanding celebration ring
            val ringAlpha = (1f - burstProgress.value).coerceIn(0f, 1f) * 0.45f
            if (ringAlpha > 0.01f) {
                drawCircle(
                    color = checkColor.copy(alpha = ringAlpha),
                    radius = baseRadius + (size.minDimension * 0.22f * burstProgress.value),
                    center = center,
                    style = Stroke(width = 3.dp.toPx() * (1f - burstProgress.value * 0.6f))
                )
            }

            // Sparkle particles
            val particleCount = 8
            val particleAlpha = (1f - burstProgress.value).coerceIn(0f, 1f)
            if (particleAlpha > 0.02f) {
                for (i in 0 until particleCount) {
                    val angleRad = Math.toRadians((i * (360.0 / particleCount)) - 22.5)
                    val dist = baseRadius * 0.95f + (size.minDimension * 0.24f * burstProgress.value)
                    val px = center.x + (cos(angleRad) * dist).toFloat()
                    val py = center.y + (sin(angleRad) * dist).toFloat()
                    drawCircle(
                        color = (if (i % 2 == 0) checkColor else accentColor).copy(alpha = particleAlpha),
                        radius = (3.5.dp.toPx()) * (1f - burstProgress.value * 0.5f),
                        center = Offset(px, py)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(80.dp)
                .scale(scaleAnim.value)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(40.dp)) {
                val fullPath = Path().apply {
                    moveTo(size.width * 0.20f, size.height * 0.52f)
                    lineTo(size.width * 0.42f, size.height * 0.74f)
                    lineTo(size.width * 0.82f, size.height * 0.28f)
                }
                val measure = PathMeasure()
                measure.setPath(fullPath, false)
                val partialPath = Path()
                measure.getSegment(0f, measure.length * checkProgress.value, partialPath, true)
                drawPath(
                    path = partialPath,
                    color = checkColor,
                    style = Stroke(
                        width = 4.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
fun AnimatedGuideHeroIcon(
    icon: ImageVector,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.86f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "guide_icon_scale"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "guide_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    Box(
        modifier = modifier
            .size(92.dp)
            .scale(scale)
            .graphicsLayer { translationY = if (isActive) floatOffset else 0f },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(92.dp)) {
            drawCircle(
                color = primary.copy(alpha = ringAlpha * 0.55f),
                radius = size.minDimension / 2f,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = primary.copy(alpha = 0.14f),
                radius = size.minDimension * 0.40f
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(38.dp)
        )
    }
}

@Composable
fun AnimatedEntrance(
    delayMillis: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(340, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 8 }
    ) {
        content()
    }
}
