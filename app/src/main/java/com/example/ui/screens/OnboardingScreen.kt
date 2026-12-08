package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxLogoMark
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BuildBoxTheme
import kotlinx.coroutines.launch

private data class GuidePage(
    val stepLabel: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val points: List<String>
)

private val guidePages = listOf(
    GuidePage(
        stepLabel = "دليل الاستخدام · 1 من 5",
        title = "مرحباً بك في BuildBox",
        subtitle = "حوّل مشاريعك إلى تطبيقات أندرويد جاهزة للتثبيت مباشرةً من هاتفك عبر GitHub Actions بدون حاسوب.",
        icon = Icons.Rounded.RocketLaunch,
        points = listOf(
            "يدعم مشاريع الذكاء الاصطناعي (Android / Flutter / غيرها) طالما يحتوي ملف ZIP على مجلد .github/workflows.",
            "كل عمليات البناء تتم مجاناً على خوادم GitHub السحابية لحسابك.",
            "واجهة عربية مبسطة تدعم التوقيع الموحّد وإدارة الملفات والتحديثات."
        )
    ),
    GuidePage(
        stepLabel = "دليل الاستخدام · 2 من 5",
        title = "ربط GitHub وبرومبت الذكاء الاصطناعي",
        subtitle = "ابدأ بتسجيل الدخول بحساب GitHub، ثم انسخ البرومبت الجاهز إذا كنت تصمم تطبيقاً بالذكاء الاصطناعي.",
        icon = Icons.Rounded.AutoAwesome,
        points = listOf(
            "اضغط «تسجيل الدخول عبر GitHub» لمنح التطبيق صلاحية إنشاء المستودعات وتشغيل البناء.",
            "من الشاشة الرئيسية افتح «برومبت الذكاء الاصطناعي» وانسخه بالعربية أو الإنجليزية.",
            "أرسل البرومبت لأي ذكاء اصطناعي مع فكرة تطبيقك ليُخرج لك ملف ZIP جاهزاً للبناء."
        )
    ),
    GuidePage(
        stepLabel = "دليل الاستخدام · 3 من 5",
        title = "رفع ملف ZIP واختيار نوع البناء",
        subtitle = "اختر ملف المشروع المضغوط، حدد اسم المستودع وخصوصيته، واختر بين Debug أو Release.",
        icon = Icons.Rounded.CloudUpload,
        points = listOf(
            "Debug: مثالي للتجربة السريعة والاختبار أثناء التطوير.",
            "Release: نسخة نهائية أخف حجماً وموقّعة بمفتاح حسابك الموحّد.",
            "خاص (Private): يحفظ كودك بسريّة ويُفعّل التوقيع الموحّد تلقائياً، وعام (Public) مناسب لنشر التحديثات للجميع."
        )
    ),
    GuidePage(
        stepLabel = "دليل الاستخدام · 4 من 5",
        title = "التوقيع الموحّد والتحديث التلقائي",
        subtitle = "ميزات متكاملة لتحديث تطبيقاتك بسلاسة بدون تعارض في التوقيع أو نسيان رقم الإصدار.",
        icon = Icons.Rounded.VerifiedUser,
        points = listOf(
            "مفتاح التوقيع الموحّد: يُحفظ في مستودع buildbox-signing-key بحسابك لتثبيت التحديثات فوق النسخ القديمة.",
            "رفع الإصدار (+0.0.1): عند تفعيله يرفع versionCode وversionName تلقائياً قبل كل بناء.",
            "GitHub Releases: عند تفعيله ينشر الـ APK تلقائياً في Releases المستودع لتحديث التطبيق عن بُعد."
        )
    ),
    GuidePage(
        stepLabel = "دليل الاستخدام · 5 من 5",
        title = "إدارة الملفات والتثبيت والسجلات",
        subtitle = "تحكم كامل في مستودعاتك وملفاتك وتثبيت التطبيقات من شاشة واحدة.",
        icon = Icons.Rounded.FolderOpen,
        points = listOf(
            "تبويب «الملفات»: تصفح المجلدات، عدّل الأكواد في محرر كامل، ارفع ZIP محدّثاً، أو احذف ملفاً/مجلداً/كل الملفات.",
            "تبويب «البناء»: تابع الخطوات لحظياً، واعرض أو انسخ سجل البناء الكامل عند حدوث أي خطأ.",
            "التثبيت والصلاحيات: ثبّت الـ APK أو شاركه أو احفظه مع فحص وتفعيل أذونات التثبيت والإشعارات بضغطة زر."
        )
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { guidePages.size })
    val scope = rememberCoroutineScope()
    val extended = BuildBoxTheme.extended

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: brand + skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BuildBoxLogoMark(size = 34.dp, iconSize = 20.dp)
                    Text(
                        text = "دليل BuildBox",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = onFinished,
                    modifier = Modifier.testTag("onboarding_skip")
                ) {
                    Text(
                        text = "تخطي",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val item = guidePages[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = item.stepLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    BuildBoxCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item.points.forEach { point ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = extended.semanticSuccess,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Text(
                                        text = point,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Indicators + Navigation Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(guidePages.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        val pillWidth by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 8.dp,
                            label = "guide_indicator"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(pillWidth)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else extended.outlineVariant
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("السابق")
                        }
                    }
                    val isLast = pagerState.currentPage == guidePages.lastIndex
                    PrimaryPillButton(
                        text = if (isLast) "ابدأ الاستخدام الآن" else "التالي",
                        onClick = {
                            if (!isLast) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            } else {
                                onFinished()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_next_button")
                    )
                }
            }
        }
    }
}
