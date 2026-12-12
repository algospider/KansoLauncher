package com.algospider.kansolauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.SheetLiquidDragHandle
import com.algospider.kansolauncher.ui.theme.BindScrollStateBoundaryHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsSheet(
    prefs: LauncherPrefs,
    hiddenApps: List<AppEntry>,
    systemSnapshot: SystemSnapshot,
    updateState: UpdateCheckState,
    currentVersionName: String,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onOpenDockManager: () -> Unit,
    onRestoreHiddenApp: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onInstallReadyUpdate: () -> Unit,
    onOpenLatestReleasePage: () -> Unit,
    onDismissUpdateState: () -> Unit,
    onOpenSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalKansoHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetFill,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("settings_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            val settingsScroll = rememberScrollState()
            BindScrollStateBoundaryHaptics(state = settingsScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(settingsScroll)
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = MotionTokens.scaledStiffness(340f, animSpeed)
                                )
                            )
                        }
                    )
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Kanso Settings",
                        color = GlassTokens.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(GlassTokens.AccentSubtle)
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .testTag("settings_done_button")
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Done",
                            color = GlassTokens.Accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "Swipe up/down Spotlight · Double-tap wallpaper Settings · >kanso · >finder",
                    color = GlassTokens.TextSecondary,
                    fontSize = 12.sp
                )
                GlassHairline()

                val activeTheme = if (prefs.amoledPureBlack) GlassThemeMode.AMOLED else prefs.glassTheme

                // Group 1: Glass & Transparency
                SettingsGlassSection(
                    prefs = prefs,
                    activeTheme = activeTheme,
                    systemSnapshot = systemSnapshot,
                    onUpdatePrefs = onUpdatePrefs
                )

                SettingsDockSection(
                    prefs = prefs,
                    onUpdatePrefs = onUpdatePrefs,
                    onOpenDockManager = onOpenDockManager
                )

                SettingsSpotlightAndFinderSection(
                    prefs = prefs,
                    onUpdatePrefs = onUpdatePrefs
                )

                SettingsGesturesAndSystemSection(
                    prefs = prefs,
                    systemSnapshot = systemSnapshot,
                    onUpdatePrefs = onUpdatePrefs,
                    onRequestDefaultHome = onRequestDefaultHome,
                    onRequestUsageAccess = onRequestUsageAccess,
                    onOpenSetup = onOpenSetup
                )

                // Group 5: Updates & About
                UpdatesGroupCard(
                    currentVersionName = currentVersionName,
                    updateState = updateState,
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                    onInstallReadyUpdate = onInstallReadyUpdate,
                    onOpenLatestReleasePage = onOpenLatestReleasePage,
                    onDismissUpdateState = onDismissUpdateState
                )

                AnimatedVisibility(
                    visible = hiddenApps.isNotEmpty(),
                    enter = expandVertically() + fadeIn(tween(MotionTokens.scaledMs(180, animSpeed))),
                    exit = shrinkVertically() + fadeOut(tween(MotionTokens.scaledMs(140, animSpeed)))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassHairline()
                        Text(
                            text = "Hidden apps (${hiddenApps.size} — tap to restore)",
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hiddenApps.forEach { ha ->
                                Box(
                                    modifier = Modifier
                                        .liquidGlass(
                                            cornerRadius = 99.dp,
                                            fill = GlassTokens.AccentSubtle,
                                            rimGlow = palette.rimGlow,
                                            borderWidth = 0.75.dp,
                                            highlightStrength = 0.8f,
                                            innerHighlightAlpha = 0.1f
                                        )
                                        .clickable(role = Role.Button) {
                                            haptics.morphExpand()
                                            onRestoreHiddenApp(ha.key)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = ha.label,
                                        color = GlassTokens.Accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

