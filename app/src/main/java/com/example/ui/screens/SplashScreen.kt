package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.BuildBoxIndeterminateBar
import com.example.ui.theme.BrandTeal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class SplashSpark(
    val xFraction: Float,
    val speed: Float,
    val phaseOffset: Float,
    val radiusDp: Float,
    val isTeal: Boolean,
    val swayAmplitude: Float
)

@Composable
fun SplashScreen(
    hasCompletedOnboarding: Boolean?,
    isAuthenticated: Boolean?,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToConnect: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val density = LocalDensity.current.density

    // Entrance animations (3D drop-in + shockwave pulse)
    val logoScale = remember { Animatable(0.56f) }
    val logoAlpha = remember { Animatable(0f) }
    val enterRotX = remember { Animatable(22f) }
    val enterRotY = remember { Animatable(-24f) }
    val shockwave = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            logoAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            enterRotX.animateTo(0f, tween(780, easing = FastOutSlowInEasing))
        }
        launch {
            enterRotY.animateTo(0f, tween(820, easing = FastOutSlowInEasing))
        }
        launch {
            shockwave.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(hasCompletedOnboarding, isAuthenticated) {
        if (hasCompletedOnboarding != null && isAuthenticated != null) {
            delay(1800L)
            when {
                !hasCompletedOnboarding -> onNavigateToOnboarding()
                !isAuthenticated -> onNavigateToConnect()
                else -> onNavigateToHome()
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_motion")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val counterOrbitAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_orbit_angle"
    )
    val floatY by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val idleTiltY by infiniteTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_tilt_y"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, delayMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val particleClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_clock"
    )

    val sparks = remember {
        listOf(
            SplashSpark(0.32f, 1.0f, 0.05f, 3.0f, false, 14f),
            SplashSpark(0.45f, 1.3f, 0.22f, 2.4f, true, 10f),
            SplashSpark(0.58f, 0.9f, 0.41f, 3.4f, false, 16f),
            SplashSpark(0.67f, 1.2f, 0.63f, 2.2f, true, 12f),
            SplashSpark(0.38f, 1.4f, 0.78f, 2.8f, false, 11f),
            SplashSpark(0.52f, 1.1f, 0.90f, 3.2f, true, 15f),
            SplashSpark(0.27f, 1.15f, 0.33f, 2.0f, false, 9f),
            SplashSpark(0.73f, 0.95f, 0.52f, 2.6f, true, 13f),
            SplashSpark(0.49f, 1.25f, 0.14f, 2.2f, false, 8f),
            SplashSpark(0.62f, 1.05f, 0.84f, 2.9f, true, 12f)
        )
    }

    val violetGlow = Color(0xFF6D28D9)
    val indigoAccent = Color(0xFF8B5CF6)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .safeDrawingPadding()
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Ambient pulsing violet glow, entrance shockwave, and rising energy sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.41f)
            val glowRadius = size.minDimension * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        violetGlow.copy(alpha = glowPulse),
                        indigoAccent.copy(alpha = glowPulse * 0.38f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                center = center,
                radius = glowRadius
            )

            // Entrance shockwave ring
            val wave = shockwave.value
            if (wave in 0.01f..0.99f) {
                val waveRadius = size.minDimension * (0.18f + wave * 0.42f)
                drawCircle(
                    color = indigoAccent.copy(alpha = (1f - wave) * 0.55f),
                    radius = waveRadius,
                    center = center,
                    style = Stroke(width = (3.5f * (1f - wave) + 1f).dp.toPx())
                )
            }

            // Rising glowing sparks emerging from the BuildBox
            val baseBottom = center.y + 40.dp.toPx()
            val travelHeight = 220.dp.toPx()
            sparks.forEach { spark ->
                val t = (particleClock * spark.speed + spark.phaseOffset) % 1f
                val py = baseBottom - t * travelHeight
                val sway = sin(t * 2f * PI.toFloat()) * spark.swayAmplitude.dp.toPx()
                val px = size.width * spark.xFraction + sway
                val alpha = when {
                    t < 0.18f -> t / 0.18f
                    t > 0.72f -> (1f - t) / 0.28f
                    else -> 1f
                }.coerceIn(0f, 1f) * 0.82f
                val sparkColor = if (spark.isTeal) BrandTeal else indigoAccent
                drawCircle(
                    color = sparkColor.copy(alpha = alpha),
                    radius = spark.radiusDp.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(252.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .graphicsLayer {
                            translationY = floatY
                            rotationX = enterRotX.value
                            rotationY = enterRotY.value + idleTiltY
                            cameraDistance = 14f * density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Counter-rotating dual orbital arcs
                    Canvas(modifier = Modifier.size(252.dp)) {
                        val stroke = 2.2.dp.toPx()
                        drawCircle(
                            color = indigoAccent.copy(alpha = 0.14f),
                            radius = size.minDimension * 0.47f,
                            style = Stroke(width = stroke)
                        )
                        drawArc(
                            color = indigoAccent.copy(alpha = 0.75f),
                            startAngle = orbitAngle,
                            sweepAngle = 76f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.03f, size.height * 0.03f),
                            size = Size(size.width * 0.94f, size.height * 0.94f),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = BrandTeal.copy(alpha = 0.62f),
                            startAngle = counterOrbitAngle,
                            sweepAngle = 54f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.07f, size.height * 0.07f),
                            size = Size(size.width * 0.86f, size.height * 0.86f),
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Hero 3D Logo with diagonal specular shimmer sweep
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .clip(RoundedCornerShape(44.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_buildbox_icon_fg),
                            contentDescription = "BuildBox",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val startX = size.width * shimmerProgress
                            val band = size.width * 0.32f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.16f),
                                        indigoAccent.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - band, 0f),
                                    end = Offset(startX + band, size.height)
                                )
                            )
                        }
                    }
                }

                AnimatedEntrance(delayMillis = 180) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BuildBox",
                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "ابنِ تطبيقات أندرويد من هاتفك عبر GitHub Actions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB8B4CC),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 290.dp)
                        )
                    }
                }
            }

            AnimatedEntrance(delayMillis = 300) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BuildBoxIndeterminateBar(modifier = Modifier.width(184.dp))
                    Text(
                        text = "جاري تجهيز بيئة البناء...",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF948FA8)
                    )
                }
            }
        }
    }
}
