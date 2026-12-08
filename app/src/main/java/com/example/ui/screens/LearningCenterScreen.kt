package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.components.BuildBoxCard
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning

private data class LearningTopic(
    val id: String,
    val category: String,
    val title: String,
    val shortSummary: String,
    val analogy: String,
    val details: List<String>,
    val proTip: String,
    val icon: ImageVector,
    val accent: Color,
    val copyableSnippet: String? = null
)

private val learningTopics = listOf(
    LearningTopic(
        id = "github_basics",
        category = "الأساسيات",
        title = "ما هو GitHub؟ ولماذا نستخدمه؟",
        shortSummary = "فهم المستودعات، الفروع، والـ Commit بأبسط تشبيه للمبتدئين.",
        analogy = "تخيّل GitHub كأنه Google Drive لكنه مخصّص للأكواد البرمجية: يحفظ كل ملفات مشروعك، ويسجّل كل تعديل تقوم به مع تاريخه.",
        details = listOf(
            "المستودع (Repository / Repo): هو المجلد الرئيسي لمشروعك على GitHub. يمكن أن يكون عاماً (Public) يراه الجميع، أو خاصاً (Private) لا يراه غيرك.",
            "الفرع (Branch): نسخة العمل داخل المستودع. الفرع الرئيسي يُسمى غالباً main ويحتوي على كود تطبيقك، بينما فرع gh-pages مخصّص للمواقع فقط.",
            "الـ Commit: هو حفظ لقطة من تعديلاتك مع رسالة قصيرة تشرح ماذا غيّرت.",
            "لماذا يطلبه BuildBox؟ لأن هاتفك لا يستطيع ترجمة مشاريع أندرويد الثقيلة وحده، لذا يرفع BuildBox الكود إلى GitHub ليبنيه هناك."
        ),
        proTip = "لا تقلق من حذف أو كسر أي كود؛ يمكنك دائماً فتح تبويب «الملفات» وتعديل أي ملف أو متابعة تاريخ التعديلات في GitHub.",
        icon = Icons.Rounded.MenuBook,
        accent = BrandIndigo
    ),
    LearningTopic(
        id = "github_actions",
        category = "البناء السحابي",
        title = "كيف يعمل GitHub Actions (المصنع السحابي)؟",
        shortSummary = "كيف تتحوّل ملفاتك إلى تطبيق APK بدون كمبيوتر وبشكل مجاني.",
        analogy = "تخيّل أن GitHub Actions هو مصنع سحابي يعمل تلقائياً: بمجرد وصول ملفاتك، يشغّل كمبيوتراً قوياً في السحابة ليبني التطبيق ثم يغلقه.",
        details = listOf(
            "ملف الـ Workflow (.github/workflows/build.yml): هو ورقة التعليمات التي تخبر السيرفر السحابي: نزّل Java 21، شغّل Gradle، واصنع ملف APK.",
            "البناء التلقائي عند الرفع: عند رفع كود جديد إلى main، يبدأ المصنع بالعمل تلقائياً دون أي تدخل منك.",
            "زر «رفع الكود فقط» ([skip ci]): إذا عدّلت ملف README أو تعليقاً بسيطاً ولا تريد إضاعة وقت البناء أو نشر Release جديد، يضيف التطبيق [skip ci] لرسالة الحفظ فيتوقف المصنع عن العمل هذه المرة.",
            "الدقائق المجانية: يمنح GitHub كل حساب آلاف الدقائق المجانية شهرياً للمستودعات العامة وبحد يومي/شهري سخي للخاصة."
        ),
        proTip = "إذا فشل البناء، ادخل إلى سجل المحاولة وانسخ سجل الخطأ الكامل وأرسله للذكاء الاصطناعي ليخبرك بالسطر الذي يحتاج تصحيحاً.",
        icon = Icons.Rounded.Build,
        accent = BrandTeal
    ),
    LearningTopic(
        id = "apk_debug_release",
        category = "تطبيقات أندرويد",
        title = "ما هو الـ APK؟ والفرق بين Debug و Release",
        shortSummary = "فهم ملف التثبيت، ومعرف الحزمة، وسبب تنبيه المصادر غير المعروفة.",
        analogy = "ملف APK هو مثل علبة التثبيت الجاهزة لتطبيق أندرويد (مثل .exe في الويندوز).",
        details = listOf(
            "Debug APK: نسخة تجريبية سريعة البناء ومناسبة لاختباراتك اليومية على هاتفك.",
            "Release APK: نسخة الإنتاج النهائية، تكون أصغر حجماً وأسرع أداءً ومناسبة للنشر على GitHub Releases.",
            "معرّف الحزمة (applicationId): هو الاسم الفريد لتطبيقك على الهاتف (مثل com.buildbox.app). لا يمكن تثبيت تطبيقين بنفس الاسم إذا اختلف توقيعهما.",
            "التثبيت من مصادر غير معروفة: أندرويد يطلب هذا الإذن لأي تطبيق يتم تثبيته من خارج متجر Google Play؛ تفعيله لمرة واحدة لـ BuildBox آمن تماماً لأنك أنت من بنى التطبيق."
        ),
        proTip = "استخدم خيار «رفع الإصدار تلقائياً (+0.0.1)» قبل بناء Release حتى يزداد رقم النسخة ويميز أندرويد التحديث الجديد.",
        icon = Icons.Rounded.Android,
        accent = SemanticSuccess
    ),
    LearningTopic(
        id = "keystore_signing",
        category = "التوقيع والحماية",
        title = "مفتاح التوقيع (Keystore) وتعارض التثبيت",
        shortSummary = "لماذا يرفض الهاتف أحياناً التحديث، وكيف يحلّها BuildBox بمفتاح موحّد.",
        analogy = "مفتاح التوقيع هو «الختم الرسمي» أو بطاقة الهوية الخاصة بتطبيقك. أندرويد يرفض تحديث أي تطبيق إلا إذا حمل نفس الختم القديم.",
        details = listOf(
            "المشكلة الشائعة: السيرفرات السحابية تنشئ مفتاحاً عشوائياً جديداً في كل مرة، فيرفض هاتفك تثبيت التحديث ويظهر خطأ «حزمة التثبيت تتعارض مع حزمة حالية».",
            "حل BuildBox في المستودعات الخاصة: ينشئ التطبيق مفتاحاً موحّداً واحداً (buildbox-signing-key) في مستودع خاص بحسابك ويحقنه تلقائياً في كل بناء.",
            "حل المستودعات العامة: لا نضع المفتاح داخل الكود العام أبداً! بدلاً من ذلك تنسخ المفتاح بصيغة Base64 من «إدارة مفاتيح التوقيع» وتضعه في سر SIGNING_KEY_BASE64.",
            "إذا ظهر تعارض مرة واحدة مع نسخة قديمة جداً، احذف النسخة القديمة من الهاتف مرة واحدة ثم ثبّت الجديدة."
        ),
        proTip = "لا تحذف مستودع buildbox-signing-key من حسابك إذا أردت الاستمرار في تحديث تطبيقاتك بسلاسة مستقبلاً.",
        icon = Icons.Rounded.Key,
        accent = SemanticWarning
    ),
    LearningTopic(
        id = "secrets_security",
        category = "الأمان والخصوصية",
        title = "أسرار المستودع (Secrets) وأمان حسابك",
        shortSummary = "كيف يحمي التطبيق رمز GitHub Token ومفاتيحك من التسريب.",
        analogy = "GitHub Secrets هي خزنة سرية داخل المستودع؛ يقرأها السيرفر أثناء البناء فقط ولا تظهر لأي شخص يتصفح الكود.",
        details = listOf(
            "أين يُحفظ رمز الدخول (Token)؟ يُشفَّر محلياً على جهازك باستخدام Android Keystore ولا يُرسل لأي طرف ثالث غير GitHub.",
            "أسرار التطبيق المهمة: SIGNING_KEY_BASE64 (لمفتاح التوقيع)، و OAUTH_CLIENT_ID / OAUTH_CLIENT_SECRET (إذا بنيت نسختك الخاصة مع تسجيل OAuth).",
            "لماذا لا نكتب الأسرار داخل الكود؟ لأن أي شخص يرى المستودع العام سيتمكن من سرقتها؛ الـ Secrets تمنع ذلك تماماً."
        ),
        proTip = "يمكنك في أي وقت إلغاء صلاحية التطبيق من إعدادات حسابك في GitHub (Authorized OAuth Apps) أو تسجيل الخروج من الإعدادات.",
        icon = Icons.Rounded.Security,
        accent = BrandIndigo
    ),
    LearningTopic(
        id = "zip_and_ai",
        category = "تجهيز المشاريع",
        title = "كيف تجهّز ملف ZIP ناجحاً بالذكاء الاصطناعي؟",
        shortSummary = "أهم القواعد لرفع ملف ZIP سليم مع برومبت جاهز للنسخ.",
        analogy = "ملف الـ ZIP هو حقيبة السفر: يجب أن تكون الملفات مرتبة مباشرة داخله دون وضع حقيبة داخل حقيبة أخرى.",
        details = listOf(
            "ضع ملفات المشروع (app و build.gradle.kts و .github) في الجذر مباشرة. إذا كان هناك مجلد واحد يحيط بها، سيزيله BuildBox تلقائياً.",
            "تأكد من وجود ملف .github/workflows/build.yml داخل المشروع حتى يعرف GitHub كيف يبني تطبيقك.",
            "لا تطلب من الذكاء الاصطناعي اختصار الكود بعبارة «باقي الكود كما هو»؛ اطلب الملفات كاملة أو ملف ZIP جاهز للبناء.",
            "انسخ البرومبت الموجود بالأسفل وأعطه للذكاء الاصطناعي مع فكرة تطبيقك."
        ),
        proTip = "ابدأ بفكرة واضحة وبسيطة أولاً، وبمجرد نجاح أول APK أضف الميزات الجديدة تدريجياً.",
        icon = Icons.Rounded.FolderZip,
        accent = BrandTeal,
        copyableSnippet = """Build a complete, self-contained Android Jetpack Compose (Kotlin) project packaged as a .zip archive ready for BuildBox cloud builds:
- Target compileSdk 35, minSdk 26, Java 21, Gradle 9.x
- Include .github/workflows/build.yml triggered on push to main/master
- Keep all dependencies stable and verify all imports before zipping."""
    ),
    LearningTopic(
        id = "github_pages",
        category = "المواقع السحابية",
        title = "استضافة المواقع مجاناً على GitHub Pages",
        shortSummary = "كيف تنشر موقع HTML أو React/Vite على رابط github.io مجاني.",
        analogy = "GitHub Pages هي مساحة استضافة مجانية تحوّل ملفات موقعك إلى رابط إنترنت حقيقي يفتحه أي شخص.",
        details = listOf(
            "الوضع التلقائي (ذكي): يفحص ملفاتك؛ إذا كان موقعاً ثابتاً (index.html فقط) ينشره فوراً على فرع gh-pages خلال ثوانٍ.",
            "وضع React / Vite: إذا وجد package.json، يشغّل npm install و npm run build سحابياً ثم ينشر ملفات الموقع الناتجة.",
            "العزل التام: ينشر BuildBox المواقع على فرع gh-pages المعزول حتى لا تتعارض ملفات موقعك مع كود تطبيق الأندرويد الموجود على main."
        ),
        proTip = "بعد النشر، انتظر 30–60 ثانية ثم افتح الرابط؛ وإذا لم يظهر التحديث فوراً أضف ?v=2 لنهاية الرابط لتجاوز كاش المتصفح.",
        icon = Icons.Rounded.Language,
        accent = SemanticSuccess
    ),
    LearningTopic(
        id = "ota_releases",
        category = "التحديثات الذكية",
        title = "التحديثات التلقائية (GitHub Releases & OTA)",
        shortSummary = "كيف يكتشف تطبيقك وجود تحديث جديد ويرسل إشعاراً للمستخدم.",
        analogy = "صفحة Releases هي واجهة عرض الإصدارات الرسمية؛ كل إصدار يحمل رقماً (مثل v2.0.70) وملف APK جاهزاً للتحميل.",
        details = listOf(
            "عند تفعيل «نشر على GitHub Releases» أثناء بناء تطبيقك، يُرفع الـ APK النهائي كإصدار رسمي وليس مجرد ملف مؤقت.",
            "داخل BuildBox: يفحص التطبيق صفحة Releases تلقائياً عند التشغيل، وإذا وجد رقماً أحدث يرسل إشعاراً ويعرض بطاقة «تحديث الآن».",
            "الفرق بين Artifacts و Releases: الـ Artifacts مؤقتة وتحتاج تسجيل دخول GitHub لتحميلها، أما Releases فدائمة وسهلة التوزيع للمستخدمين."
        ),
        proTip = "استخدم أرقام إصدارات واضحة ومنتظمة مثل v2.0.1 ثم v2.0.2 حتى يتعرف التطبيق دائماً على الأحدث.",
        icon = Icons.Rounded.SystemUpdate,
        accent = SemanticDanger
    )
)

