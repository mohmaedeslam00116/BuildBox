package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import kotlin.math.roundToInt

class TourTargetRegistry {
    val targets = mutableStateMapOf<String, Rect>()
}

val LocalTourRegistry = compositionLocalOf<TourTargetRegistry?> { null }

fun Modifier.tourTarget(id: String): Modifier = composed {
    val registry = LocalTourRegistry.current
    this.onGloballyPositioned { coords ->
        if (registry != null && coords.isAttached) {
            registry.targets[id] = coords.boundsInRoot()
        }
    }
}

data class TourStep(
    val id: String,
    val targetKey: String,
    val tab: BottomTab,
    val badge: String,
    val title: String,
    val description: String
)

val buildBoxTourSteps: List<TourStep> = listOf(
    TourStep(
        id = "welcome",
        targetKey = "nav_tab_home",
        tab = BottomTab.HOME,
        badge = "1 من 11 · الرئيسية",
        title = "أهلاً بك في BuildBox!",
        description = "هذا التطبيق يحوّل هاتفك إلى مصنع تطبيقات ومواقع سحابي بدون كمبيوتر. سنأخذك الآن في جولة سريعة تشير لكل زر مهم وتشرح لك وظيفته ببساطة."
    ),
    TourStep(
        id = "home_zip",
        targetKey = "home_zip_btn",
        tab = BottomTab.HOME,
        badge = "2 من 11 · رفع المشروع",
        title = "أولاً: اختر ملف مشروعك (ZIP)",
        description = "اضغط على هذا الزر لاختيار ملف .zip الخاص بمشروعك من ذاكرة الهاتف (مثلاً كود أنشأته بالذكاء الاصطناعي). التطبيق سيفكّه ويرفعه إلى GitHub تلقائياً."
    ),
    TourStep(
        id = "home_build",
        targetKey = "home_build_btn",
        tab = BottomTab.HOME,
        badge = "3 من 11 · بدء البناء",
        title = "ثانياً: زر الإنشاء والبناء السحابي",
        description = "بعد اختيار الـ ZIP وكتابة اسم المشروع، اضغط هنا ليصنع التطبيق مستودعاً على GitHub ويشغّل البناء السحابي ويخرج لك ملف APK جاهزاً للتثبيت."
    ),
    TourStep(
        id = "projects_tab",
        targetKey = "nav_tab_projects",
        tab = BottomTab.PROJECTS,
        badge = "4 من 11 · المشاريع",
        title = "تبويب المشاريع (مستودعاتك)",
        description = "هنا تجد جميع مشاريعك على GitHub. عند فتح أي مشروع يمكنك تصفح ملفاته، أو تعديل الأكواد من الهاتف، أو رفع تحديث ZIP جديد."
    ),
    TourStep(
        id = "projects_code_only",
        targetKey = "nav_tab_projects",
        tab = BottomTab.PROJECTS,
        badge = "5 من 11 · رفع الكود فقط",
        title = "تعديل بسيط؟ استخدم «رفع الكود فقط»",
        description = "عند رفع تحديث ZIP داخل أي مشروع، ستجد زرّين: «رفع التحديث وتشغيل البناء» لصنع APK جديد، وزر «رفع الكود فقط» لحفظ التعديل على GitHub دون بناء تطبيق أو نشر Release بلا سبب."
    ),
    TourStep(
        id = "pages_picker",
        targetKey = "pages_file_picker",
        tab = BottomTab.PAGES,
        badge = "6 من 11 · المواقع",
        title = "تبويب المواقع (GitHub Pages)",
        description = "هل لديك موقع ويب (ملف HTML واحد أو أرشيف ZIP لموقع React/Vite)؟ اختره من هنا لنشره على رابط مجاني على الإنترنت."
    ),
    TourStep(
        id = "pages_deploy",
        targetKey = "pages_deploy_btn",
        tab = BottomTab.PAGES,
        badge = "7 من 11 · نشر الموقع",
        title = "زر نشر الموقع والرابط المباشر",
        description = "بعد اختيار ملف الموقع والمستودع، اضغط هنا. يُنشر موقعك على فرع gh-pages المعزول حتى لا يختلط ببناء تطبيق الأندرويد، ويظهر لك الرابط بالأسفل لفتحه أو نسخه."
    ),
    TourStep(
        id = "builds_tab",
        targetKey = "nav_tab_builds",
        tab = BottomTab.BUILDS,
        badge = "8 من 11 · سجل البناء",
        title = "تبويب البناء (تاريخ المحاولات)",
        description = "هنا تتابع كل محاولات بناء التطبيقات: الأخضر يعني «نجح» ويمكنك تثبيت الـ APK فوراً، والأحمر يعني «فشل» ويمكنك نسخ سجل الخطأ وإرساله للذكاء الاصطناعي ليصلحه لك."
    ),
    TourStep(
        id = "settings_keystore",
        targetKey = "settings_keystore_row",
        tab = BottomTab.SETTINGS,
        badge = "9 من 11 · التوقيع الموحّد",
        title = "مفتاح التوقيع الموحّد (مهم جداً!)",
        description = "اعتبره بطاقة هوية تطبيقك. BuildBox يحفظ لك مفتاحاً ثابتاً في مستودع خاص (buildbox-signing-key) حتى تثبت التحديثات الجديدة فوق القديمة دون خطأ «تعارض الحزمة»."
    ),
    TourStep(
        id = "settings_guide",
        targetKey = "settings_guide_row",
        tab = BottomTab.SETTINGS,
        badge = "10 من 11 · الإعدادات",
        title = "أنت جاهز الآن! (ويمكنك إعادة الجولة)",
        description = "إذا نسيت وظيفة أي قسم لاحقاً، اضغط هنا في أي وقت لإعادة هذه الجولة التفاعلية. كما سيتحقق التطبيق تلقائياً من تحديثات BuildBox ويرسل لك إشعاراً عند نزول أي نسخة جديدة."
    ),
    TourStep(
        id = "home_learn_more",
        targetKey = "home_learn_btn",
        tab = BottomTab.HOME,
        badge = "11 من 11 · الدليل الشامل",
        title = "للتفاصيل والتعلم أكثر اضغط هنا!",
        description = "هذا الزر الموجود دائماً في أعلى الرئيسية يفتح لك شاشة كاملة فيها بطاقات تشرح للمبتدئ كل شيء عن GitHub، والبناء السحابي، والتوقيع، والمواقع، والذكاء الاصطناعي. اضغط «فهمت، ابدأ الآن!» للانطلاق."
    )
)

