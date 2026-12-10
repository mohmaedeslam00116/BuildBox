package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning

private data class DocSection(
    val heading: String,
    val body: String,
    val codeBlock: String? = null
)

private data class DocFolder(
    val id: String,
    val indexLabel: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val overview: String,
    val sections: List<DocSection>,
    val bestPractices: List<String>,
    val icon: ImageVector,
    val accent: Color,
    val copyableSnippet: String? = null,
    val snippetTitle: String? = null
)

private val docFolders = listOf(
    DocFolder(
        id = "github_architecture",
        indexLabel = "01",
        category = "البنية الأساسية",
        title = "معمارية GitHub و Git",
        subtitle = "المستودعات، الفروع، Git Trees، وآلية المزامنة السحابية.",
        overview = "يعتمد BuildBox على واجهة GitHub REST API لإدارة الشيفرة المصدرية عن بُعد دون الحاجة إلى عميل Git محلي على الهاتف. فهم العلاقة بين المستودع والفرع والـ Commit يضمن إدارة نظيفة لمشاريعك.",
        sections = listOf(
            DocSection(
                heading = "المستودع (Repository) والخصوصية",
                body = "المستودع هو الحاوية الجذرية للمشروع. المستودعات الخاصة (Private) تحمي شيفرتك وتسمح لـ BuildBox بحقن مفاتيح التوقيع تلقائياً، بينما المستودعات العامة (Public) متاحة للجميع وتحصل على دقائق بناء غير محدودة في خطة GitHub المجانية."
            ),
            DocSection(
                heading = "عزل الفروع (main مقابل gh-pages)",
                body = "يُستخدم الفرع الرئيسي (main أو master) للاحتفاظ بكود التطبيق وملفات البناء، بينما يُخصص فرع gh-pages لنشر المواقع الثابتة ومشاريع الويب فقط لمنع تداخل ملفات النشر مع سجل بناء الأندرويد."
            ),
            DocSection(
                heading = "الرفع عبر Git Tree API و [skip ci]",
                body = "عند رفع تحديث ZIP، ينشئ التطبيق Blobs وشجرة ملفات جديدة (Git Tree) ثم يربطها بـ Commit جديد. عند اختيار «رفع الكود فقط»، تُضاف علامة [skip ci] إلى رسالة الـ Commit لتوجيه GitHub إلى حفظ التعديلات دون تشغيل مسار البناء."
            )
        ),
        bestPractices = listOf(
            "استخدم أسماء مستودعات إنجليزية واضحة بالأحرف الصغيرة والشرطات (مثل my-store-app).",
            "اجعل المستودع خاصاً أثناء التطوير إذا كان يحتوي على منطق عمل خاص أو إعدادات توقيع.",
            "استخدم خيار «رفع الكود فقط» عند تعديل ملفات التوثيق أو النصوص لتوفير دقائق Actions."
        ),
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        accent = BrandIndigo
    ),
    DocFolder(
        id = "ci_cd_actions",
        indexLabel = "02",
        category = "البناء السحابي",
        title = "منظومة GitHub Actions",
        subtitle = "ملفات Workflow، بيئات التشغيل، وتتبع خطوات البناء.",
        overview = "GitHub Actions هو محرك الأتمتة (CI/CD) الذي يتولى تجميع المشاريع على خوادم سحابية معزولة. يقرأ المحرك ملفات YAML الموجودة داخل المسار .github/workflows/ لتنفيذ أوامر التجميع والتوقيع والرفع.",
        sections = listOf(
            DocSection(
                heading = "المشغّلات (Triggers)",
                body = "تعمل ملفات البناء عادةً عند الحدث push على الفرع الرئيسي أو عبر التشغيل اليدوي workflow_dispatch. يتيح ذلك لـ BuildBox إعادة تشغيل أي بناء أو تفعيله بعد تعديل الملفات مباشرة من الهاتف."
            ),
            DocSection(
                heading = "بيئات التشغيل (ubuntu-latest و windows-latest)",
                body = "تُبنى تطبيقات أندرويد (APK / AAB) ومواقع الويب على حاويات Linux السريعة (ubuntu-latest)، بينما تُبنى تطبيقات سطح المكتب الخاصة بويندوز على خوادم windows-latest المجهزة بأدوات البناء المناسبة."
            ),
            DocSection(
                heading = "حفظ المخرجات (Artifacts مقابل Releases)",
                body = "ترفع خطوة actions/upload-artifact@v4 ملفات البناء الناتجة كـ Artifacts مؤقتة مرتبطة برقم المحاولة (تتطلب مصادقة GitHub لتحميلها)، في حين يرفع نشر Releases الملفات كإصدارات دائمة متاحة للتوزيع العام."
            )
        ),
        bestPractices = listOf(
            "لا تحذف مجلد .github/workflows/ من جذر المشروع؛ فهو نقطة التشغيل الأساسية للبناء.",
            "احرص على تحديد timeout-minutes مناسبة (30–45 دقيقة) لتفادي تعليق المهام العالقة.",
            "راقب سجل الخطوات من تبويب «البناء»؛ وعند الفشل استخدم أداة استخلاص الخطأ لإصلاح السبب بدقة."
        ),
        icon = Icons.Rounded.Build,
        accent = BrandTeal,
        snippetTitle = "نموذج Trigger قياسي في build.yml",
        copyableSnippet = """on:
  push:
    branches: [ "main" ]
  workflow_dispatch:"""
    ),
    DocFolder(
        id = "android_variants",
        indexLabel = "03",
        category = "تطبيقات أندرويد",
        title = "بناء APK: Debug و Release",
        subtitle = "الفروق التقنية، applicationId، وإدارة أرقام الإصدارات.",
        overview = "يختلف بناء Debug عن Release في الأداء وحجم الملف وآلية التوقيع. اختيار النوع الصحيح يوفر وقتك أثناء الاختبار ويضمن استقرار النسخ المنشورة للمستخدمين.",
        sections = listOf(
            DocSection(
                heading = "Debug APK (نسخة الاختبار)",
                body = "يُنتج بسرعة أكبر لأنه يتجاوز بعض مراحل التحسين وتصغير الشيفرة، ويُوقّع بمفتاح التطوير. مثالي للتجربة السريعة والتحقق من الواجهات والوظائف أثناء التطوير."
            ),
            DocSection(
                heading = "Release APK (نسخة الإنتاج)",
                body = "يطبّق تحسينات الأداء وتجميع الموارد لإخراج حزمة أصغر حجماً وأسرع تشغيلاً. يتطلب توقيعاً صالحاً لكي يقبل نظام أندرويد تثبيته على الأجهزة الحقيقية."
            ),
            DocSection(
                heading = "معرّف الحزمة (applicationId) وتضارب التثبيت",
                body = "يتعرف نظام أندرويد على كل تطبيق عبر applicationId الفريد (مثل com.buildbox.app). لا يسمح النظام بتثبيت تحديث فوق تطبيق مثبت مسبقاً إلا إذا تطابق المعرّف وتطابق التوقيع الرقمي، وزاد versionCode أو تساوى."
            )
        ),
        bestPractices = listOf(
            "فعّل خيار «رفع الإصدار تلقائياً (+0.0.1)» عند بناء نسخ Release متتالية.",
            "استخدم Debug أثناء التجارب الأولية المتكررة، وانتقل إلى Release عند الجاهزية للنشر.",
            "تأكد من منح BuildBox صلاحية «تثبيت التطبيقات غير المعروفة» مرة واحدة من الإعدادات."
        ),
        icon = Icons.Rounded.Android,
        accent = SemanticSuccess
    ),
    DocFolder(
        id = "keystore_signing",
        indexLabel = "04",
        category = "التوقيع الرقمي",
        title = "مفاتيح التوقيع (Keystore)",
        subtitle = "التوقيع الموحّد، buildbox-signing-key، وحل تعارض الحزم.",
        overview = "التوقيع الرقمي هو الهوية التشفيرية لتطبيقك. إذا تغيّر المفتاح بين بناءين متتاليين، سيرفض نظام أندرويد التحديث ويطلب حذف التطبيق القديم وفقدان بياناته المحلية.",
        sections = listOf(
            DocSection(
                heading = "آلية التوقيع الموحّد في المستودعات الخاصة",
                body = "لحل مشكلة توليد مفاتيح عشوائية في الخوادم السحابية، ينشئ BuildBox مفتاحاً ثابتاً ويحفظه في مستودع خاص باسم buildbox-signing-key داخل حسابك، ثم يمرّره تلقائياً لمشاريعك الخاصة لتبقى التحديثات متوافقة."
            ),
            DocSection(
                heading = "التوقيع في المستودعات العامة عبر Secrets",
                body = "لا يرفع BuildBox ملفات المفاتيح إلى المستودعات العامة حفاظاً على أمانها. بدلاً من ذلك، يمكنك نسخ المفتاح بصيغة Base64 من «إدارة مفاتيح التوقيع» وإضافته كـ Secret في GitHub باسم SIGNING_KEY_BASE64."
            ),
            DocSection(
                heading = "معالجة خطأ تعارض الحزمة",
                body = "إذا كانت النسخة المثبتة على هاتفك قد بُنيت سابقاً بمفتاح مختلف (مثلاً مفتاح debug عشوائي قبل تفعيل التوقيع الموحّد)، احذف النسخة القديمة من الهاتف مرة واحدة ثم ثبّت النسخة الموقّعة بالمفتاح الثابت."
            )
        ),
        bestPractices = listOf(
            "لا تحذف مستودع buildbox-signing-key من حسابك في GitHub أبداً.",
            "احتفظ بنسخة احتياطية من كلمة المرور وبيانات المفتاح إذا كنت تنشر على متاجر رسمية.",
            "تحقق من وجود ملف Keystore قبل تفعيل بناء Release للمستودعات العامة."
        ),
        icon = Icons.Rounded.Key,
        accent = SemanticWarning
    ),
    DocFolder(
        id = "windows_builds",
        indexLabel = "05",
        category = "تطبيقات سطح المكتب",
        title = "بناء تطبيقات ويندوز (Windows)",
        subtitle = "التشغيل على windows-latest وإخراج حزم EXE و MSIX.",
        overview = "يدعم BuildBox بناء تطبيقات ويندوز عبر خوادم windows-latest في GitHub Actions، مع تكييف خطوات الرفع والمخرجات تلقائياً لتناسب بيئة سطح المكتب بدلاً من أندرويد.",
        sections = listOf(
            DocSection(
                heading = "توليد مسار البناء السحابي لويندوز",
                body = "عند اختيار نوع البناء Windows لمشروع Flutter لا يحتوي على workflow، يولّد BuildBox ملف build-windows.yml تلقائياً لتفعيل flutter config --enable-windows-desktop وبناء نسخة Release."
            ),
            DocSection(
                heading = "تجاوز توقيع الأندرويد",
                body = "يتجاهل التطبيق تلقائياً حقن مفتاح debug.keystore وخطوات توقيع APK عند اختيار Windows، ويركز على تجميع المخرجات النهائية في حزمة قابلة للتنزيل."
            ),
            DocSection(
                heading = "استلام المخرجات وتشغيلها على الكمبيوتر",
                body = "بعد نجاح البناء، يستخرج BuildBox ملفات .exe أو .msix أو يحفظ الحزمة المضغوطة (.zip) الكاملة لتتمكن من تنزيلها ومشاركتها إلى جهاز الكمبيوتر وتشغيلها مباشرة."
            )
        ),
        bestPractices = listOf(
            "تأكد من أن اعتماديات المشروع (Packages) تدعم منصة Windows وليس Android فقط.",
            "في مشاريع Kotlin/Compose Desktop، تأكد من إعداد وحدة desktop في Gradle لإخراج MSI/EXE.",
            "انقل ملف الـ ZIP الناتج كاملاً للكمبيوتر إذا كان البرنامج يعتمد على ملفات DLL مرافقة."
        ),
        icon = Icons.Rounded.LaptopWindows,
        accent = BrandIndigo
    ),
    DocFolder(
        id = "secrets_security",
        indexLabel = "06",
        category = "الأمان والخصوصية",
        title = "الأسرار والتشفير (Secrets)",
        subtitle = "حماية GitHub Token، متغيرات البيئة، وإدارة الصلاحيات.",
        overview = "الأمان في البناء السحابي يبدأ بعدم تضمين أي مفاتيح أو رموز وصول داخل الشيفرة المصدرية. يعتمد BuildBox على التشفير المحلي وعزل الأسرار في GitHub.",
        sections = listOf(
            DocSection(
                heading = "تخزين رمز الدخول محلياً",
                body = "يُحفظ رمز الوصول (OAuth Token أو PAT) محلياً على هاتفك باستخدام تشفير Android Keystore، ولا يُرسل إلا إلى خوادم GitHub الرسمية عبر اتصالات HTTPS المشفرة."
            ),
            DocSection(
                heading = "أسرار المستودع (GitHub Secrets)",
                body = "الأسرار مثل SIGNING_KEY_BASE64 تُخزّن مشفرة على خوادم GitHub، وتُحقن كمتغيرات بيئة أثناء تنفيذ الـ Workflow فقط، وتُحجب قيمتها تلقائياً في سجلات البناء (Logs)."
            ),
            DocSection(
                heading = "إلغاء الصلاحيات وتدوير الرموز",
                body = "يمكنك في أي وقت فصل الحساب من الإعدادات أو إلغاء صلاحية التطبيق من صفحة Authorized OAuth Apps في إعدادات حسابك على GitHub."
            )
        ),
        bestPractices = listOf(
            "لا تضع مفاتيح API أو كلمات مرور داخل ملفات الكود أو ملفات build.gradle.",
            "تجنب طباعة متغيرات البيئة الحساسة في أوامر السطر داخل ملفات Workflow.",
            "استخدم مستودعات خاصة لأي مشروع يتضمن إعدادات داخلية حساسة."
        ),
        icon = Icons.Rounded.Security,
        accent = SemanticDanger
    ),
    DocFolder(
        id = "zip_and_ai_workflow",
        indexLabel = "07",
        category = "هندسة البرومبت",
        title = "تجهيز مشاريع الـ ZIP والـ AI",
        subtitle = "بنية الجذر الصحيحة، تفادي أخطاء الضغط، وبرومبت البناء.",
        overview = "نجاح البناء من المحاولة الأولى يعتمد على سلامة بنية الأرشيف المضغوط وتوافق إصدارات أدوات البناء (Gradle / Java / Flutter) داخل المشروع.",
        sections = listOf(
            DocSection(
                heading = "قاعدة جذر الأرشيف (Root Structure)",
                body = "يجب أن تتواجد الملفات الأساسية (pubspec.yaml أو settings.gradle.kts و .github/) مباشرة في جذر ملف الـ ZIP. إذا تم ضغط المجلد الخارجي بالخطأ، يعالج BuildBox إزالة الطبقة الزائدة عند الرفع."
            ),
            DocSection(
                heading = "تفادي التعديلات المبتورة من الذكاء الاصطناعي",
                body = "عند استخدام نماذج الذكاء الاصطناعي، اطلب دائماً الملفات المتأثرة كاملة أو أرشيف ZIP متكامل، وامنع عبارات الاختصار مثل «باقي الكود كما هو» لأنها تسبب أخطاء تصريف فورية."
            ),
            DocSection(
                heading = "إصلاح أخطاء البناء بسرعة",
                body = "عند فشل أي بناء، استخدم زر «نسخ ملخص الخطأ للذكاء الاصطناعي» في شاشة الفشل؛ حيث يستخلص السطور الفعلية للخطأ ويصيغ طلباً جاهزاً للإصلاح الدقيق."
            )
        ),
        bestPractices = listOf(
            "استبعد مجلدات الكاش الضخمة مثل build/ و .gradle/ و .dart_tool/ قبل ضغط المشروع.",
            "أرسل برومبت BuildBox الموحّد للذكاء الاصطناعي في بداية المحادثة لضمان بنية سليمة.",
            "ثبّت إصدارات Java و Gradle المتوافقة في ملف build.yml من البداية."
        ),
        icon = Icons.Rounded.FolderZip,
        accent = BrandTeal,
        snippetTitle = "برومبت تجهيز مشروع أندرويد جاهز لـ BuildBox",
        copyableSnippet = """Build a complete, self-contained Android Jetpack Compose (Kotlin) project packaged as a .zip archive ready for BuildBox cloud builds:
- Target compileSdk 35, minSdk 26, Java 21, Gradle 8.x/9.x
- Include .github/workflows/build.yml triggered on push and workflow_dispatch
- Deliver complete files with zero placeholders or omitted sections."""
    ),
    DocFolder(
        id = "github_pages_hosting",
        indexLabel = "08",
        category = "الويب والاستضافة",
        title = "النشر على GitHub Pages",
        subtitle = "استضافة HTML و React/Vite مجاناً على فرع gh-pages.",
        overview = "يوفر تبويب «المواقع» مسار نشر مخصص لرفع صفحات HTML الثابتة أو تطبيقات الويب الحديثة (React / Vite / Astro) واستضافتها على نطاق github.io مجاناً.",
        sections = listOf(
            DocSection(
                heading = "الكشف التلقائي لبنية الموقع",
                body = "في الوضع التلقائي، يفحص BuildBox الملفات المرفوعة: إذا كانت ملفات HTML/CSS/JS جاهزة تُنشر مباشرة، وإذا احتوت على package.json يُشغّل البناء السحابي (npm install && npm run build) أولاً."
            ),
            DocSection(
                heading = "عزل فرع gh-pages عن التطبيق",
                body = "تُرفع مخرجات الموقع إلى فرع gh-pages مستقل تماماً، ولا تُسجّل عمليات نشر الصفحات ضمن سجل بناء تطبيقات الأندرويد حتى تبقى المشاريع منظمة."
            ),
            DocSection(
                heading = "متطلبات خطة GitHub المجانية",
                body = "على الحسابات المجانية، يتطلب تفعيل GitHub Pages أن يكون المستودع عاماً (Public)؛ بينما تدعم خطط GitHub Pro استضافة المواقع من مستودعات خاصة."
            )
        ),
        bestPractices = listOf(
            "تأكد من وجود ملف index.html في جذر الموقع أو في مجلد المخرجات النهائي (dist).",
            "في مشاريع Vite/React، اضبط base في vite.config على اسم المستودع عند الحاجة.",
            "انتظر 30–60 ثانية بعد النشر الأول حتى يفعّل GitHub شهادة HTTPS للرابط."
        ),
        icon = Icons.Rounded.Language,
        accent = SemanticSuccess
    ),
    DocFolder(
        id = "releases_and_ota",
        indexLabel = "09",
        category = "التوزيع والتحديثات",
        title = "الإصدارات والتحديث عن بُعد (OTA)",
        subtitle = "GitHub Releases، أرقام الإصدارات الدلالية، وفحص التحديثات.",
        overview = "نشر التطبيقات عبر GitHub Releases يمنحك روابط تنزيل دائمة ومنظمة، ويمكّن تطبيقك من التحقق التلقائي من توفر إصدارات أحدث عبر واجهة GitHub API.",
        sections = listOf(
            DocSection(
                heading = "الفرق بين Artifacts و GitHub Releases",
                body = "تنتهي صلاحية الـ Artifacts بعد مدة محددة وتتطلب تسجيل الدخول لتحميلها، أما Releases فتبقى متاحة بشكل دائم بوسم إصدار واضح (Tag) وملاحظات تحديث ومرفق APK مباشر."
            ),
            DocSection(
                heading = "نقطة فحص التحديثات (Releases API)",
                body = "عند تفعيل «نشر التحديثات عبر GitHub Releases» من الشاشة الرئيسية، يوفّر التطبيق رابط API جاهزاً للنسخ لفحص أحدث إصدار منشور وتنزيله تلقائياً داخل تطبيقاتك."
            ),
            DocSection(
                heading = "نظام التحديث الذاتي في BuildBox",
                body = "يتحقق BuildBox دورياً من صفحة Releases لمستودع التطبيق، ويقارن رقم الإصدار الحالي بأحدث وسم منشور ليعرض تنبيهاً فورياً عند توفر نسخة جديدة."
            )
        ),
        bestPractices = listOf(
            "التزم بترقيم إصدارات دلالي واضح (مثل v2.0.1 ثم v2.0.2) لضمان دقة المقارنة.",
            "اجعل المستودع عاماً إذا أردت لتطبيقاتك فحص رابط releases/latest بدون مصادقة.",
            "أرفق ملف APK موقّعاً بنفس المفتاح الموحّد في كل Release لضمان سلاسة التحديث."
        ),
        icon = Icons.Rounded.SystemUpdate,
        accent = SemanticDanger
    )
)

