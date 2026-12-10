package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FlutterDash
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.BuildStatus
import com.example.ui.BuildBoxStrings
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BuildBoxTheme

enum class BottomTab {
    HOME,
    PROJECTS,
    PAGES,
    BUILDS,
    SETTINGS
}

@Composable
fun BuildBoxLogoMark(
    size: Dp = 96.dp,
    iconSize: Dp = 56.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary
) {
    val extended = BuildBoxTheme.extended
    val shape = RoundedCornerShape(size * 0.24f)
    Surface(
        modifier = Modifier.size(size),
        shape = shape,
        color = Color.Transparent,
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = if (containerColor == MaterialTheme.colorScheme.primary) {
                        Brush.linearGradient(listOf(extended.brandGradientStart, extended.brandGradientEnd))
                    } else {
                        Brush.linearGradient(listOf(containerColor, containerColor))
                    },
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(iconSize)) {
                val w = this.size.width
                val h = this.size.height
                fun sx(x: Float) = x / 56f * w
                fun sy(y: Float) = y / 56f * h

                val cubePath = Path().apply {
                    moveTo(sx(28f), sy(6f))
                    lineTo(sx(47f), sy(17f))
                    lineTo(sx(47f), sy(39f))
                    lineTo(sx(28f), sy(50f))
                    lineTo(sx(9f), sy(39f))
                    lineTo(sx(9f), sy(17f))
                    close()
                }
                drawPath(
                    path = cubePath,
                    color = Color.White,
                    style = Stroke(width = sx(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val innerEdges = Path().apply {
                    moveTo(sx(9f), sy(17f))
                    lineTo(sx(28f), sy(28f))
                    lineTo(sx(47f), sy(17f))
                }
                drawPath(
                    path = innerEdges,
                    color = Color.White.copy(alpha = 0.72f),
                    style = Stroke(width = sx(2.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(sx(28f), sy(28f)),
                    end = Offset(sx(28f), sy(50f)),
                    strokeWidth = sx(2.5f),
                    cap = StrokeCap.Round
                )

                val playPath = Path().apply {
                    moveTo(sx(24f), sy(21.5f))
                    lineTo(sx(36f), sy(28f))
                    lineTo(sx(24f), sy(34.5f))
                    close()
                }
                drawPath(path = playPath, color = BrandTeal)
            }
        }
    }
}

@Composable
fun BuildBoxScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    countBadge: Int? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leading != null) {
                leading()
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (countBadge != null && countBadge > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$countBadge",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions
        )
    }
}

@Composable
fun BuildBoxSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    searchContentDescription: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier
) {
    val extended = BuildBoxTheme.extended
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = searchContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (value.isNotBlank()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = clearContentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = extended.surfaceLowest,
            unfocusedContainerColor = extended.surfaceLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            unfocusedBorderColor = extended.outlineVariant.copy(alpha = 0.65f)
        )
    )
}

