package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import kotlin.math.roundToInt

class TourTargetRegistry {
    val targets = mutableStateMapOf<String, Rect>()
    var activeTargetKey by mutableStateOf<String?>(null)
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
    val icon: ImageVector,
    val badge: String,
    val title: String,
    val highlightTag: String? = null,
    val description: String,
    val tipTitle: String,
    val tipBody: String
)

val buildBoxTourSteps: List<TourStep> = listOf(
    TourStep(
        id = "welcome",
        targetKey = "nav_tab_home",
        tab = BottomTab.HOME,
        icon = Icons.Rounded.RocketLaunch,
        badge = "1 / 12 · فكرة التطبيق",
        title = "مرحباً بك في BuildBox — مصنعك السحابي",
        description = "التطبيق لا يبني الكود على معالج هاتفك؛ بل يرفع مشروعك إلى حسابك في GitHub، وهناك تبنيه خوادم GitHub Actions السحابية وتُخرج لك ملف APK جاهزاً للتثبيت.",
        tipTitle = "ماذا تحتاج للبدء؟",
        tipBody = "ملف ZIP لمشروع أندرويد (Flutter أو Kotlin) أو موقع ويب، مع اتصال بالإنترنت فقط — بدون كمبيوتر أو Android Studio."
    ),
    TourStep(
        id = "home_ai_prompt",
        targetKey = "home_ai_prompt",
        tab = BottomTab.HOME,
        icon = Icons.Rounded.AutoAwesome,
        badge = "2 / 12 · خطوة ما قبل البناء",
        title = "برومبت الذكاء الاصطناعي الموحّد",
        highlightTag = ".github/workflows/build.yml",
        description = "إذا كنت تبرمج تطبيقك عبر ChatGPT أو Claude أو Gemini، افتح هذه البطاقة وانسخ البرومبت وأرسله للذكاء الاصطناعي قبل أن يبدأ بكتابة الكود.",
        tipTitle = "لماذا هذه الخطوة مهمة؟",
        tipBody = "البرومبت يُلزم الذكاء الاصطناعي بوضع الملفات في جذر الـ ZIP وإضافة ملف workflow جاهز حتى ينجح البناء السحابي من أول محاولة."
    ),
    TourStep(
        id = "home_zip",
        targetKey = "home_zip_btn",
        tab = BottomTab.HOME,
        icon = Icons.Rounded.FolderZip,
        badge = "3 / 12 · فحص السورس",
        title = "اختيار وفحص ملف المشروع (ZIP)",
        description = "اضغط هنا لاختيار أرشيف .zip من هاتفك. يفحص BuildBox الملفات تلقائياً ويخبرك فوراً إن كان ملف البناء موجوداً أم لا.",
        tipTitle = "قاعدة جذر الـ ZIP:",
        tipBody = "تأكد أن ملفات مثل pubspec.yaml أو build.gradle تقع مباشرة عند فتح الـ ZIP، وليست مخبأة داخل مجلد فرعي إضافي."
    ),
    TourStep(
        id = "home_build_options",
        targetKey = "home_build_options",
        tab = BottomTab.HOME,
        icon = Icons.Rounded.Tune,
        badge = "4 / 12 · إعدادات البناء",
        title = "الفرق بين Debug و Release والخصوصية",
        description = "• Debug: نسخة تجريبية أسرع في البناء للاختبار.\n• Release: نسخة نهائية أخف وأسرع، وتُوقّع بمفتاحك الموحّد تلقائياً إذا كان المستودع «خاص» (Private).",
        tipTitle = "ميزة التحديثات التلقائية:",
        tipBody = "يمكنك تفعيل GitHub Releases لنشر كل APK ناجح تلقائياً، وتفعيل رفع رقم الإصدار (+0.0.1) قبل كل بناء."
    ),
    TourStep(
        id = "home_build",
        targetKey = "home_build_btn",
        tab = BottomTab.HOME,
        icon = Icons.Rounded.CloudUpload,
        badge = "5 / 12 · التشغيل السحابي",
        title = "زر الرفع وبدء البناء السحابي",
        description = "بعد اختيار الـ ZIP وكتابة اسم المستودع بالإنجليزية، اضغط «رفع». سينشئ التطبيق المستودع على GitHub ويرفع ملفاتك ويُشغّل البناء فوراً.",
        tipTitle = "الوقت المتوقع:",
        tipBody = "يستغرق البناء السحابي عادةً من دقيقتين إلى 5 دقائق. يمكنك إغلاق الشاشة وسيصلك إشعار فور جاهزية الـ APK."
    ),
    TourStep(
        id = "projects_search",
        targetKey = "projects_search_bar",
        tab = BottomTab.PROJECTS,
        icon = Icons.Rounded.Search,
        badge = "6 / 12 · مستودعاتك",
        title = "تبويب المشاريع والبحث السريع",
        description = "يعرض هذا التبويب كل مستودعاتك على GitHub. ابحث بالاسم أو اضغط على أي مشروع لتصفح ملفاته، تعديل الأكواد من الهاتف، أو تنزيل آخر APK.",
        tipTitle = "التحكم في الخصوصية:",
        tipBody = "من داخل صفحة أي مشروع يمكنك تحويل المستودع بين «عام» و«خاص» في أي وقت بضغطة واحدة."
    ),
    TourStep(
        id = "projects_code_only",
        targetKey = "projects_list_area",
        tab = BottomTab.PROJECTS,
        icon = Icons.Rounded.Code,
        badge = "7 / 12 · رفع الكود فقط",
        title = "متى تختار «رفع الكود فقط»؟",
        highlightTag = "commit: [skip ci]",
        description = "عند رفع تحديث ZIP داخل أي مشروع ستجد زرّين:\n1) «رفع التحديث وتشغيل البناء»: لصنع APK جديد.\n2) «رفع الكود فقط»: يحفظ الملفات على GitHub دون بناء APK أو نشر Release.",
        tipTitle = "متى يفيدك ذلك؟",
        tipBody = "استخدمه عند تعديل README أو النصوص أو حفظ نسخة احتياطية سريعة دون استهلاك دقائق GitHub Actions المجانية."
    ),
    TourStep(
        id = "pages_picker",
        targetKey = "pages_file_picker",
        tab = BottomTab.PAGES,
        icon = Icons.Rounded.Language,
        badge = "8 / 12 · استضافة المواقع",
        title = "نشر موقعك على GitHub Pages مجاناً",
        description = "اختر ملف index.html واحداً أو أرشيف ZIP لموقع React أو Vite أو HTML ثابت. يكتشف التطبيق نوع الموقع ويهيّئ البناء تلقائياً.",
        tipTitle = "شرط الحساب المجاني:",
        tipBody = "على خطة GitHub المجانية يجب أن يكون مستودع الموقع «عاماً» (Public) لكي يفتح الرابط للزوار."
    ),
    TourStep(
        id = "pages_deploy",
        targetKey = "pages_deploy_btn",
        tab = BottomTab.PAGES,
        icon = Icons.Rounded.Public,
        badge = "9 / 12 · فرع معزول",
        title = "عزل فرع gh-pages والرابط المباشر",
        highlightTag = "branch: gh-pages",
        description = "بعد الضغط على النشر، يرفع BuildBox موقعك إلى فرع gh-pages المعزول حتى لا يختلط بملفات بناء الأندرويد أو يظهر في سجل الـ APK.",
        tipTitle = "أين يظهر الرابط؟",
        tipBody = "يظهر رابط موقعك المباشر (username.github.io/repo) في بطاقة أسفل الزر لفتحه أو نسخه ومشاركته فوراً."
    ),
    TourStep(
        id = "builds_filter",
        targetKey = "builds_filter_row",
        tab = BottomTab.BUILDS,
        icon = Icons.Rounded.History,
        badge = "10 / 12 · سجل البناء",
        title = "متابعة البناء وحل الأخطاء بالذكاء الاصطناعي",
        description = "فلتر كل المحاولات حسب الحالة (ناجح / فشل / قيد التشغيل). المحاولة الخضراء جاهزة لتثبيت الـ APK، والحمراء تعرض لك تفاصيل الخطأ.",
        tipTitle = "كيف تصلح أي بناء فاشل؟",
        tipBody = "افتح المحاولة الفاشلة، اضغط «نسخ سجل الخطأ»، وأرسله للذكاء الاصطناعي مع طلب: «أصلح الخطأ وأعطني الملفات المعدّلة كاملة»."
    ),
    TourStep(
        id = "settings_keystore",
        targetKey = "settings_keystore_row",
        tab = BottomTab.SETTINGS,
        icon = Icons.Rounded.Key,
        badge = "11 / 12 · التوقيع الموحّد",
        title = "مفتاح التوقيع الموحّد (هوية تطبيقاتك)",
        highlightTag = "buildbox-signing-key · SIGNING_KEY_BASE64",
        description = "ينشئ BuildBox مفتاح توقيع ثابتاً ويحفظه في مستودع خاص باسم buildbox-signing-key، ثم يمرّره تلقائياً لمشاريعك الخاصة أثناء البناء.",
        tipTitle = "تنبيه مهم جداً:",
        tipBody = "لا تحذف مستودع buildbox-signing-key من حسابك؛ فبدونه لن يتمكن أندرويد من تثبيت التحديثات فوق النسخ القديمة من تطبيقك."
    ),
    TourStep(
        id = "home_learn_more",
        targetKey = "home_learn_btn",
        tab = BottomTab.HOME,
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        badge = "12 / 12 · الدليل الشامل",
        title = "للتفاصيل والتعلم أكثر اضغط هنا دائماً!",
        description = "هذا الزر الثابت في أعلى الرئيسية يفتح شاشة «مركز التعلم» التي تضم بطاقات تفاعلية تشرح GitHub، وGitHub Actions، والتوقيع، وأشهر الأخطاء وحلولها.",
        tipTitle = "إعادة الجولة في أي وقت:",
        tipBody = "يمكنك إعادة تشغيل هذه الجولة التفاعلية متى شئت من الإعدادات ← «دليل استخدام التطبيق» أو من داخل مركز التعلم."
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
    val rawTargetRect = registry.targets[step.targetKey]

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

    var cardHeightPx by remember { mutableIntStateOf(0) }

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
        val safeTopPx = with(density) { 44.dp.toPx() }
        val safeBottomPx = with(density) { 20.dp.toPx() }
        val arrowGapPx = with(density) { 14.dp.toPx() }

        val isTargetVisible = rawTargetRect != null &&
            rawTargetRect.width > 4f &&
            rawTargetRect.height > 4f &&
            rawTargetRect.bottom > 12f &&
            rawTargetRect.top < screenHeightPx - 12f &&
            rawTargetRect.right > 12f &&
            rawTargetRect.left < screenWidthPx - 12f

        val targetPadded = if (isTargetVisible && rawTargetRect != null) {
            Rect(
                left = (rawTargetRect.left - padPx).coerceAtLeast(4f),
                top = (rawTargetRect.top - padPx).coerceAtLeast(4f),
                right = (rawTargetRect.right + padPx).coerceAtMost(screenWidthPx - 4f),
                bottom = (rawTargetRect.bottom + padPx).coerceAtMost(screenHeightPx - 4f)
            )
        } else {
            null
        }

        val animLeft by animateFloatAsState(
            targetValue = targetPadded?.left ?: (screenWidthPx / 2f),
            animationSpec = tween(240),
            label = "spot_left"
        )
        val animTop by animateFloatAsState(
            targetValue = targetPadded?.top ?: (screenHeightPx / 2f),
            animationSpec = tween(240),
            label = "spot_top"
        )
        val animRight by animateFloatAsState(
            targetValue = targetPadded?.right ?: (screenWidthPx / 2f),
            animationSpec = tween(240),
            label = "spot_right"
        )
        val animBottom by animateFloatAsState(
            targetValue = targetPadded?.bottom ?: (screenHeightPx / 2f),
            animationSpec = tween(240),
            label = "spot_bottom"
        )

        val paddedRect = if (targetPadded != null && animRight - animLeft > 8f && animBottom - animTop > 8f) {
            Rect(animLeft, animTop, animRight, animBottom)
        } else {
            null
        }

        val spaceAbove = if (paddedRect != null) paddedRect.top - safeTopPx - arrowGapPx else 0f
        val spaceBelow = if (paddedRect != null) screenHeightPx - safeBottomPx - paddedRect.bottom - arrowGapPx else 0f

        val placeBelow = if (paddedRect == null) {
            true
        } else if (cardHeightPx > 0) {
            when {
                spaceBelow >= cardHeightPx -> true
                spaceAbove >= cardHeightPx -> false
                else -> spaceBelow >= spaceAbove
            }
        } else {
            paddedRect.center.y < screenHeightPx * 0.48f
        }

        val cardTopY: Float = if (paddedRect == null) {
            val h = if (cardHeightPx > 0) cardHeightPx.toFloat() else screenHeightPx * 0.45f
            ((screenHeightPx - h) / 2f).coerceIn(safeTopPx, (screenHeightPx - safeBottomPx - h).coerceAtLeast(safeTopPx))
        } else if (placeBelow) {
            val maxTop = (screenHeightPx - safeBottomPx - cardHeightPx).coerceAtLeast(safeTopPx)
            (paddedRect.bottom + arrowGapPx).coerceIn(safeTopPx, maxTop)
        } else {
            val h = if (cardHeightPx > 0) cardHeightPx.toFloat() else screenHeightPx * 0.45f
            val maxTop = (screenHeightPx - safeBottomPx - h).coerceAtLeast(safeTopPx)
            (paddedRect.top - arrowGapPx - h).coerceIn(safeTopPx, maxTop)
        }

        val cardBottomY = cardTopY + cardHeightPx

        // Scrim + Spotlight Cutout + Connected Pointer Arrow
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.80f))

            if (paddedRect != null) {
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

                val arrowHalfW = 11.dp.toPx()
                val arrowCenterX = paddedRect.center.x.coerceIn(48.dp.toPx(), screenWidthPx - 48.dp.toPx())

                if (placeBelow && cardTopY >= paddedRect.bottom + 4.dp.toPx()) {
                    val tipY = paddedRect.bottom + 3.dp.toPx()
                    val baseY = (cardTopY + 2.dp.toPx()).coerceAtMost(tipY + 20.dp.toPx())
                    val arrowPath = Path().apply {
                        moveTo(arrowCenterX, tipY)
                        lineTo(arrowCenterX - arrowHalfW, baseY)
                        lineTo(arrowCenterX + arrowHalfW, baseY)
                        close()
                    }
                    drawPath(arrowPath, color = extended.surfaceLow)
                } else if (!placeBelow && cardHeightPx > 0 && cardBottomY <= paddedRect.top - 4.dp.toPx()) {
                    val tipY = paddedRect.top - 3.dp.toPx()
                    val baseY = (cardBottomY - 2.dp.toPx()).coerceAtLeast(tipY - 20.dp.toPx())
                    val arrowPath = Path().apply {
                        moveTo(arrowCenterX, tipY)
                        lineTo(arrowCenterX - arrowHalfW, baseY)
                        lineTo(arrowCenterX + arrowHalfW, baseY)
                        close()
                    }
                    drawPath(arrowPath, color = extended.surfaceLow)
                }
            }
        }

        val maxCardHeightDp = (maxHeight - 72.dp).coerceAtLeast(240.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeightDp)
                    .offset { IntOffset(0, cardTopY.roundToInt()) }
                    .onSizeChanged { cardHeightPx = it.height },
                shape = RoundedCornerShape(22.dp),
                color = extended.surfaceLow,
                border = BorderStroke(1.dp, BrandTeal.copy(alpha = 0.42f)),
                tonalElevation = 8.dp,
                shadowElevation = 18.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top accent gradient strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(BrandIndigo, BrandTeal)
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Header row: icon + step badge + skip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BrandIndigo.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = step.icon,
                                        contentDescription = null,
                                        tint = BrandTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = BrandTeal.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = step.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandTeal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            TextButton(onClick = onSkip) {
                                Text(
                                    text = "تخطي",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Step progress bar + dots
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { (stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = BrandTeal,
                                trackColor = extended.outlineVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(totalSteps) { idx ->
                                    val active = idx == stepIndex
                                    val passed = idx < stepIndex
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 2.dp)
                                            .height(5.dp)
                                            .width(if (active) 16.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    active -> BrandTeal
                                                    passed -> BrandIndigo.copy(alpha = 0.7f)
                                                    else -> extended.outlineVariant
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (!step.highlightTag.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = step.highlightTag,
                                    style = CodeTypography.CodeSmall,
                                    color = BrandTeal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Practical Tip Callout Box
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandIndigo.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = BrandTeal,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(top = 1.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = step.tipTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = step.tipBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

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
                                        .height(44.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("السابق", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Button(
                                onClick = onNext,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(44.dp),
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
}