@Composable
fun InAppTourOverlay(
    stepIndex: Int,
    totalSteps: Int,
    step: TourStep,
    registry: TourTargetRegistry,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val density = LocalDensity.current
    val targetRect = registry.targets[step.targetKey]

    val infiniteTransition = rememberInfiniteTransition(label = "tour_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tour_pulse_alpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(stepIndex) {
                detectTapGestures { /* block background touches during tour */ }
            }
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 8.dp.toPx() }
        val cornerPx = with(density) { 16.dp.toPx() }

        val paddedRect = targetRect?.let { r ->
            Rect(
                left = (r.left - padPx).coerceAtLeast(0f),
                top = (r.top - padPx).coerceAtLeast(0f),
                right = (r.right + padPx).coerceAtMost(screenWidthPx),
                bottom = (r.bottom + padPx).coerceAtMost(screenHeightPx)
            )
        }

        // Scrim + Spotlight Cutout + Pointer Arrow
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.80f))

            if (paddedRect != null && paddedRect.width > 4f && paddedRect.height > 4f) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(paddedRect.left, paddedRect.top),
                    size = Size(paddedRect.width, paddedRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )

                drawRoundRect(
                    color = BrandTeal.copy(alpha = pulseAlpha),
                    topLeft = Offset(paddedRect.left, paddedRect.top),
                    size = Size(paddedRect.width, paddedRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 3.dp.toPx())
                )

                // Draw pointer arrow from tooltip toward the target center
                val placeBelow = paddedRect.center.y < screenHeightPx * 0.48f
                val arrowCenterX = paddedRect.center.x.coerceIn(48.dp.toPx(), screenWidthPx - 48.dp.toPx())
                val arrowSize = 12.dp.toPx()
                val arrowPath = Path()
                if (placeBelow) {
                    val tipY = (paddedRect.bottom + 4.dp.toPx()).coerceAtMost(screenHeightPx - 20.dp.toPx())
                    arrowPath.moveTo(arrowCenterX, tipY)
                    arrowPath.lineTo(arrowCenterX - arrowSize, tipY + arrowSize)
                    arrowPath.lineTo(arrowCenterX + arrowSize, tipY + arrowSize)
                    arrowPath.close()
                } else {
                    val tipY = (paddedRect.top - 4.dp.toPx()).coerceAtLeast(20.dp.toPx())
                    arrowPath.moveTo(arrowCenterX, tipY)
                    arrowPath.lineTo(arrowCenterX - arrowSize, tipY - arrowSize)
                    arrowPath.lineTo(arrowCenterX + arrowSize, tipY - arrowSize)
                    arrowPath.close()
                }
                drawPath(arrowPath, color = extended.surfaceLow)
            }
        }

        // Position Tooltip Card smartly above or below the spotlight
        val cardAlignment: Alignment
        val cardOffsetY: Int
        if (paddedRect != null && paddedRect.width > 4f && paddedRect.height > 4f) {
            val placeBelow = paddedRect.center.y < screenHeightPx * 0.48f
            val arrowGapPx = with(density) { 15.dp.toPx() }
            if (placeBelow) {
                cardAlignment = Alignment.TopCenter
                cardOffsetY = (paddedRect.bottom + arrowGapPx).roundToInt().coerceAtMost((screenHeightPx * 0.60f).roundToInt())
            } else {
                cardAlignment = Alignment.BottomCenter
                val distFromBottom = (screenHeightPx - paddedRect.top + arrowGapPx).roundToInt()
                cardOffsetY = -distFromBottom.coerceAtMost((screenHeightPx * 0.65f).roundToInt())
            }
        } else {
            cardAlignment = Alignment.Center
            cardOffsetY = 0
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentAlignment = cardAlignment
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, cardOffsetY) },
                shape = RoundedCornerShape(22.dp),
                color = extended.surfaceLow,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BrandIndigo.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = BrandTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = step.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandTeal
                                )
                            }
                        }

                        TextButton(onClick = onSkip) {
                            Text(
                                text = "تخطي الجولة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = BrandTeal,
                        trackColor = extended.outlineVariant
                    )

                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = onPrev,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("السابق", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Button(
                            onClick = onNext,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (stepIndex < totalSteps - 1) "التالي" else "فهمت، ابدأ الآن!",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