@Composable
fun LearningCenterScreen(
    onBack: () -> Unit,
    onReplayTour: () -> Unit
) {
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    val selectedFolder = remember(selectedFolderId) {
        docFolders.firstOrNull { it.id == selectedFolderId }
    }

    BackHandler(enabled = selectedFolder != null) {
        selectedFolderId = null
    }

    AnimatedContent(
        targetState = selectedFolder,
        transitionSpec = {
            (fadeIn() + slideInHorizontally { width -> if (targetState != null) width / 6 else -width / 6 })
                .togetherWith(fadeOut() + slideOutHorizontally { width -> if (targetState != null) -width / 6 else width / 6 })
        },
        label = "learning_folder_nav"
    ) { folder ->
        if (folder == null) {
            FolderLibraryGridScreen(
                onBack = onBack,
                onReplayTour = onReplayTour,
                onOpenFolder = { selectedFolderId = it.id }
            )
        } else {
            val currentIdx = docFolders.indexOfFirst { it.id == folder.id }.coerceAtLeast(0)
            FolderDetailFullScreen(
                folder = folder,
                hasPrev = currentIdx > 0,
                hasNext = currentIdx < docFolders.lastIndex,
                onBackToFolders = { selectedFolderId = null },
                onPrevFolder = {
                    if (currentIdx > 0) selectedFolderId = docFolders[currentIdx - 1].id
                },
                onNextFolder = {
                    if (currentIdx < docFolders.lastIndex) selectedFolderId = docFolders[currentIdx + 1].id
                }
            )
        }
    }
}

