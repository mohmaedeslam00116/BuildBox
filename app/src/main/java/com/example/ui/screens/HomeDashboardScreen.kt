package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.BuildOutputType
import com.example.data.model.GitHubUserProfile
import com.example.ui.BuildBoxStrings
import com.example.ui.NewProjectUploadUiState
import com.example.ui.components.BottomTab
import com.example.ui.components.BuildBoxBottomBar
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxLogoMark
import com.example.ui.components.BuildBoxScreenHeader
import com.example.ui.components.BuildBoxTonalIcon
import com.example.ui.components.PrimaryPillButton
import com.example.ui.components.LocalTourRegistry
import com.example.ui.components.tourTarget
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

private const val HOME_AI_PROMPT_AR = """أنت مطوّر تطبيقات أندرويد خبير. مهمتك تصميم وبرمجة التطبيق الذي أطلبه، وسأرفع السورس إلى أداة تبنيه عبر GitHub Actions وتُخرج ملف APK.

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
- أضف في الـ workflow خطوة "Setup Unified Signing Key" قبل البناء لفك تشفير سر `${'$'}{{ secrets.SIGNING_KEY_BASE64 }}` (إذا وُجد) عبر `base64 -d` إلى `~/.android/debug.keystore` وتمرير `KEYSTORE_PATH` و`STORE_PASSWORD=android` و`KEY_ALIAS=androiddebugkey` و`KEY_PASSWORD=android` في `GITHUB_ENV`. واجعل `signingConfigs.release` يقرأ هذه المتغيرات تلقائياً (وإلا يستخدم `debug`)، واعتمد `GITHUB_RUN_NUMBER` لـ `versionCode` حتى تتثبت التحديثات فوق النسخ السابقة دون تعارض.
- لا تطلب مني ملف keystore أو كلمات المرور يدوياً؛ لأن BuildBox يرسل `SIGNING_KEY_BASE64` مباشرة إلى GitHub Secrets بضغطة زر.
- لا تعتمد على ملفات غير موجودة (صور، خطوط، أيقونات). وإذا احتاج التطبيق ملفًا مني أو مفتاح API فأخبرني باختصار، ولا تخترع مفاتيح أو روابط وهمية.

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

private const val HOME_AI_PROMPT_EN = """You are an expert Android app developer. Your task is to design and program the app I request, and I will upload the source code to a tool that builds it via GitHub Actions and outputs an APK file.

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
- In the workflow, add a "Setup Unified Signing Key" step before building that decodes `${'$'}{{ secrets.SIGNING_KEY_BASE64 }}` (when present) via `base64 -d` into `~/.android/debug.keystore` and exports `KEYSTORE_PATH`, `STORE_PASSWORD=android`, `KEY_ALIAS=androiddebugkey`, and `KEY_PASSWORD=android` to `GITHUB_ENV`. Configure `signingConfigs.release` to read these env vars automatically (falling back to `debug`), and derive `versionCode` from `GITHUB_RUN_NUMBER` so updates install cleanly over previous builds.
- Never ask me for raw keystore files or passwords manually; BuildBox pushes `SIGNING_KEY_BASE64` directly to GitHub Secrets in one tap.
- Do not rely on missing files (images, fonts, icons). If the app needs a file or API key from me, tell me briefly, and never invent fake keys or URLs.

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
fun HomeDashboardScreen(
    userProfile: GitHubUserProfile?,
    uploadState: NewProjectUploadUiState,
    strings: BuildBoxStrings,
    selfUpdateInfo: com.example.data.repository.AppUpdateInfo? = null,
    onInstallSelfUpdate: () -> Unit = {},
    onNavigateTab: (BottomTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onOpenLearningCenter: () -> Unit = {},
    onDisconnect: () -> Unit,
    onPickZipUri: (Uri) -> Unit,
    onCreateRepoAndBuild: (repoName: String, isPrivate: Boolean, buildType: BuildOutputType, enableGitHubReleases: Boolean, autoBumpVersion: Boolean, releaseNotes: String) -> Unit
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val tourRegistry = LocalTourRegistry.current

    LaunchedEffect(tourRegistry?.activeTargetKey) {
        when (tourRegistry?.activeTargetKey) {
            "home_learn_btn", "home_ai_prompt" -> listState.animateScrollToItem(0)
            "home_zip_btn" -> listState.animateScrollToItem(3)
            "home_build_options" -> listState.animateScrollToItem(4)
            "home_build_btn" -> {
                val lastIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                listState.animateScrollToItem(lastIdx)
            }
        }
    }

    var promptExpanded by remember { mutableStateOf(false) }
    var confirmDisconnect by remember { mutableStateOf(false) }
    var promptLangTab by remember { mutableIntStateOf(0) }
    var repoName by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(true) }
    var selectedBuildType by remember { mutableStateOf(BuildOutputType.DEBUG_APK) }
    var enableGitHubReleases by remember { mutableStateOf(false) }
    var autoBumpVersion by remember { mutableStateOf(false) }
    var releaseNotes by remember { mutableStateOf("") }

    LaunchedEffect(uploadState.zipInfo) {
        uploadState.zipInfo?.let { info ->
            if (repoName.isBlank()) {
                repoName = info.suggestedRepoName
            }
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
            BuildBoxBottomBar(
                selectedTab = BottomTab.HOME,
                strings = strings,
                onSelectTab = onNavigateTab
            )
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
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Brand Hero Header
                item {
                    BuildBoxScreenHeader(
                        title = "BuildBox",
                        subtitle = if (strings.isArabic) "البناء السحابي السريع" else "Mobile Cloud Builder",
                        leading = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = CircleShape, color = extended.surfaceLow) {
                                    IconButton(
                                        onClick = onOpenDrawer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = "القائمة الجانبية",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                BuildBoxLogoMark(size = 38.dp, iconSize = 21.dp)
                            }
                        },
                        actions = {
                            Surface(
                                onClick = onOpenLearningCenter,
                                modifier = Modifier.tourTarget("home_learn_btn"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = "الدليل والتعلم",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "الدليل والتعلم",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = extended.surfaceLow
                            ) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = strings.settings,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                // Sleek Inline Tonal Account Strip
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extended.surfaceLow,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(40.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        SubcomposeAsyncImage(
                                            model = userProfile?.avatarUrl,
                                            contentDescription = "صورة الحساب",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            error = {
                                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(extended.surfaceLow)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(extended.semanticSuccess)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userProfile?.name ?: "مستخدم GitHub",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${userProfile?.login ?: "github"}",
                                        style = CodeTypography.CodeSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                onClick = { confirmDisconnect = true },
                                shape = CircleShape,
                                color = extended.surfaceLowest,
                                border = BorderStroke(1.dp, extended.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "تسجيل خروج",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (selfUpdateInfo?.isNewerAvailable == true) {
                    item {
                        BuildBoxCard(selected = true) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "يتوفر تحديث جديد (${selfUpdateInfo.latestTag})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = selfUpdateInfo.assetName,
                                        style = CodeTypography.CodeSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = onInstallSelfUpdate,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("تثبيت التحديث")
                                }
                            }
                        }
                    }
                }

                // Compact Collapsible AI Prompt Card
                item {
                    BuildBoxCard(modifier = Modifier.tourTarget("home_ai_prompt"), selected = promptExpanded) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "برومبت الذكاء الاصطناعي",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "أعطه لأي AI قبل البدء لتجهيز مشروع جاهز للبناء",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (promptExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "عرض أو إخفاء"
                                )
                            }

                            AnimatedVisibility(
                                visible = promptExpanded,
                                enter = expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = promptLangTab == 0, onClick = { promptLangTab = 0 }, label = { Text("العربية") })
                                        FilterChip(selected = promptLangTab == 1, onClick = { promptLangTab = 1 }, label = { Text("English") })
                                        FilterChip(selected = promptLangTab == 2, onClick = { promptLangTab = 2 }, label = { Text("كلاهما") })
                                    }
                                    val displayed = when (promptLangTab) {
                                        0 -> HOME_AI_PROMPT_AR
                                        1 -> HOME_AI_PROMPT_EN
                                        else -> "=== النسخة العربية ===\n\n$HOME_AI_PROMPT_AR\n\n=== English ===\n\n$HOME_AI_PROMPT_EN"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extended.surfaceLow,
                                        border = BorderStroke(1.dp, extended.outlineVariant)
                                    ) {
                                        Text(
                                            text = displayed,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(displayed))
                                            Toast.makeText(context, "تم نسخ البرومبت", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("نسخ البرومبت")
                                    }
                                }
                            }
                        }
                    }
                }

                // Hero Source ZIP Dropzone
                item {
                    BuildBoxCard(selected = uploadState.zipInfo != null) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BuildBoxTonalIcon(
                                        icon = Icons.Rounded.FolderZip,
                                        size = 38.dp,
                                        iconSize = 20.dp
                                    )
                                    Column {
                                        Text(
                                            text = "ملف السورس (ZIP)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (strings.isArabic) "اختر مشروع Android أو Flutter مضغوط" else "Pick a compressed Android or Flutter project",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    if (!uploadState.isUploading && !uploadState.isInspecting) {
                                        zipPickerLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .tourTarget("home_zip_btn"),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (uploadState.isInspecting) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "جاري فحص الملف...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudUpload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (uploadState.zipInfo == null) "اختيار ملف ZIP" else "تغيير ملف ZIP",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            uploadState.zipInfo?.let { info ->
                                val bg = if (info.hasExistingWorkflow) extended.successBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                val fg = if (info.hasExistingWorkflow) extended.onSuccessBg else MaterialTheme.colorScheme.onErrorContainer
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${info.fileName} (${info.fileCount} ملف)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (info.hasExistingWorkflow) {
                                                "تم العثور على ${info.existingWorkflowPath} ✅"
                                            } else {
                                                "تنبيه: لم يتم العثور على ملف .github/workflows/*.yml داخل الـ ZIP"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Repository Name & Visibility Card (like reference 1508.jpg)
                item {
                    BuildBoxCard(modifier = Modifier.tourTarget("home_build_options")) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "اسم المستودع",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = repoName,
                                onValueChange = { repoName = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("أدخل اسم المشروع بالإنجليزية") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(extended.surfaceLow)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(false to ("عام" to Icons.Rounded.Public), true to ("خاص" to Icons.Rounded.Lock)).forEach { (priv, meta) ->
                                    val (lbl, ico) = meta
                                    val sel = isPrivate == priv
                                    Surface(
                                        onClick = { isPrivate = priv },
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) extended.surfaceLowest else androidx.compose.ui.graphics.Color.Transparent,
                                        shadowElevation = if (sel && !extended.isDark) 1.dp else 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = ico,
                                                contentDescription = null,
                                                tint = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "نوع البناء",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val buildOptions = listOf(
                                    Triple(BuildOutputType.DEBUG_APK, "Debug", "تجريبي APK" to Icons.Rounded.BugReport),
                                    Triple(BuildOutputType.RELEASE_APK, "Release", "نهائي APK" to Icons.Rounded.Verified),
                                    Triple(BuildOutputType.WINDOWS_APP, "Windows", "EXE / ZIP" to Icons.Rounded.LaptopWindows)
                                )
                                buildOptions.forEach { (type, title, meta) ->
                                    val (sub, icon) = meta
                                    val selected = selectedBuildType == type
                                    Surface(
                                        onClick = { selectedBuildType = type },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else extended.surfaceLow,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else extended.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                            if (selectedBuildType == BuildOutputType.RELEASE_APK && !isPrivate) {
                                Text(
                                    text = "تنبيه: لبناء Release موقّع بمفتاح حسابك الموحّد تلقائياً، يُفضّل أن يكون المستودع خاصاً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.semanticWarning
                                )
                            }
                            Text(
                                text = when {
                                    selectedBuildType == BuildOutputType.WINDOWS_APP ->
                                        "سيُبنى التطبيق على خادم windows-latest السحابي ويُخرج حزمة ويندوز (.zip / .exe) بدون توقيع أندرويد."
                                    isPrivate ->
                                        "✓ سيُوقّع تلقائياً بمفتاح حسابك الموحّد لتثبيت التحديثات بسلاسة."
                                    else ->
                                        "ملاحظة: المستودع العام لا يرفع مفتاح التوقيع الموحّد حفاظاً على أمانه."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    selectedBuildType == BuildOutputType.WINDOWS_APP -> MaterialTheme.colorScheme.primary
                                    isPrivate -> extended.semanticSuccess
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "نشر التحديثات عبر GitHub Releases",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ينشر كل APK ناجح في Releases المستودع لتحديث التطبيق عن بُعد",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = enableGitHubReleases,
                                    onCheckedChange = { enableGitHubReleases = it }
                                )
                            }
                            HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "رفع الإصدار تلقائياً قبل البناء (+0.0.1)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "يرفع versionCode بـ 1 وversionName بـ 0.0.1 قبل كل بناء",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = autoBumpVersion,
                                    onCheckedChange = { autoBumpVersion = it }
                                )
                            }
                            if (enableGitHubReleases) {
                                OutlinedTextField(
                                    value = releaseNotes,
                                    onValueChange = { releaseNotes = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("ملاحظات الإصدار (تُنشر على GitHub Releases)") },
                                    placeholder = { Text("اكتب ما الجديد في هذا الإصدار ليظهر في Releases...") },
                                    minLines = 3,
                                    maxLines = 6,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                val ownerName = userProfile?.login?.ifBlank { "username" } ?: "username"
                                val cleanName = repoName.trim().ifBlank { "my-app" }
                                val apiUrl = "https://api.github.com/repos/$ownerName/$cleanName/releases/latest"
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isPrivate) {
                                        Text(
                                            text = "تنبيه: إذا أردت أن يفحص التطبيق التحديثات بدون تسجيل دخول، اجعل المستودع عاماً.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extended.semanticWarning
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(apiUrl))
                                            Toast.makeText(context, "تم نسخ رابط التحديثات (API)", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("نسخ رابط التحديثات عن بُعد (Releases API)")
                                    }
                                }
                            }
                        }
                    }
                }

                if (uploadState.isUploading && uploadState.progressMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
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
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(
                                    text = uploadState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Upload Button
                item {
                    PrimaryPillButton(
                        text = if (uploadState.isUploading) "جاري الرفع والبناء..." else "رفع وبناء المشروع",
                        leadingIcon = Icons.Rounded.CloudUpload,
                        enabled = uploadState.zipInfo != null && repoName.isNotBlank() && !uploadState.isUploading && !uploadState.isInspecting,
                        onClick = { onCreateRepoAndBuild(repoName, isPrivate, selectedBuildType, enableGitHubReleases, autoBumpVersion, releaseNotes) },
                        modifier = Modifier.fillMaxWidth().tourTarget("home_build_btn")
                    )
                }
            }
        }
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(strings.disconnectConfirmTitle) },
            text = { Text(strings.disconnectConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDisconnect = false
                        onDisconnect()
                    }
                ) {
                    Text(strings.disconnect)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