@Composable
fun LearningCenterScreen(
    onBack: () -> Unit,
    onReplayTour: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    var selectedTopic by remember { mutableStateOf<LearningTopic?>(null) }
    var copiedSnippet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                    Column {
                        Text(
                            text = "مكتبة الشروحات والتعلم",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "دليل مبسّط وشامل للمبتدئين",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    onClick = onReplayTour,
                    shape = CircleShape,
                    color = BrandIndigo.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = BrandIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "الجولة",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandIndigo
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    BuildBoxCard(selected = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BrandTeal.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = BrandTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "اضغط على أي بطاقة لقراءة الشرح المفصّل",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "جمعنا لك كل ما يخص GitHub والبناء السحابي والتوقيع والمواقع بأسلوب سهل وواضح.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(learningTopics, key = { it.id }) { topic ->
                    BuildBoxCard(
                        onClick = {
                            copiedSnippet = false
                            selectedTopic = topic
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(topic.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = topic.icon,
                                    contentDescription = null,
                                    tint = topic.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = topic.accent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = topic.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = topic.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = topic.shortSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeTopic = selectedTopic
    if (activeTopic != null) {
        Dialog(
            onDismissRequest = { selectedTopic = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .widthIn(max = 520.dp)
                    .heightIn(max = 680.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(activeTopic.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                activeTopic.icon,
                                contentDescription = null,
                                tint = activeTopic.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeTopic.category,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = activeTopic.accent
                            )
                            Text(
                                text = activeTopic.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { selectedTopic = null }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                // Simple Analogy Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = activeTopic.accent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ببساطة للمبتدئ:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = activeTopic.accent
                        )
                        Text(
                            text = activeTopic.analogy,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Detailed Bullet Points
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.surfaceLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "التفاصيل خطوة بخطوة:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        activeTopic.details.forEachIndexed { idx, line ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = activeTopic.accent.copy(alpha = 0.18f),
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = activeTopic.accent
                                        )
                                    }
                                }
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Optional Copyable AI Prompt Snippet
                if (activeTopic.copyableSnippet != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.surfaceLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "برومبت جاهز للنسخ:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeTopic.copyableSnippet))
                                        copiedSnippet = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (copiedSnippet) SemanticSuccess.copy(alpha = 0.18f) else BrandIndigo.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            if (copiedSnippet) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = if (copiedSnippet) SemanticSuccess else BrandIndigo,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (copiedSnippet) "تم النسخ" else "نسخ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (copiedSnippet) SemanticSuccess else BrandIndigo
                                        )
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = activeTopic.copyableSnippet,
                                    style = CodeTypography.CodeMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Pro Tip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SemanticSuccess.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SemanticSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "نصيحة عملية: ${activeTopic.proTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                    }

                    Button(
                        onClick = { selectedTopic = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("فهمت ✓", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