@Composable
private fun FolderLibraryGridScreen(
    onBack: () -> Unit,
    onReplayTour: () -> Unit,
    onOpenFolder: (DocFolder) -> Unit
) {
    val extended = BuildBoxTheme.extended
    val folderRows = remember { docFolders.chunked(2) }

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
                            text = "مكتبة التوثيق والشروحات",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مجلدات تقنية مفصّلة لبناء التطبيقات والمواقع",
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
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.surfaceLow,
                        border = BorderStroke(1.dp, extended.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BrandTeal.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = BrandTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${docFolders.size} مجلدات توثيق تقنية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "افتح أي مجلد لعرض المرجع الكامل مع البنية التقنية وأفضل الممارسات.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(folderRows) { rowFolders ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowFolders.forEach { folder ->
                            DocFolderTile(
                                folder = folder,
                                onClick = { onOpenFolder(folder) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowFolders.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocFolderTile(
    folder: DocFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = BuildBoxTheme.extended
    Column(modifier = modifier) {
        // Folder Tab Ear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                color = folder.accent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, folder.accent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${folder.indexLabel} · ${folder.category}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = folder.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Folder Body Card
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp),
            shape = RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = extended.surfaceLow,
            border = BorderStroke(1.dp, folder.accent.copy(alpha = 0.30f)),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(folder.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = folder.icon,
                            contentDescription = null,
                            tint = folder.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = folder.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${folder.sections.size} محاور",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = folder.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = folder.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderDetailFullScreen(
    folder: DocFolder,
    hasPrev: Boolean,
    hasNext: Boolean,
    onBackToFolders: () -> Unit,
    onPrevFolder: () -> Unit,
    onNextFolder: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = extended.surfaceLow,
                border = BorderStroke(0.5.dp, extended.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBackToFolders) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة للمجلدات"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(folder.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = folder.icon,
                            contentDescription = null,
                            tint = folder.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مجلد ${folder.indexLabel} · ${folder.category}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = folder.accent
                        )
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Executive Overview Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = folder.accent.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, folder.accent.copy(alpha = 0.30f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "نظرة عامة تقنية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = folder.accent
                            )
                            Text(
                                text = folder.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Detailed Sections
                items(folder.sections) { section ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extended.surfaceLow,
                        border = BorderStroke(1.dp, extended.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!section.codeBlock.isNullOrBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extended.codeBg
                                    ) {
                                        Text(
                                            text = section.codeBlock,
                                            style = CodeTypography.CodeSmall,
                                            color = Color(0xFFE2E8F0),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Best Practices Checklist Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "أفضل الممارسات الموصى بها",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            folder.bestPractices.forEach { practice ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = BrandTeal,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(top = 2.dp)
                                    )
                                    Text(
                                        text = practice,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional Copyable Code / Prompt Card
                if (!folder.copyableSnippet.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = extended.surfaceLow,
                            border = BorderStroke(1.dp, extended.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = folder.snippetTitle ?: "نموذج جاهز للاستخدام",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extended.codeBg
                                    ) {
                                        Text(
                                            text = folder.copyableSnippet,
                                            style = CodeTypography.CodeSmall,
                                            color = Color(0xFFE2E8F0),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(12.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(folder.copyableSnippet))
                                        Toast.makeText(context, "تم نسخ النموذج", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("نسخ النموذج")
                                }
                            }
                        }
                    }
                }

                // Folder Navigation Footer
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPrevFolder,
                            enabled = hasPrev,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("المجلد السابق")
                        }
                        Button(
                            onClick = onNextFolder,
                            enabled = hasNext,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("المجلد التالي")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
