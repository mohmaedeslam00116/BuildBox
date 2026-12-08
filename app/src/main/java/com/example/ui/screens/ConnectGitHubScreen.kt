package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.example.ui.components.BuildBoxOrbitalLoader
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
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
    var showAdvancedSheet by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        appeared = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.84f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "connect_logo_scale"
    )

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val extended = BuildBoxTheme.extended
    val primaryGlow = MaterialTheme.colorScheme.primary
    val glowTransition = rememberInfiniteTransition(label = "connect_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle top ambient glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = glowAlpha),
                            Color.Transparent
                        ),
                        radius = 850f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 440.dp)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Centered Hero + Login Action
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(modifier = Modifier.scale(logoScale)) {
                    BuildBoxLogoMark(size = 84.dp)
                }

                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 6 }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BuildBox",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "سجّل الدخول عبر GitHub لبدء بناء تطبيقاتك",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Primary 1-Tap GitHub Sign-In Button
                Button(
                    onClick = {
                        onClearError()
                        val effectiveClientId = clientIdInput.trim().ifBlank {
                            com.example.BuildConfig.GITHUB_OAUTH_CLIENT_ID
                        }
                        onStartOAuth(effectiveClientId)
                    },
                    enabled = !authState.isConnecting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("github_oauth_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0B1020)
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    if (authState.isConnecting) {
                        BuildBoxOrbitalLoader(
                            size = 24.dp,
                            primaryColor = Color(0xFF0B1020),
                            secondaryColor = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "جاري الاتصال بـ GitHub...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    } else {
                        GitHubMarkIcon(
                            tint = Color(0xFF0B1020),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "تسجيل الدخول عبر GitHub",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Device Flow Fallback Card (only visible when active)
                val oauthPrompt = authState.oauthPrompt
                AnimatedVisibility(visible = oauthPrompt != null) {
                if (oauthPrompt != null) {
                    BuildBoxCard(selected = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "أدخل الرمز التالي في GitHub",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = extended.surfaceLow
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = oauthPrompt.userCode,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(oauthPrompt.userCode))
                                            Toast.makeText(context, "تم نسخ الرمز", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "نسخ الرمز",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(oauthPrompt.verificationUri))
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فتح GitHub")
                                }
                                TextButton(onClick = onCancelOAuth) {
                                    Text("إلغاء", color = extended.semanticDanger)
                                }
                            }
                        }
                    }
                }
                }

                // Error Pill (only visible on error)
                if (authState.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = authState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearError,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إغلاق",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Subtle Advanced Options Trigger at Bottom
            TextButton(
                onClick = { showAdvancedSheet = true },
                modifier = Modifier.testTag("open_advanced_auth_button")
            ) {
                Text(
                    text = "خيارات متقدمة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Advanced Options Bottom Sheet (PAT & Custom OAuth Client ID)
    if (showAdvancedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAdvancedSheet = false },
            containerColor = extended.surfaceLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "خيارات الاتصال المتقدمة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { showAdvancedSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        onClearError()
                    },
                    label = { Text("رمز الوصول الشخصي (PAT)") },
                    placeholder = { Text("ghp_xxxxxxxxxxxx") },
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        Row {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.let {
                                        tokenInput = it.trim()
                                        onClearError()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = "لصق")
                            }
                        }
                    },
                    textStyle = CodeTypography.CodeMedium,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pat_token_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = extended.surfaceLowest,
                        focusedContainerColor = extended.surfaceLowest,
                        unfocusedBorderColor = extended.outlineVariant
                    )
                )

                PrimaryPillButton(
                    text = "الاتصال بالرمز",
                    onClick = {
                        showAdvancedSheet = false
                        onConnectWithToken(tokenInput)
                    },
                    enabled = tokenInput.isNotBlank() && !authState.isConnecting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connect_pat_button")
                )

                HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.5f))

                OutlinedTextField(
                    value = clientIdInput,
                    onValueChange = { clientIdInput = it },
                    label = { Text("معرّف تطبيق OAuth (اختياري)") },
                    placeholder = { Text("Ov23...") },
                    singleLine = true,
                    textStyle = CodeTypography.CodeSmall,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = extended.surfaceLowest,
                        focusedContainerColor = extended.surfaceLowest,
                        unfocusedBorderColor = extended.outlineVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun GitHubMarkIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            cubicTo(w * 0.25f, h * 0.08f, w * 0.08f, h * 0.25f, w * 0.08f, h * 0.50f)
            cubicTo(w * 0.08f, h * 0.70f, w * 0.21f, h * 0.86f, w * 0.37f, h * 0.91f)
            lineTo(w * 0.37f, h * 0.78f)
            cubicTo(w * 0.27f, h * 0.80f, w * 0.25f, h * 0.73f, w * 0.25f, h * 0.73f)
            cubicTo(w * 0.23f, h * 0.69f, w * 0.20f, h * 0.67f, w * 0.20f, h * 0.67f)
            cubicTo(w * 0.16f, h * 0.64f, w * 0.20f, h * 0.64f, w * 0.20f, h * 0.64f)
            cubicTo(w * 0.25f, h * 0.65f, w * 0.27f, h * 0.70f, w * 0.27f, h * 0.70f)
            cubicTo(w * 0.31f, h * 0.77f, w * 0.37f, h * 0.75f, w * 0.39f, h * 0.74f)
            lineTo(w * 0.39f, h * 0.66f)
            cubicTo(w * 0.30f, h * 0.65f, w * 0.22f, h * 0.61f, w * 0.22f, h * 0.46f)
            cubicTo(w * 0.22f, h * 0.40f, w * 0.24f, h * 0.35f, w * 0.28f, h * 0.32f)
            cubicTo(w * 0.27f, h * 0.30f, w * 0.26f, h * 0.24f, w * 0.29f, h * 0.19f)
            cubicTo(w * 0.29f, h * 0.19f, w * 0.34f, h * 0.18f, w * 0.40f, h * 0.23f)
            cubicTo(w * 0.44f, h * 0.22f, w * 0.56f, h * 0.22f, w * 0.60f, h * 0.23f)
            cubicTo(w * 0.66f, h * 0.18f, w * 0.71f, h * 0.19f, w * 0.71f, h * 0.19f)
            cubicTo(w * 0.74f, h * 0.24f, w * 0.73f, h * 0.30f, w * 0.72f, h * 0.32f)
            cubicTo(w * 0.76f, h * 0.35f, w * 0.78f, h * 0.40f, w * 0.78f, h * 0.46f)
            cubicTo(w * 0.78f, h * 0.61f, w * 0.70f, h * 0.65f, w * 0.61f, h * 0.66f)
            lineTo(w * 0.61f, h * 0.91f)
            cubicTo(w * 0.79f, h * 0.86f, w * 0.92f, h * 0.70f, w * 0.92f, h * 0.50f)
            cubicTo(w * 0.92f, h * 0.25f, w * 0.75f, h * 0.08f, w * 0.50f, h * 0.08f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}
