package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.AnimatedGuideHeroIcon
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxLogoMark
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import kotlinx.coroutines.launch

private data class GuideChapterMeta(
    val numberLabel: String,
    val shortTitle: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private val guideChapters = listOf(
    GuideChapterMeta(
        numberLabel = "الفصل 1 · التهيئة",
        shortTitle = "التهيئة",
        title = "حسابك، الصلاحيات، والأمان",
        subtitle = "كل ما تحتاجه لتجهيز هاتفك وربطه بحساب GitHub بأمان تام.",
        icon = Icons.Rounded.VerifiedUser,
        accent = BrandIndigo
    ),
    GuideChapterMeta(
        numberLabel = "الفصل 2 · التحضير",
        shortTitle = "التحضير",
        title = "تجهيز ملف ZIP وبرومبت الذكاء الاصطناعي",
        subtitle = "هيكل الملفات الصحيح، البيئات المدعومة، وبرومبت جاهز لإنشاء مشاريع متوافقة.",
        icon = Icons.Rounded.FolderZip,
        accent = BrandTeal
    ),
    GuideChapterMeta(
        numberLabel = "الفصل 3 · البناء والتوقيع",
        shortTitle = "البناء",
        title = "رفع المشاريع، التوقيع الموحّد، وسجل البناء",
        subtitle = "كيف يعمل البناء السحابي في GitHub Actions وكيف تتجنب تعارض التثبيت.",
        icon = Icons.Rounded.Build,
        accent = SemanticSuccess
    ),
    GuideChapterMeta(
        numberLabel = "الفصل 4 · المواقع والتحديثات",
        shortTitle = "المواقع",
        title = "نشر GitHub Pages والتحديث التلقائي (OTA)",
        subtitle = "انشر مواقعك على فرع gh-pages المعزول وتابع التحديثات من GitHub Releases.",
        icon = Icons.Rounded.Language,
        accent = BrandIndigo
    ),
    GuideChapterMeta(
        numberLabel = "الفصل 5 · المحرر والمساعدة",
        shortTitle = "المساعدة",
        title = "محرّر الأكواد، القاموس، والأسئلة الشائعة",
        subtitle = "مرجع سريع للمصطلحات، إدارة الملفات، وأشهر الأسئلة قبل البدء.",
        icon = Icons.Rounded.HelpOutline,
        accent = SemanticWarning
    )
)

@Composable
fun AppGuideScreen(
    isPostLoginFlow: Boolean = true,
    onFinish: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val pagerState = rememberPagerState(pageCount = { guideChapters.size })
    val scope = rememberCoroutineScope()
    val currentChapter = guideChapters[pagerState.currentPage]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuildBoxLogoMark(size = 36.dp)
                Column {
                    Text(
                        text = "دليل BuildBox الشامل",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${currentChapter.numberLabel} (${pagerState.currentPage + 1}/${guideChapters.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = currentChapter.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TextButton(onClick = onFinish) {
                Text(
                    text = if (isPostLoginFlow) "تخطي للرئيسية" else "إغلاق",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Clickable Chapter Pills / Progress Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            guideChapters.forEachIndexed { idx, chapter ->
                val selected = pagerState.currentPage == idx
                val passed = idx < pagerState.currentPage
                val pillBg by animateColorAsState(
                    targetValue = when {
                        selected -> chapter.accent.copy(alpha = 0.2f)
                        passed -> SemanticSuccess.copy(alpha = 0.12f)
                        else -> extended.surfaceLow
                    },
                    label = "chapterPillBg"
                )
                val pillTextColor = when {
                    selected -> chapter.accent
                    passed -> SemanticSuccess
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = pillBg
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pillTextColor
                        )
                        Text(
                            text = chapter.shortTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pager Content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GuideChapterHero(chapter = guideChapters[page])
                when (page) {
                    0 -> GuidePageSetup()
                    1 -> GuidePagePrepare()
                    2 -> GuidePageBuild()
                    3 -> GuidePageWebAndOta()
                    else -> GuidePageHelpAndFaq()
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pagerState.currentPage > 0) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("السابق", fontWeight = FontWeight.SemiBold)
                }
            }

            if (pagerState.currentPage < guideChapters.lastIndex) {
                val nextChapter = guideChapters[pagerState.currentPage + 1]
                PrimaryPillButton(
                    text = "التالي · ${nextChapter.shortTitle}",
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                )
            } else {
                PrimaryPillButton(
                    text = if (isPostLoginFlow) "ابدأ استخدام BuildBox" else "تم، العودة للتطبيق",
                    onClick = onFinish,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                )
            }
        }
    }
}

@Composable
private fun GuideChapterHero(chapter: GuideChapterMeta) {
    AnimatedEntrance {
        BuildBoxCard(
            containerColor = BuildBoxTheme.extended.surfaceLow
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedGuideHeroIcon(
                    icon = chapter.icon,
                    accent = chapter.accent,
                    boxSize = 56.dp,
                    iconSize = 28.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = chapter.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideInfoRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String
) {
    BuildBoxCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GuidePageSetup() {
    GuideInfoRow(
        icon = Icons.Rounded.VerifiedUser,
        tint = SemanticSuccess,
        title = "01 · تسجيل الدخول الآمن مع GitHub",
        body = "يمكنك الربط بضغطة واحدة عبر Web OAuth أو عبر Personal Access Token (PAT) بصلاحيات repo و workflow. يُشفَّر الرمز محلياً على هاتفك عبر Android Keystore ولا يغادر جهازك أبداً."
    )
    GuideInfoRow(
        icon = Icons.Rounded.SystemUpdate,
        tint = BrandIndigo,
        title = "02 · إذن تثبيت التطبيقات (مصادر غير معروفة)",
        body = "عند تثبيت أول APK تبنيه من داخل BuildBox، سيطلب نظام أندرويد تفعيل خيار «السماح من هذا المصدر». هذا إجراء قياسي وآمن لأن الملفات مبنية من كودك أنت مباشرة على GitHub Actions."
    )
    GuideInfoRow(
        icon = Icons.Rounded.NotificationsActive,
        tint = SemanticWarning,
        title = "03 · إشعارات البناء والتحديثات",
        body = "فعّل إذن الإشعارات لتصلك تنبيهات فورية فور نجاح أو فشل البناء السحابي، وكذلك عند صدور تحديث جديد لتطبيق BuildBox نفسه على GitHub Releases."
    )
    GuideInfoRow(
        icon = Icons.Rounded.Security,
        tint = BrandTeal,
        title = "04 · خصوصية كاملة دون خوادم وسيطة",
        body = "التطبيق لا يمتلك أي خادم وسيط ولا يجمع تحليلات أو إعلانات؛ كل العمليات تتم مباشرة بين هاتفك وواجهة api.github.com."
    )
}

@Composable
private fun GuidePagePrepare() {
    val clipboard = LocalClipboardManager.current
    var copiedPrompt by remember { mutableStateOf(false) }

    val aiPrompt = remember {
        """Build a complete, self-contained Android Jetpack Compose (Kotlin) project packaged as a .zip archive ready for BuildBox cloud builds:
- Target compileSdk 35, minSdk 26, Java 21, Gradle 9.x
- Include gradle/wrapper/* and a valid .github/workflows/build.yml triggered on push to main/master
- Keep all dependencies stable and verify all imports and package names before zipping."""
    }

    BuildBoxCard {
        Text(
            text = "05 · هيكل ملف ZIP الصحيح",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "يفضّل أن تكون ملفات المشروع مباشرة داخل الجذر، وإذا وُجد مجلد واحد يضم المشروع فسيقوم BuildBox بتنظيفه تلقائياً.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticSuccess.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "✓ project.zip/\n  ├─ app/\n  ├─ build.gradle.kts\n  └─ .github/workflows/build.yml",
                        style = CodeTypography.bodySmall,
                        color = SemanticSuccess,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticDanger.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "✕ project.zip/\n  └─ folder1/folder2/   (تداخل متعدد قد يعطل المسارات)",
                        style = CodeTypography.bodySmall,
                        color = SemanticDanger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    BuildBoxCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandIndigo, modifier = Modifier.size(20.dp))
                Text(
                    text = "06 · برومبت الذكاء الاصطناعي الجاهز",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                onClick = {
                    clipboard.setText(AnnotatedString(aiPrompt))
                    copiedPrompt = true
                },
                shape = RoundedCornerShape(10.dp),
                color = if (copiedPrompt) SemanticSuccess.copy(alpha = 0.18f) else BrandIndigo.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (copiedPrompt) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = if (copiedPrompt) SemanticSuccess else BrandIndigo,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (copiedPrompt) "تم النسخ" else "نسخ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (copiedPrompt) SemanticSuccess else BrandIndigo
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BuildBoxTheme.extended.surfaceLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = aiPrompt,
                    style = CodeTypography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    BuildBoxCard {
        Text(
            text = "07 · البيئات والمخرجات المدعومة",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GuideStackBadgeRow("Kotlin / Jetpack Compose", "APK موقّع + Releases", BrandIndigo)
            GuideStackBadgeRow("Flutter Android", "APK سحابي + pubspec", BrandTeal)
            GuideStackBadgeRow("React / Vite / Node", "موقع GitHub Pages", SemanticSuccess)
            GuideStackBadgeRow("Static HTML / CSS / JS", "نشر فوري على gh-pages", SemanticWarning)
        }
    }
}

@Composable
private fun GuideStackBadgeRow(name: String, output: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = BuildBoxTheme.extended.surfaceLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = output,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun GuidePageBuild() {
    GuideInfoRow(
        icon = Icons.Rounded.CloudUpload,
        tint = BrandIndigo,
        title = "08 · رفع التحديثات والبناء (أو رفع الكود فقط)",
        body = "من تفاصيل أي مشروع، اضغط «رفع ZIP» لاختيار نوع البناء (Debug أو Release) ورفع رقم الإصدار (+0.0.1) ونشر GitHub Release. وإذا كان تعديلك بسيطاً ولا تريد بناء APK، استخدم زر «رفع الكود فقط» ([skip ci]) لمزامنة الكود دون تشغيل البناء."
    )
    GuideInfoRow(
        icon = Icons.Rounded.Key,
        tint = SemanticSuccess,
        title = "09 · مفتاح التوقيع الموحّد (buildbox-signing-key)",
        body = "ينشئ التطبيق مفتاح توقيع موحّداً في مستودع خاص بحسابك حتى تثبت تحديثات تطبيقك فوق النسخة السابقة دون خطأ تعارض الحزمة. وللمستودعات العامة، انسخ المفتاح بصيغة Base64 من «إدارة مفاتيح التوقيع» وأضفه كسر SIGNING_KEY_BASE64."
    )

    BuildBoxCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = BrandTeal, modifier = Modifier.size(18.dp))
            Text(
                text = "10 · معاينة البناء السحابي المباشر",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BuildBoxTheme.extended.surfaceLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "[00:04] Pushing atomic Git tree to main\n[00:38] > Task :app:compileReleaseKotlin\n[00:44] > Task :app:validateSigningRelease\n✓ app-release.apk ready · Install or Share",
                    style = CodeTypography.bodySmall,
                    color = SemanticSuccess,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    GuideInfoRow(
        icon = Icons.Rounded.WarningAmber,
        tint = SemanticDanger,
        title = "11 · ماذا تفعل إذا فشل البناء؟",
        body = "افتح شاشة تفاصيل البناء واضغط «نسخ سجل الخطأ الكامل»، ثم الصقه في مساعد الذكاء الاصطناعي ليصلح السطر المحدد ويعيد لك ملف ZIP جاهزاً."
    )
}

@Composable
private fun GuidePageWebAndOta() {
    GuideInfoRow(
        icon = Icons.Rounded.Language,
        tint = BrandIndigo,
        title = "12 · تبويب المواقع (GitHub Pages)",
        body = "ارفع أرشيف موقعك (.zip) أو ملف HTML واحد من تبويب «المواقع». يدعم التطبيق الوضع التلقائي الذكي، والمواقع الثابتة، وتطبيقات React / Vite، وينشر المواقع على فرع gh-pages المعزول دون تحفيز بناء الأندرويد."
    )
    GuideInfoRow(
        icon = Icons.Rounded.RocketLaunch,
        tint = SemanticSuccess,
        title = "13 · رابط مباشر ومراقبة حية",
        body = "بعد ثوانٍ من الرفع، تحصل على رابط github.io جاهز للنسخ أو الفتح مباشرة في المتصفح مع تحديث تلقائي لحالة النشر."
    )
    GuideInfoRow(
        icon = Icons.Rounded.SystemUpdate,
        tint = BrandTeal,
        title = "14 · التحديث التلقائي للتطبيق (OTA Releases)",
        body = "يتحقق BuildBox تلقائياً عند التشغيل من وجود إصدار أحدث في GitHub Releases، ويرسل لك إشعاراً فورياً مع بطاقة «تحديث الآن» في الرئيسية والإعدادات لتنزيل أحدث APK وتثبيته بضغطة واحدة."
    )
}

@Composable
private fun GuidePageHelpAndFaq() {
    GuideInfoRow(
        icon = Icons.Rounded.Code,
        tint = BrandIndigo,
        title = "15 · مستعرض الملفات ومحرّر الأكواد",
        body = "من تبويب «الملفات» داخل أي مشروع يمكنك تصفح المجلدات، البحث عن أي ملف، إنشاء ملفات جديدة، تعديل الكود في محرر LTR كامل الشاشة مع التراجع واللصق، أو تغيير خصوصية المستودع (عام / خاص)."
    )

    BuildBoxCard {
        Text(
            text = "16 · القاموس السريع",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GuideGlossaryLine("GitHub", "خزانة سحابية مجانية تحفظ كودك وتبنيه عبر GitHub Actions.")
            GuideGlossaryLine("Keystore", "بطاقة هوية تطبيقك الرقمية لتثبيت التحديثات دون تعارض.")
            GuideGlossaryLine("[skip ci]", "وسم يمنع بناء APK عند استخدام زر «رفع الكود فقط».")
            GuideGlossaryLine("gh-pages", "فرع معزول مخصص لنشر مواقعك على الإنترنت مجاناً.")
        }
    }

    BuildBoxCard {
        Text(
            text = "17 · الأسئلة الشائعة",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        GuideFaqItem(
            question = "هل التطبيق مجاني ومفتوح المصدر؟",
            answer = "نعم، BuildBox مجاني ومفتوح المصدر بالكامل تحت رخصة GNU GPL v3 ويعتمد على دقائق GitHub Actions المجانية."
        )
        GuideFaqItem(
            question = "لماذا ظهر تعارض الحزمة عند تثبيت تحديث؟",
            answer = "يحدث ذلك إذا كانت النسخة المثبتة سابقاً موقعة بمفتاح مختلف. احذف النسخة القديمة مرة واحدة ثم ثبّت الجديدة مع تفعيل SIGNING_KEY_BASE64 وستتحدث بسلاسة لاحقاً."
        )
        GuideFaqItem(
            question = "هل أحتاج إلى حاسوب في أي خطوة؟",
            answer = "لا، كل شيء من رفع الكود وتعديل الملفات وحتى بناء APK ونشر المواقع يتم من هاتفك."
        )
    }

    BuildBoxCard(
        containerColor = BrandIndigo.copy(alpha = 0.14f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = BrandIndigo, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أنت جاهز للانطلاق!",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "اضغط الزر بالأسفل لبدء بناء مشروعك الأول أو نشر موقعك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GuideGlossaryLine(term: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = BrandIndigo.copy(alpha = 0.14f)
        ) {
            Text(
                text = term,
                style = CodeTypography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = BrandIndigo,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GuideFaqItem(question: String, answer: String) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = BuildBoxTheme.extended.surfaceLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = answer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
