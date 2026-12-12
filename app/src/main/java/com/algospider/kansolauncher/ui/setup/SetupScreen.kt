package com.algospider.kansolauncher.ui.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.liquidGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SetupScreen(
    prefs: LauncherPrefs,
    systemSnapshot: SystemSnapshot,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalKansoHaptics.current
    var step by remember { mutableIntStateOf(0) }
    val activeTheme = if (prefs.amoledPureBlack) GlassThemeMode.AMOLED else prefs.glassTheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .testTag("setup_screen")
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .liquidGlass(
                    cornerRadius = 26.dp,
                    fill = palette.sheetFill,
                    rimGlow = palette.rimGlow,
                    borderWidth = 1.dp,
                    highlightStrength = palette.borderHighlightStrength,
                    innerHighlightAlpha = palette.innerHighlightAlpha
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header strip: Brand emblem + Step counter + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val stroke = (size.minDimension * 0.14f).coerceAtLeast(2f)
                        val inset = stroke / 2f
                        drawArc(
                            color = GlassTokens.TextPrimary,
                            startAngle = -55f,
                            sweepAngle = 295f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = androidx.compose.ui.geometry.Size(
                                size.minDimension - stroke,
                                size.minDimension - stroke
                            ),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawCircle(
                            color = palette.rimGlow,
                            radius = size.minDimension * 0.17f,
                            center = center
                        )
                    }
                    Text(
                        text = "KANSO · STEP ${step + 1} / 3",
                        color = GlassTokens.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Text(
                    text = "Skip",
                    color = GlassTokens.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(role = Role.Button) {
                            haptics.tap()
                            onFinish()
                        }
                        .testTag("setup_skip_button")
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            GlassHairline()

            // Main animated step content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(80)) togetherWith fadeOut(tween(80))
                        } else {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(tween(220)) { dir * it / 4 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(180)) { -dir * it / 4 } + fadeOut(tween(150)))
                        }
                    },
                    label = "setupStepTransition"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> SetupAppearanceStep(
                            prefs = prefs,
                            activeTheme = activeTheme,
                            rimGlow = palette.rimGlow,
                            onUpdatePrefs = onUpdatePrefs
                        )
                        1 -> SetupSystemBridgesStep(
                            systemSnapshot = systemSnapshot,
                            onRequestDefaultHome = onRequestDefaultHome,
                            onRequestAllFilesAccess = onRequestAllFilesAccess,
                            onOpenAccessibilitySettings = onOpenAccessibilitySettings
                        )
                        else -> SetupGesturesStep(rimGlow = palette.rimGlow)
                    }
                }
            }

            GlassHairline()

            // Footer: Step indicator dots + Back / Next-Finish controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 20.dp else 6.dp,
                            animationSpec = tween(if (reducedMotion) 0 else 180),
                            label = "setupDotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) GlassTokens.Accent else GlassTokens.TextMuted.copy(alpha = 0.45f),
                            animationSpec = tween(if (reducedMotion) 0 else 180),
                            label = "setupDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(palette.subtlePillFill)
                                .clickable(role = Role.Button) {
                                    haptics.tap()
                                    step -= 1
                                }
                                .testTag("setup_back_button")
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Back",
                                color = GlassTokens.TextSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    val isLast = step == 2
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(GlassTokens.Accent)
                            .clickable(role = Role.Button) {
                                if (isLast) {
                                    haptics.confirm()
                                    onFinish()
                                } else {
                                    haptics.threshold()
                                    step += 1
                                }
                            }
                            .testTag(if (isLast) "setup_finish_button" else "setup_next_button")
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isLast) "Enter Kanso" else "Continue",
                            color = GlassTokens.AccentOnFill,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupAppearanceStep(
    prefs: LauncherPrefs,
    activeTheme: GlassThemeMode,
    rimGlow: Color,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    var lastBucket by remember { mutableIntStateOf(-1) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Liquid Glass clarity, tuned for focus.",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            Text(
                text = "Pick your surface finish, transparency, and Dock curve right over your wallpaper.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        // Theme selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Glass Surface",
                color = GlassTokens.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        cornerRadius = 14.dp,
                        fill = palette.panelFill,
                        rimGlow = rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.8.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.8f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlassThemeMode.entries.forEach { mode ->
                    val selected = mode == activeTheme
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_theme_${mode.id}")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                            .clickable(role = Role.Tab) {
                                haptics.threshold()
                                onUpdatePrefs {
                                    it.copy(
                                        glassTheme = mode,
                                        amoledPureBlack = mode == GlassThemeMode.AMOLED
                                    )
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (activeTheme != GlassThemeMode.AMOLED) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val pct = (prefs.glassTransparency * 100f).roundToInt()
                Text(
                    text = "Glass Transparency ($pct%)",
                    color = GlassTokens.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Slider(
                    value = prefs.glassTransparency,
                    onValueChange = { next ->
                        val bucket = (next * 20f).roundToInt()
                        if (bucket != lastBucket) {
                            lastBucket = bucket
                            haptics.tick()
                        }
                        onUpdatePrefs { it.copy(glassTransparency = next.coerceIn(0f, 1f)) }
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("setup_transparency_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = GlassTokens.Accent,
                        activeTrackColor = GlassTokens.Accent,
                        inactiveTrackColor = GlassTokens.DividerHairline
                    )
                )
            }
        }

        // Dock curve silhouette preset picker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Curved Dock Profile (-100% to +100%)",
                color = GlassTokens.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    Triple("Arch", 0.70f, "setup_curve_arch"),
                    Triple("Flat", 0.0f, "setup_curve_flat"),
                    Triple("Bowl", -0.75f, "setup_curve_bowl")
                )
                presets.forEach { (label, targetCurve, tag) ->
                    val isSelected = kotlin.math.abs(prefs.dockCurveStrength - targetCurve) < 0.22f
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tag)
                            .liquidGlass(
                                cornerRadius = 14.dp,
                                fill = if (isSelected) GlassTokens.AccentSubtle else palette.panelFill,
                                rimGlow = if (isSelected) GlassTokens.Accent else rimGlow.copy(alpha = 0.5f),
                                borderWidth = if (isSelected) 1.dp else 0.75.dp,
                                highlightStrength = if (isSelected) 1.15f else 0.7f,
                                innerHighlightAlpha = 0.14f
                            )
                            .clickable(role = Role.Button) {
                                haptics.threshold()
                                onUpdatePrefs { it.copy(dockCurveStrength = targetCurve) }
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .padding(horizontal = 6.dp)
                        ) {
                            val midY = size.height / 2f
                            val ctrlY = midY - (targetCurve * size.height * 0.42f)
                            val path = Path().apply {
                                moveTo(0f, midY)
                                quadraticTo(size.width / 2f, ctrlY, size.width, midY)
                            }
                            drawPath(
                                path = path,
                                color = if (isSelected) GlassTokens.Accent else GlassTokens.TextSecondary,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = label,
                            color = if (isSelected) GlassTokens.Accent else GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupSystemBridgesStep(
    systemSnapshot: SystemSnapshot,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val haptics = LocalKansoHaptics.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Connect Android system bridges",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            Text(
                text = "Optional permissions that unlock instant Home return, pinned shortcuts, Finder storage, and swipe-down shade.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        SetupBridgeCard(
            icon = Icons.Rounded.Home,
            title = "Default Home Launcher",
            subtitle = if (systemSnapshot.isDefaultHome) {
                "Kanso holds ROLE_HOME — app shortcuts active"
            } else {
                "Set Kanso as Home for shortcuts & 1-tap Home navigation"
            },
            actionText = if (systemSnapshot.isDefaultHome) "Active" else "Set Home",
            isGranted = systemSnapshot.isDefaultHome,
            modifier = Modifier.testTag("setup_home_role"),
            onClick = {
                haptics.tap()
                onRequestDefaultHome()
            }
        )

        SetupBridgeCard(
            icon = Icons.Rounded.FolderOpen,
            title = "Finder Storage Access",
            subtitle = if (systemSnapshot.hasAllFilesAccess) {
                "Full storage ready in floating Finder"
            } else {
                "Allow All Files access so Finder browses internal storage cleanly"
            },
            actionText = if (systemSnapshot.hasAllFilesAccess) "Granted" else "Allow",
            isGranted = systemSnapshot.hasAllFilesAccess,
            modifier = Modifier.testTag("setup_all_files"),
            onClick = {
                haptics.tap()
                onRequestAllFilesAccess()
            }
        )

        SetupBridgeCard(
            icon = Icons.Rounded.AccessibilityNew,
            title = "Swipe-Down Notification Shade",
            subtitle = if (systemSnapshot.accessibilityShadeEnabled) {
                "Active — swipe down pulls notifications cleanly"
            } else {
                "Optional service. On Android 13+, App Info → ⋮ → Allow restricted settings if grayed out."
            },
            actionText = if (systemSnapshot.accessibilityShadeEnabled) "Active" else "Enable",
            isGranted = systemSnapshot.accessibilityShadeEnabled,
            modifier = Modifier.testTag("setup_shade_helper"),
            onClick = {
                haptics.tap()
                onOpenAccessibilitySettings()
            }
        )
    }
}

@Composable
private fun SetupGesturesStep(rimGlow: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Three fast ways to glide around",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            Text(
                text = "No cluttered icons or hidden drawers — every flow starts cleanly from the Home canvas.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        SetupGestureRow(
            icon = Icons.Rounded.TouchApp,
            rimGlow = rimGlow,
            title = "Roll Dock & Drag Curve Handle",
            detail = "Slide the horizontal wheel to zoom any app; drag the small pill handle up/down to reshape `-100%` bowl to `+100%` arch."
        )

        SetupGestureRow(
            icon = Icons.Rounded.Search,
            rimGlow = rimGlow,
            title = "Swipe Up Anywhere → Spotlight",
            detail = "Always opens Spotlight — even if Dock buttons are hidden — with inline math (`24*15%`), units, and `>` commands."
        )

        SetupGestureRow(
            icon = Icons.Rounded.Tune,
            rimGlow = rimGlow,
            title = "Double-Tap Wallpaper → Settings",
            detail = "Double-tap any open wallpaper area (or type `>kanso`) for grouped Glass, Dock Height (`Bottom`–`Top`), and Finder controls."
        )
    }
}

@Composable
private fun SetupBridgeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String,
    isGranted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(
                cornerRadius = 16.dp,
                fill = palette.panelFill,
                rimGlow = if (isGranted) GlassTokens.Live else palette.rimGlow.copy(alpha = 0.6f),
                borderWidth = 0.8.dp,
                highlightStrength = palette.borderHighlightStrength * 0.8f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.7f
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isGranted) GlassTokens.Live else GlassTokens.Accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(if (isGranted) GlassTokens.Live.copy(alpha = 0.16f) else GlassTokens.AccentSubtle)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = actionText,
                color = if (isGranted) GlassTokens.Live else GlassTokens.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SetupGestureRow(
    icon: ImageVector,
    rimGlow: Color,
    title: String,
    detail: String
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                cornerRadius = 16.dp,
                fill = palette.panelFill,
                rimGlow = rimGlow.copy(alpha = 0.5f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.75f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.65f
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(GlassTokens.AccentSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GlassTokens.Accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = detail,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}
