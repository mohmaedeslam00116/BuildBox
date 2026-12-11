package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.KeystoreEntity
import com.example.ui.theme.SemanticWarning
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticDanger
import com.example.ui.GitHubSecretPushState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.foundation.clickable
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeystoreManagerScreen(
    keystores: List<KeystoreEntity>,
    userLogin: String? = null,
    isSyncingUnifiedKey: Boolean = false,
    secretPushState: GitHubSecretPushState = GitHubSecretPushState(),
    onSyncUnifiedKey: () -> Unit = {},
    onOpenSecretPushSheet: () -> Unit = {},
    onSelectSecretTargetRepo: (String) -> Unit = {},
    onPushSecretToRepo: (String) -> Unit = {},
    onClearSecretPushMessage: () -> Unit = {},
    onSelectKeystore: (KeystoreEntity) -> Unit,
    onExportKeystore: (KeystoreEntity) -> Unit,
    onCreateKeystore: (alias: String, password: String, validityYears: Int, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showSecretPushSheet by remember { mutableStateOf(false) }

    val unifiedKey = remember(keystores) {
        keystores.firstOrNull { it.id.startsWith("ks-account-") } ?: keystores.firstOrNull { it.isSelected }
    }
    val extraKeys = remember(keystores, unifiedKey) {
        keystores.filter { it.id != unifiedKey?.id }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = CircleShape, color = extended.surfaceLow) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "مفتاح التوقيع الموحّد",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "توقيع آمن لحزم الإصدار وتحديثات التطبيق",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Unified Account Key Hero Card
                item {
                    BuildBoxCard(selected = true) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(extended.semanticSuccess.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = extended.semanticSuccess
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مفتاح الحساب الموحّد",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (!userLogin.isNullOrBlank()) {
                                            "مرتبط بحساب @$userLogin · مستودع buildbox-signing-key"
                                        } else {
                                            "مفتاح واحد ثابت لتثبيت تحديثات تطبيقاتك بدون تعارض"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = "يُحفظ هذا المفتاح تلقائياً في مستودع خاص داخل حسابك على GitHub ويُستخدم لتوقيع كل مشاريعك الخاصة، حتى تتمكن من تثبيت التحديثات فوق الإصدارات القديمة بسلاسة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (unifiedKey != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = extended.surfaceLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "الملف: ${unifiedKey.fileName} · Alias: ${unifiedKey.alias}",
                                            style = CodeTypography.CodeSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "SHA-256: ${unifiedKey.sha256Fingerprint}",
                                            style = CodeTypography.CodeSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSyncUnifiedKey,
                                    enabled = !isSyncingUnifiedKey,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (isSyncingUnifiedKey) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("جاري المزامنة...")
                                    } else {
                                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (unifiedKey != null) "مزامنة مع GitHub" else "إنشاء ومزامنة الآن")
                                    }
                                }
                                if (unifiedKey != null) {
                                    OutlinedButton(
                                        onClick = { onExportKeystore(unifiedKey) },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = "تصدير", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("تصدير")
                                    }
                                }
                            }
                            if (unifiedKey != null) {
                                OutlinedButton(
                                    onClick = {
                                        val file = java.io.File(unifiedKey.filePath)
                                        if (file.exists()) {
                                            val b64 = android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
                                            clipboard.setText(AnnotatedString(b64))
                                            android.widget.Toast.makeText(
                                                context,
                                                "تم نسخ Base64 — أضفه في GitHub Secrets باسم SIGNING_KEY_BASE64",
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("نسخ Base64 للمستودعات العامة (Secrets)")
                                }
                                Button(
                                    onClick = {
                                        onClearSecretPushMessage()
                                        onOpenSecretPushSheet()
                                        showSecretPushSheet = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("إرسال SIGNING_KEY_BASE64 إلى GitHub Secrets مباشرة")
                                }
                            }
                        }
                    }
                }

                // Collapsible Advanced Keystores Toggle
                item {
                    Surface(
                        onClick = { showAdvanced = !showAdvanced },
                        shape = RoundedCornerShape(18.dp),
                        color = extended.surfaceLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "إعدادات متقدمة (مفاتيح إضافية)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (showAdvanced) {
                    items(extraKeys, key = { it.id }) { ks ->
                        BuildBoxCard(
                            selected = ks.isSelected,
                            onClick = { onSelectKeystore(ks) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VpnKey,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ks.fileName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Alias: ${ks.alias} · ${ks.validityYears} سنة",
                                                style = CodeTypography.CodeSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (ks.isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "مختار",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(onClick = { onExportKeystore(ks) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = "تصدير",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "SHA-256: ${ks.sha256Fingerprint}",
                                    style = CodeTypography.CodeSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { showCreateSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_keystore_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إنشاء مفتاح إضافي يدوياً")
                        }
                    }
                }
            }
        }
    }


    if (showSecretPushSheet) {
        var repoQuery by remember(secretPushState.selectedRepoFullName) {
            mutableStateOf(secretPushState.selectedRepoFullName)
        }
        val filteredRepos = remember(secretPushState.availableRepos, repoQuery) {
            val q = repoQuery.trim()
            if (q.isBlank()) secretPushState.availableRepos
            else secretPushState.availableRepos.filter {
                it.fullName.contains(q, ignoreCase = true) ||
                    it.name.contains(q, ignoreCase = true)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showSecretPushSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "إرسال المفتاح إلى GitHub Secrets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { showSecretPushSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                Text(
                    text = "يشفّر BuildBox مفتاحك محلياً بصيغة LibSodium Sealed Box ويرفعه مباشرة إلى المستودع باسم SIGNING_KEY_BASE64 دون فتح المتصفح.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = repoQuery,
                        onValueChange = {
                            repoQuery = it
                            onSelectSecretTargetRepo(it)
                        },
                        label = { Text("owner/repo") },
                        placeholder = { Text("username/my-android-app") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extended.outlineVariant
                        )
                    )
                }

                if (secretPushState.selectedRepoFullName.contains("/")) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extended.surfaceLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when {
                                secretPushState.isCheckingSecret -> {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "جاري فحص حالة SIGNING_KEY_BASE64 في المستودع...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                secretPushState.secretExistsInRepo == true -> {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SemanticSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "SIGNING_KEY_BASE64 موجود بالفعل في المستودع" +
                                            (secretPushState.secretUpdatedAt?.take(10)?.let { " (آخر تحديث: $it)" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticSuccess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                secretPushState.secretExistsInRepo == false -> {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = SemanticWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "SIGNING_KEY_BASE64 غير مضاف بعد في هذا المستودع",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticWarning,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                else -> {
                                    Icon(
                                        Icons.Rounded.VpnKey,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "جاهز لتشفير وإرسال SIGNING_KEY_BASE64",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (secretPushState.statusMessage != null) {
                    val accent = if (secretPushState.isError) SemanticDanger else SemanticSuccess
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = secretPushState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = { onPushSecretToRepo(repoQuery) },
                    enabled = !secretPushState.isPushingSecret && repoQuery.trim().contains("/"),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (secretPushState.isPushingSecret) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري التشفير والإرسال...")
                    } else {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تشفير وإرسال SIGNING_KEY_BASE64")
                    }
                }

                if (secretPushState.isLoadingRepos) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري تحميل مستودعاتك...", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (filteredRepos.isNotEmpty()) {
                    Text(
                        text = "أو اختر من مستودعاتك:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredRepos, key = { it.fullName }) { repo ->
                            val selected = repo.fullName.equals(secretPushState.selectedRepoFullName, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else extended.surfaceLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        repoQuery = repo.fullName
                                        onSelectSecretTargetRepo(repo.fullName)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = repo.fullName,
                                            style = CodeTypography.CodeSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (repo.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showCreateSheet) {
        var alias by remember { mutableStateOf("upload") }
        var password by remember { mutableStateOf("") }
        var validity by remember { mutableStateOf("25") }
        var aliasError by remember { mutableStateOf<String?>(null) }
        var passwordError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = extended.surfaceLow,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إنشاء مفتاح توقيع جديد",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { showCreateSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("الاسم المستعار (Alias)", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = alias,
                        onValueChange = {
                            alias = it
                            aliasError = null
                        },
                        isError = aliasError != null,
                        supportingText = aliasError?.let { err -> { Text(err) } },
                        textStyle = CodeTypography.CodeMedium,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = extended.surfaceLow,
                            focusedContainerColor = extended.surfaceLow,
                            unfocusedBorderColor = extended.outlineVariant
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("كلمة المرور (6 أحرف على الأقل)", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordError = null
                        },
                        isError = passwordError != null,
                        supportingText = passwordError?.let { err -> { Text(err) } },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        textStyle = CodeTypography.CodeMedium,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = extended.surfaceLow,
                            focusedContainerColor = extended.surfaceLow,
                            unfocusedBorderColor = extended.outlineVariant
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("الصلاحية (بالسنوات)", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = validity,
                        onValueChange = { v -> validity = v.filter { it.isDigit() } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = CodeTypography.CodeMedium,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = extended.surfaceLow,
                            focusedContainerColor = extended.surfaceLow,
                            unfocusedBorderColor = extended.outlineVariant
                        )
                    )
                }

                PrimaryPillButton(
                    text = "إنشاء وحفظ المفتاح",
                    onClick = {
                        val trimmedAlias = alias.trim()
                        if (trimmedAlias.isEmpty()) {
                            aliasError = "الاسم المستعار مطلوب"
                            return@PrimaryPillButton
                        }
                        if (password.length < 6) {
                            passwordError = "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                            return@PrimaryPillButton
                        }
                        onCreateKeystore(trimmedAlias, password, (validity.toIntOrNull() ?: 25).coerceIn(1, 50)) {
                            showCreateSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_keystore_button")
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
