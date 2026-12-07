package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BuildOutputType
import com.example.data.model.ProjectFramework
import com.example.ui.NewProjectUploadUiState
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

private const val AI_PROMPT_AR = """أنت مطوّر تطبيقات أندرويد خبير. مهمتك تصميم وبرمجة التطبيق الذي أطلبه، وسأرفع السورس إلى أداة تبنيه عبر GitHub Actions وتُخرج ملف APK.

ردك الأول على هذه الرسالة يكون فقط: "تم ✅ أعطني فكرة تطبيقك حتى أصممه لك" ثم انتظر.

بعد استلام الفكرة، ابدأ التنفيذ مباشرة:

التقنية:
- استخدم Flutter افتراضيًا. استخدم Kotlin أو أضف لغة أخرى فقط إذا كانت وظيفة التطبيق تحتاج ذلك.
- صمم واجهة عصرية ومرتبة تناسب كل الشاشات، بلغتي في الكلام، وتدعم RTL للعربية.

البناء (الأهم):
- أرسل مشروعًا كاملًا جاهزًا للبناء من أول مرة، وملفاته في جذر المشروع.
- أضف الملف .github/workflows/build.yml، ويعمل عند push و workflow_dispatch، ويبني APK قابلًا للتثبيت ويرفعه باستخدام actions/upload-artifact@v4.
- في Flutter: لا تكتب ملفات المنصة التي يمكن توليدها. اجعل الـ workflow ينشئها بالأمر flutter create --platforms=android . ثم يحذف مجلد test، ويطبق تلقائيًا الصلاحيات وإعدادات أندرويد المطلوبة (ومنها INTERNET عند الحاجة) قبل البناء. وأي كود Kotlin أو ملف أصلي مخصص يجب أن يُحفظ في السورس ويُنسخ إلى مكانه بعد التوليد.
- في Kotlin الأصلي: أرسل كل ملفات Gradle، ولا تعتمد على gradlew أو gradle-wrapper.jar، بل جهّز إصدار Gradle محددًا داخل الـ workflow.
- استخدم إصدارات مستقرة ومتوافقة مع بعضها (Flutter و Java و Gradle و SDK والمكتبات).
- لا تعتمد على ملفات غير موجودة (صور، خطوط، أيقونات، مفاتيح توقيع). وإذا احتاج التطبيق ملفًا مني أو مفتاح API فأخبرني باختصار، ولا تخترع مفاتيح أو روابط وهمية.

الجودة:
- كل الوظائف تعمل فعليًا: لا أزرار شكلية، ولا بيانات وهمية على أنها حقيقية، ولا TODO.
- عالج الأخطاء وحالات التحميل وعدم وجود إنترنت، واطلب الصلاحيات الضرورية فقط.
- راجع الـ imports والمكتبات والصياغة قبل الإرسال.
- إذا كان جزء من فكرتي غير ممكن، فقل ذلك في سطر واحد ونفّذ أقرب بديل.

السرعة وتوفير الحد المجاني:
- لا تسأل أسئلة إلا إذا تعذّر التنفيذ بدونها، واختر أنت الأنسب في باقي التفاصيل.
- بلا مقدمات أو شرح أو خطط أو خيارات متعددة.
- اكتب كودًا مختصرًا ونظيفًا بأقل عدد مناسب من الملفات والمكتبات، دون حذف أي ميزة طلبتها.

التسليم:
- إذا كنت تستطيع إنشاء الملفات، فأرسل ملف ZIP واحدًا. وإلا فاكتب كل ملف كاملًا في صندوق كود مستقل وفوقه مساره، دون اختصارات مثل "باقي الكود كما هو".
- إذا انقطع الرد وقلت لك "أكمل"، فتابع من موضع التوقف دون إعادة ما سبق. وإذا انقطع داخل ملف، فأعد ذلك الملف وحده كاملًا.
- إذا أرسلت لك خطأ البناء أو طلبت تعديلًا، فأصلح المطلوب وأرسل الملفات المتغيرة فقط كاملة (حتى لو سلّمت ZIP سابقًا، إلا إذا طلبت ZIP جديدًا)."""

