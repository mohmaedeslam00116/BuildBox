package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AuthUiState
import com.example.ui.components.BuildBoxCard
import com.example.ui.components.BuildBoxLogoMark
import com.example.ui.components.PrimaryPillButton
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectGitHubScreen(
    authState: AuthUiState,
    savedClientId: String,
    onStartOAuth: (String) -> Unit,
    onCancelOAuth: () -> Unit,
    onCheckOAuthNow: () -> Unit,
    onConnectWithToken: (String) -> Unit,
    onClearError: () -> Unit
) {
    var clientIdInput by remember(savedClientId) { mutableStateOf(savedClientId) }
    var tokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var showOAuthSetupSheet by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val extended = BuildBoxTheme.extended

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                // Brand Header
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BuildBoxLogoMark(
                        size = 56.dp,
                        iconSize = 32.dp,
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ربط حساب GitHub",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "يستخدم BuildBox مصادقة GitHub OAuth بصلاحيات كاملة لإنشاء مستودعاتك، رفع ملفات مشاريعك، وبناء تطبيقات أندرويد مجاناً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Granted Scopes Badge
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "الصلاحيات المطلوبة: repo · workflow · user · delete_repo (صلاحيات كاملة لإدارة المستودعات والبناء)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Real GitHub OAuth Button
                Button(
                    onClick = {
                        val activeId = clientIdInput.ifBlank { com.example.BuildConfig.GITHUB_OAUTH_CLIENT_ID }
                        if (activeId.isNotBlank() && com.example.BuildConfig.GITHUB_OAUTH_CLIENT_SECRET.isNotBlank()) {
                            val authUri = Uri.parse("https://github.com/login/oauth/authorize").buildUpon()
                                .appendQueryParameter("client_id", activeId)
                                .appendQueryParameter("redirect_uri", "buildbox://oauth/callback")
                                .appendQueryParameter("scope", "repo workflow user read:org delete_repo")
                                .build()
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, authUri))
                            }
                        } else if (activeId.isNotBlank()) {
                            onStartOAuth(activeId)
                        } else {
                            showOAuthSetupSheet = true
                        }
                    },
                    enabled = !authState.isConnecting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("continue_with_github_button"),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = extended.surfaceLowest
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    GitHubOctocatIcon(color = extended.surfaceLowest, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "تسجيل الدخول عبر GitHub OAuth",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TextButton(
                    onClick = { showOAuthSetupSheet = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (clientIdInput.isBlank()) "إعداد معرف تطبيق OAuth (Client ID)" else "تعديل معرف OAuth (${clientIdInput.take(8)}...)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = extended.outlineVariant)
                    Text(
                        text = "أو باستخدام رمز وصول",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = extended.outlineVariant)
                }

                // Optional Personal Access Token Card
                BuildBoxCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "رمز الوصول الشخصي (اختياري)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = {
                                tokenInput = it
                                if (authState.errorMessage != null) onClearError()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pat_input"),
                            placeholder = {
                                Text(
                                    text = "ghp_xxxxxxxxxxxxxxxxxxxx",
                                    style = CodeTypography.CodeMedium
                                )
                            },
                            textStyle = CodeTypography.CodeMedium,
                            singleLine = true,
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = "رمز الوصول",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { showToken = !showToken }) {
                                        Icon(
                                            imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "إظهار أو إخفاء الرمز"
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.getText()?.text?.let {
                                                tokenInput = it.trim()
                                                onClearError()
                                            }
                                        },
                                        modifier = Modifier.testTag("paste_token_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentPaste,
                                            contentDescription = "لصق الرمز",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = extended.surfaceLow,
                                focusedContainerColor = extended.surfaceLow,
                                unfocusedBorderColor = extended.outlineVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )

                        if (authState.errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = authState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = { showHelpSheet = true },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "كيف أحصل على رمز بصلاحيات كاملة؟",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = { onConnectWithToken(tokenInput) },
                            enabled = !authState.isConnecting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("connect_with_token_button"),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            if (authState.isConnecting && authState.oauthPrompt == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = if (authState.isConnecting && authState.oauthPrompt == null) "جاري التحقق..." else "الاتصال بالرمز",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Security Footer Note
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "يتم حفظ بيانات الاعتماد مشفرة على جهازك فقط. لا يرفع BuildBox مفاتيحك إلى أي خادم خارجي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Active OAuth Device Flow Modal
    val oauthPrompt = authState.oauthPrompt
    if (oauthPrompt != null) {
        ModalBottomSheet(onDismissRequest = onCancelOAuth) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "تأكيد الدخول عبر GitHub OAuth",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "انسخ هذا الرمز ثم افتح صفحة GitHub وأدخله للموافقة على الصلاحيات الكاملة:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.surfaceLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = oauthPrompt.userCode,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(oauthPrompt.userCode))
                            Toast.makeText(context, "تم نسخ الرمز ${oauthPrompt.userCode}", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ الرمز",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                PrimaryPillButton(
                    text = "نسخ الرمز وفتح GitHub",
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = {
                        clipboard.setText(AnnotatedString(oauthPrompt.userCode))
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(oauthPrompt.verificationUri))
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "بانتظار موافقتك في المتصفح...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                androidx.compose.runtime.DisposableEffect(oauthPrompt) {
                    val lifecycleOwner = context as? androidx.lifecycle.LifecycleOwner
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            onCheckOAuthNow()
                        }
                    }
                    lifecycleOwner?.lifecycle?.addObserver(observer)
                    onDispose {
                        lifecycleOwner?.lifecycle?.removeObserver(observer)
                    }
                }
                OutlinedButton(
                    onClick = onCheckOAuthNow,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Text("أكملت الموافقة — تحقّق الآن")
                }
                TextButton(
                    onClick = onCancelOAuth,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إلغاء")
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // OAuth Client ID Setup Sheet
    if (showOAuthSetupSheet) {
        ModalBottomSheet(onDismissRequest = { showOAuthSetupSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "إعداد GitHub OAuth App",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "1. أنشئ تطبيق OAuth مجاناً من إعدادات GitHub.\n2. فعّل خيار (Enable Device Flow) داخل إعدادات التطبيق.\n3. انسخ Client ID وضعه هنا:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = clientIdInput,
                    onValueChange = { clientIdInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("GitHub OAuth Client ID") },
                    placeholder = { Text("Ov23li...", style = CodeTypography.CodeMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                PrimaryPillButton(
                    text = "بدء تسجيل الدخول عبر OAuth",
                    onClick = {
                        showOAuthSetupSheet = false
                        onStartOAuth(clientIdInput)
                    },
                    enabled = clientIdInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/settings/applications/new")
                            )
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("فتح صفحة إنشاء OAuth App في GitHub")
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showHelpSheet) {
        ModalBottomSheet(onDismissRequest = { showHelpSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "إنشاء رمز وصول بصلاحيات كاملة",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "1. افتح صفحة الرموز في GitHub.\n2. اختر الصلاحيات: repo و workflow و user و delete_repo.\n3. انسخ الرمز الناتج والصقه في الحقل.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PrimaryPillButton(
                    text = "فتح صفحة الرموز في GitHub",
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = {
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/settings/tokens/new?scopes=repo,workflow,user,delete_repo&description=BuildBox")
                            )
                            context.startActivity(intent)
                        }
                        showHelpSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun GitHubOctocatIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.04f)
            cubicTo(w * 0.22f, h * 0.04f, w * 0.0f, h * 0.26f, w * 0.0f, h * 0.52f)
            cubicTo(w * 0.0f, h * 0.73f, w * 0.14f, h * 0.91f, w * 0.34f, h * 0.97f)
            lineTo(w * 0.37f, h * 0.80f)
            cubicTo(w * 0.25f, h * 0.83f, w * 0.22f, h * 0.74f, w * 0.22f, h * 0.74f)
            cubicTo(w * 0.20f, h * 0.68f, w * 0.16f, h * 0.67f, w * 0.16f, h * 0.67f)
            cubicTo(w * 0.12f, h * 0.64f, w * 0.17f, h * 0.64f, w * 0.17f, h * 0.64f)
            cubicTo(w * 0.22f, h * 0.64f, w * 0.25f, h * 0.69f, w * 0.25f, h * 0.69f)
            cubicTo(w * 0.29f, h * 0.77f, w * 0.36f, h * 0.75f, w * 0.39f, h * 0.73f)
            cubicTo(w * 0.39f, h * 0.70f, w * 0.41f, h * 0.68f, w * 0.42f, h * 0.66f)
            cubicTo(w * 0.31f, h * 0.65f, w * 0.19f, h * 0.61f, w * 0.19f, h * 0.42f)
            cubicTo(w * 0.19f, h * 0.36f, w * 0.21f, h * 0.32f, w * 0.25f, h * 0.28f)
            cubicTo(w * 0.24f, h * 0.27f, w * 0.22f, h * 0.22f, w * 0.25f, h * 0.15f)
            cubicTo(w * 0.25f, h * 0.15f, w * 0.29f, h * 0.14f, w * 0.39f, h * 0.20f)
            cubicTo(w * 0.43f, h * 0.19f, w * 0.46f, h * 0.18f, w * 0.50f, h * 0.18f)
            cubicTo(w * 0.54f, h * 0.18f, w * 0.57f, h * 0.19f, w * 0.61f, h * 0.20f)
            cubicTo(w * 0.71f, h * 0.14f, w * 0.75f, h * 0.15f, w * 0.75f, h * 0.15f)
            cubicTo(w * 0.78f, h * 0.22f, w * 0.76f, h * 0.27f, w * 0.75f, h * 0.28f)
            cubicTo(w * 0.79f, h * 0.32f, w * 0.81f, h * 0.36f, w * 0.81f, h * 0.42f)
            cubicTo(w * 0.81f, h * 0.61f, w * 0.69f, h * 0.65f, w * 0.58f, h * 0.66f)
            cubicTo(w * 0.60f, h * 0.68f, w * 0.62f, h * 0.71f, w * 0.62f, h * 0.76f)
            lineTo(w * 0.62f, h * 0.91f)
            cubicTo(w * 0.62f, h * 0.93f, w * 0.64f, h * 0.96f, w * 0.67f, h * 0.97f)
            cubicTo(w * 0.86f, h * 0.91f, w * 1.0f, h * 0.73f, w * 1.0f, h * 0.52f)
            cubicTo(w * 1.0f, h * 0.26f, w * 0.78f, h * 0.04f, w * 0.5f, h * 0.04f)
            close()
        }
        drawPath(path = path, color = color)
    }
}