@Composable
fun ProjectIconBadge(
    iconKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val extended = BuildBoxTheme.extended
    val (bgColor, iconColor, iconVector) = when (iconKey) {
        "storefront" -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.Storefront
        )
        "partly_cloudy_day" -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.WbSunny
        )
        "checklist" -> Triple(
            extended.warningBg,
            extended.onWarningBg,
            Icons.Rounded.Checklist
        )
        "flutter_dash" -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.FlutterDash
        )
        "javascript" -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Code
        )
        "android" -> Triple(
            extended.surfaceContainer,
            MaterialTheme.colorScheme.onSurface,
            Icons.Rounded.Android
        )
        "language" -> Triple(
            extended.warningBg,
            extended.onWarningBg,
            Icons.Rounded.Language
        )
        else -> Triple(
            extended.surfaceContainer,
            MaterialTheme.colorScheme.onSurface,
            Icons.Rounded.CloudDownload
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun BuildStatusBadge(status: BuildStatus, isArabic: Boolean = true) {
    val extended = BuildBoxTheme.extended
    val infiniteTransition = rememberInfiniteTransition(label = "spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    val (bg, fg, icon, label) = when (status) {
        BuildStatus.SUCCESS -> Quad(
            extended.successBg,
            extended.onSuccessBg,
            Icons.Rounded.CheckCircle,
            if (isArabic) "ناجح" else "Success"
        )
        BuildStatus.RUNNING -> Quad(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.Sync,
            if (isArabic) "جاري البناء" else "Building"
        )
        BuildStatus.FAILED -> Quad(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.Error,
            if (isArabic) "فشل" else "Failed"
        )
        BuildStatus.CANCELLED -> Quad(
            extended.surfaceContainer,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.Error,
            if (isArabic) "ملغى" else "Cancelled"
        )
    }

    Surface(
        shape = CircleShape,
        color = bg,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = label
            if (status == BuildStatus.RUNNING) {
                liveRegion = LiveRegionMode.Polite
            }
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier
                    .size(14.dp)
                    .then(if (status == BuildStatus.RUNNING) Modifier.rotate(angle) else Modifier)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun BuildBoxBottomBar(
    selectedTab: BottomTab,
    strings: BuildBoxStrings,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = BuildBoxTheme.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = extended.surfaceLowest,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.8.dp, color = extended.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = strings.home,
                    selected = selectedTab == BottomTab.HOME,
                    selectedIcon = Icons.Rounded.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    testTag = "nav_home",
                    onClick = { onSelectTab(BottomTab.HOME) },
                    modifier = Modifier.weight(1f).tourTarget("nav_tab_home")
                )
                BottomNavItem(
                    label = strings.projects,
                    selected = selectedTab == BottomTab.PROJECTS,
                    selectedIcon = Icons.Rounded.FolderOpen,
                    unselectedIcon = Icons.Outlined.FolderOpen,
                    testTag = "nav_projects",
                    onClick = { onSelectTab(BottomTab.PROJECTS) },
                    modifier = Modifier.weight(1f).tourTarget("nav_tab_projects")
                )
                BottomNavItem(
                    label = strings.pages,
                    selected = selectedTab == BottomTab.PAGES,
                    selectedIcon = Icons.Rounded.Language,
                    unselectedIcon = Icons.Outlined.Language,
                    testTag = "nav_pages",
                    onClick = { onSelectTab(BottomTab.PAGES) },
                    modifier = Modifier.weight(1f).tourTarget("nav_tab_pages")
                )
                BottomNavItem(
                    label = strings.builds,
                    selected = selectedTab == BottomTab.BUILDS,
                    selectedIcon = Icons.Rounded.BuildCircle,
                    unselectedIcon = Icons.Outlined.BuildCircle,
                    testTag = "nav_builds",
                    onClick = { onSelectTab(BottomTab.BUILDS) },
                    modifier = Modifier.weight(1f).tourTarget("nav_tab_builds")
                )
                BottomNavItem(
                    label = strings.settings,
                    selected = selectedTab == BottomTab.SETTINGS,
                    selectedIcon = Icons.Rounded.Settings,
                    unselectedIcon = Icons.Outlined.Settings,
                    testTag = "nav_settings",
                    onClick = { onSelectTab(BottomTab.SETTINGS) },
                    modifier = Modifier.weight(1f).tourTarget("nav_tab_settings")
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = tween(220),
        label = "nav_pill_color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_icon_scale"
    )

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                semanticsSelected = selected
                contentDescription = label
            }
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(pillColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = if (selected) activeColor else inactiveColor,
                modifier = Modifier.size(22.dp).scale(iconScale)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WizardStepHeader(
    step: Int,
    totalSteps: Int = 3,
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit
) {
    val extended = BuildBoxTheme.extended
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = extended.surfaceLow
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("wizard_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "الخطوة $step من $totalSteps",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        val animatedProgress by animateFloatAsState(
            targetValue = step.toFloat() / totalSteps.toFloat(),
            animationSpec = tween(350),
            label = "wizard_progress"
        )
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = extended.surfaceContainer
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val extended = BuildBoxTheme.extended
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pill_btn_scale"
    )
    val useBrandGradient = enabled && containerColor == MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(28.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(54.dp)
            .scale(scale)
            .then(
                if (useBrandGradient) {
                    Modifier.background(
                        brush = Brush.horizontalGradient(
                            listOf(extended.brandGradientStart, extended.brandGradientEnd)
                        ),
                        shape = shape
                    )
                } else Modifier
            ),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (useBrandGradient) Color.Transparent else containerColor,
            contentColor = contentColor,
            disabledContainerColor = extended.surfaceContainer,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (useBrandGradient) 4.dp else 0.dp,
            pressedElevation = 1.dp
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
    ) {
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(imageVector = trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun BuildBoxCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val extended = BuildBoxTheme.extended
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            extended.outlineVariant.copy(alpha = if (extended.isDark) 0.9f else 0.75f)
        },
        animationSpec = tween(220),
        label = "card_border_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.75.dp else 1.dp,
        animationSpec = tween(200),
        label = "card_border_width"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "card_press_scale"
    )
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            onClick = onClick
                        )
                } else Modifier
            )
            .border(BorderStroke(borderWidth, borderColor), shape),
        shape = shape,
        color = extended.surfaceLowest,
        tonalElevation = if (selected) 3.dp else 1.dp,
        shadowElevation = if (extended.isDark) 0.dp else if (selected) 4.dp else 1.5.dp
    ) {
        content()
    }
}