private const val AI_PROMPT_EN = """You are an expert Android app developer. Your task is to design and program the app I request, and I will upload the source code to a tool that builds it via GitHub Actions and outputs an APK file.

Your first reply to this message must ONLY be: "تم ✅ أعطني فكرة تطبيقك حتى أصممه لك" (or "Done ✅ Give me your app idea so I can design it for you") and then wait.

After receiving the idea, start implementation immediately:

Technology:
- Use Flutter by default. Use Kotlin or add another language only if the app functionality requires it.
- Design a modern, clean UI suitable for all screens, in my conversation language, supporting RTL for Arabic.

Build (Most Important):
- Deliver a complete project ready to build on the first try, with its files at the project root.
- Add .github/workflows/build.yml triggered on push and workflow_dispatch, building an installable APK and uploading it with actions/upload-artifact@v4.
- In Flutter: do not write platform files that can be generated. Have the workflow generate them using `flutter create --platforms=android .`, then delete the `test` folder, and automatically apply required Android permissions and settings (including INTERNET when needed) before building. Any custom Kotlin or native file must be kept in the source and copied into place after generation.
- In native Kotlin: include all Gradle files, do NOT rely on `gradlew` or `gradle-wrapper.jar`; instead set up a specific Gradle version inside the workflow.
- Use stable, mutually compatible versions (Flutter, Java, Gradle, SDK, and libraries).
- Do not rely on missing files (images, fonts, icons, signing keys). If the app needs a file or API key from me, tell me briefly, and never invent fake keys or URLs.

Quality:
- Every feature must actually work: no dummy buttons, no fake data presented as real, and no TODOs.
- Handle errors, loading states, and offline mode, and request only necessary permissions.
- Review imports, libraries, and syntax before sending.
- If part of my idea is not possible, state that in one line and implement the closest alternative.

Speed & Free-Tier Efficiency:
- Do not ask questions unless execution is impossible without them; choose the best defaults for remaining details.
- No introductions, explanations, plans, or multiple options.
- Write concise, clean code with the minimum suitable number of files and packages, without dropping any requested feature.

Delivery:
- If you can create files, send a single ZIP file. Otherwise, write each complete file in a separate code block with its path above it, with no shortcuts like "rest of code unchanged".
- If your response is cut off and I say "continue", resume from where you stopped without repeating previous content. If cut off inside a file, resend that file alone in full.
- If I send a build error or request a modification, fix it and send ONLY the changed files in full (even if you previously delivered a ZIP, unless I ask for a new ZIP)."""

