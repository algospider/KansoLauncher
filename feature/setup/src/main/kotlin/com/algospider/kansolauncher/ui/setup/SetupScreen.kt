package com.algospider.kansolauncher.ui.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.algospider.kansolauncher.ui.theme.BindScrollStateBoundaryHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.formationDirectionalMorph
import com.algospider.kansolauncher.ui.theme.liquidGlass

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SetupScreen(
    prefs: LauncherPrefs,
    systemSnapshot: SystemSnapshot,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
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
            val setupScroll = rememberScrollState()
            BindScrollStateBoundaryHaptics(state = setupScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(setupScroll)
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        formationDirectionalMorph(
                            forward = targetState > initialState,
                            reducedMotion = reducedMotion,
                            slideFraction = 0.20f,
                            speed = animSpeed
                        )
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
                            onRequestUsageAccess = onRequestUsageAccess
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
                            animationSpec = tween(if (reducedMotion) 0 else MotionTokens.scaledMs(180, animSpeed)),
                            label = "setupDotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) GlassTokens.Accent else GlassTokens.TextMuted.copy(alpha = 0.45f),
                            animationSpec = tween(if (reducedMotion) 0 else MotionTokens.scaledMs(180, animSpeed)),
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
                                    haptics.morphCollapse()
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
                                    haptics.morphExpand()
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