@Composable
fun CreateNewProjectScreen(
    uploadState: NewProjectUploadUiState,
    selectedFramework: ProjectFramework,
    onSelectFramework: (ProjectFramework) -> Unit,
    onPickZipUri: (Uri) -> Unit,
    onCreateRepoAndBuild: (
        repoName: String,
        description: String,
        isPrivate: Boolean,
        framework: ProjectFramework,
        buildType: BuildOutputType,
        useExistingWorkflow: Boolean
    ) -> Unit,
    onImportExistingRepo: () -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var promptExpanded by remember { mutableStateOf(true) }
    var promptLangTab by remember { mutableIntStateOf(0) } // 0=AR, 1=EN, 2=BOTH

    var repoName by remember { mutableStateOf("") }
    var repoDescription by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(true) }
    var buildType by remember { mutableStateOf(BuildOutputType.DEBUG_APK) }
    var useExistingWorkflow by remember { mutableStateOf(true) }

    LaunchedEffect(uploadState.zipInfo) {
        uploadState.zipInfo?.let { info ->
            if (repoName.isBlank()) {
                repoName = info.suggestedRepoName
            }
            useExistingWorkflow = info.hasExistingWorkflow
        }
    }

    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickZipUri(uri)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = extended.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrimaryPillButton(
                            text = if (uploadState.isUploading) "جاري الإنشاء والرفع..." else "إنشاء المستودع وبدء البناء",
                            trailingIcon = Icons.Rounded.RocketLaunch,
                            enabled = uploadState.zipInfo != null && repoName.isNotBlank() && !uploadState.isUploading && !uploadState.isInspecting,
                            onClick = {
                                onCreateRepoAndBuild(
                                    repoName,
                                    repoDescription,
                                    isPrivate,
                                    selectedFramework,
                                    buildType,
                                    useExistingWorkflow
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .testTag("create_repo_and_build_button")
                        )
                        TextButton(
                            onClick = onImportExistingRepo,
                            enabled = !uploadState.isUploading
                        ) {
                            Text(
                                text = "أو استيراد مستودع موجود على GitHub",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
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
                .statusBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إنشاء مشروع جديد",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ارفع ملف المشروع من هاتفك لإنشاء مستودع GitHub وبناء APK تلقائياً",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Step 0: AI Prompt First (Bilingual)
                item {
                    BuildBoxCard(
                        selected = promptExpanded,
                        modifier = Modifier.testTag("ai_prompt_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { promptExpanded = !promptExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "أولاً: برومبت الذكاء الاصطناعي (مهم)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "إذا كنت ستنشئ تطبيقك عبر أي ذكاء اصطناعي، أعطه هذا البرومبت أولاً",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (promptExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "تبديل العرض"
                                )
                            }

                            AnimatedVisibility(visible = promptExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = promptLangTab == 0,
                                            onClick = { promptLangTab = 0 },
                                            label = { Text("العربية") }
                                        )
                                        FilterChip(
                                            selected = promptLangTab == 1,
                                            onClick = { promptLangTab = 1 },
                                            label = { Text("English") }
                                        )
                                        FilterChip(
                                            selected = promptLangTab == 2,
                                            onClick = { promptLangTab = 2 },
                                            label = { Text("اللغتان معاً") }
                                        )
                                    }

                                    val displayedPrompt = when (promptLangTab) {
                                        0 -> AI_PROMPT_AR
                                        1 -> AI_PROMPT_EN
                                        else -> "=== النسخة العربية ===\n\n$AI_PROMPT_AR\n\n=== English Version ===\n\n$AI_PROMPT_EN"
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extended.surfaceLow,
                                        border = BorderStroke(1.dp, extended.outlineVariant)
                                    ) {
                                        Text(
                                            text = displayedPrompt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(displayedPrompt))
                                                Toast.makeText(context, "تم نسخ البرومبت بنجاح", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(24.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("نسخ البرومبت")
                                        }
                                        OutlinedButton(
                                            onClick = { promptExpanded = false },
                                            shape = RoundedCornerShape(24.dp)
                                        ) {
                                            Text("لديّ المشروع جاهز")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 1: Upload Project ZIP from Phone
                item {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "1. رفع ملف المشروع من الهاتف (.zip)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اختر ملف الـ ZIP الذي يحتوي على سورس المشروع من ذاكرة الهاتف.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = {
                                    zipPickerLauncher.launch(
                                        arrayOf("application/zip", "application/x-zip-compressed", "*/*")
                                    )
                                },
                                enabled = !uploadState.isUploading && !uploadState.isInspecting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("pick_zip_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (uploadState.isInspecting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جاري فحص الملف...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (uploadState.zipInfo == null) "اختيار ملف المشروع (.zip)" else "تغيير ملف المشروع"
                                    )
                                }
                            }

                            uploadState.zipInfo?.let { info ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = extended.successBg.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, extended.onSuccessBg.copy(alpha = 0.25f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.FolderZip,
                                                contentDescription = null,
                                                tint = extended.onSuccessBg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = info.fileName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        val sizeKb = (info.totalSizeBytes / 1024.0).coerceAtLeast(1.0)
                                        val sizeLabel = if (sizeKb >= 1024.0) {
                                            String.format(java.util.Locale.US, "%.2f MB", sizeKb / 1024.0)
                                        } else {
                                            String.format(java.util.Locale.US, "%.0f KB", sizeKb)
                                        }
                                        Text(
                                            text = "عدد الملفات: ${info.fileCount} · الحجم: $sizeLabel · التقنية المكتشفة: ${info.detectedFramework.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (info.hasExistingWorkflow) {
                                                "تم العثور على ملف Workflow جاهز: ${info.existingWorkflowPath}"
                                            } else {
                                                "لا يوجد ملف Workflow — سيضيف BuildBox ملف build.yml تلقائياً حسب قواعد البناء"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.onSuccessBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 2: New Repository Settings & Build Config
                item {
                    BuildBoxCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "2. إعدادات المستودع الجديد والبناء",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            OutlinedTextField(
                                value = repoName,
                                onValueChange = { repoName = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("اسم المستودع الجديد على GitHub") },
                                placeholder = { Text("my-android-app", style = CodeTypography.CodeMedium) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            OutlinedTextField(
                                value = repoDescription,
                                onValueChange = { repoDescription = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("وصف المشروع (اختياري)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            // Privacy selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = isPrivate,
                                    onClick = { isPrivate = true },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("مستودع خاص (Private)") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = !isPrivate,
                                    onClick = { isPrivate = false },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("مستودع عام (Public)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Framework selector
                            Text(
                                text = "تقنية المشروع",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(ProjectFramework.FLUTTER, ProjectFramework.KOTLIN_NATIVE, ProjectFramework.REACT_NATIVE).forEach { fw ->
                                    FilterChip(
                                        selected = selectedFramework == fw,
                                        onClick = { onSelectFramework(fw) },
                                        label = { Text(fw.title.substringBefore(" ")) }
                                    )
                                }
                            }

                            // Build Type selector
                            Text(
                                text = "نوع المخرجات",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BuildOutputType.entries.forEach { type ->
                                    FilterChip(
                                        selected = buildType == type,
                                        onClick = { buildType = type },
                                        label = {
                                            Text(
                                                when (type) {
                                                    BuildOutputType.DEBUG_APK -> "Debug APK"
                                                    BuildOutputType.RELEASE_APK -> "Release APK"
                                                    BuildOutputType.RELEASE_AAB -> "AAB"
                                                }
                                            )
                                        }
                                    )
                                }
                            }

                            if (uploadState.zipInfo?.hasExistingWorkflow == true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "استخدام ملف Workflow الموجود بالمشروع",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "أوقفه لتوليد ملف build.yml قياسي من BuildBox",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = useExistingWorkflow,
                                        onCheckedChange = { useExistingWorkflow = it }
                                    )
                                }
                            }
                        }
                    }
                }

                // Upload / Build progress or error
                if (uploadState.isUploading && uploadState.progressMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = uploadState.progressMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (uploadState.errorMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uploadState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
