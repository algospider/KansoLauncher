package com.algospider.kansolauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.IconPackInfo
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.KansoModalSheet
import com.algospider.kansolauncher.ui.components.SettingsGroupCard
import com.algospider.kansolauncher.ui.components.SystemActionRow
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.formationDirectionalMorph

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: LauncherPrefs,
    hiddenApps: List<AppEntry>,
    systemSnapshot: SystemSnapshot,
    updateState: UpdateCheckState,
    currentVersionName: String,
    installedIconPacks: List<IconPackInfo>,
    initialSection: SettingsSection = SettingsSection.HUB,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onOpenDockManager: () -> Unit,
    onRestoreHiddenApp: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit = {},
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onInstallReadyUpdate: () -> Unit,
    onOpenLatestReleasePage: () -> Unit,
    onDismissUpdateState: () -> Unit,
    onOpenSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val animSpeed = LocalAnimationSpeed.current
    val reducedMotion = LocalReducedMotion.current
    val activeTheme = if (prefs.amoledPureBlack) GlassThemeMode.AMOLED else prefs.glassTheme
    var activeSection by rememberSaveable(initialSection) { mutableStateOf(initialSection) }
    val scrollState = rememberScrollState()

    LaunchedEffect(activeSection) {
        scrollState.scrollTo(0)
    }

    KansoModalSheet(onDismissRequest = onDismiss) {
        BackHandler(enabled = activeSection != SettingsSection.HUB) {
            haptics.morphCollapse()
            activeSection = SettingsSection.HUB
        }
        BackHandler(enabled = activeSection == SettingsSection.HUB, onBack = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
                .testTag("kanso_settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsPageHeader(
                section = activeSection,
                onBackToHub = { activeSection = SettingsSection.HUB },
                onDismiss = onDismiss
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(bottom = 8.dp)
            ) {
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = {
                        val forward = targetState != SettingsSection.HUB
                        formationDirectionalMorph(
                            forward = forward,
                            reducedMotion = reducedMotion,
                            speed = animSpeed
                        )
                    },
                    label = "settingsSectionMorph"
                ) { section ->
                    when (section) {
                        SettingsSection.HUB -> SettingsHubOverview(
                            prefs = prefs,
                            activeTheme = activeTheme,
                            hiddenApps = hiddenApps,
                            systemSnapshot = systemSnapshot,
                            updateState = updateState,
                            currentVersionName = currentVersionName,
                            onSelectSection = { activeSection = it }
                        )

                        SettingsSection.APPEARANCE -> SettingsGlassSection(
                            prefs = prefs,
                            activeTheme = activeTheme,
                            systemSnapshot = systemSnapshot,
                            installedIconPacks = installedIconPacks,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsSection.DOCK -> SettingsDockSection(
                            prefs = prefs,
                            onUpdatePrefs = onUpdatePrefs,
                            onOpenDockManager = onOpenDockManager
                        )

                        SettingsSection.SEARCH_FINDER -> SettingsSpotlightAndFinderSection(
                            prefs = prefs,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsSection.GESTURES -> SettingsGesturesAndSystemSection(
                            prefs = prefs,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsSection.PERMISSIONS -> SettingsPermissionsAndHiddenSection(
                            prefs = prefs,
                            hiddenApps = hiddenApps,
                            systemSnapshot = systemSnapshot,
                            onUpdatePrefs = onUpdatePrefs,
                            onRequestDefaultHome = onRequestDefaultHome,
                            onRequestAllFilesAccess = onRequestAllFilesAccess,
                            onRequestUsageAccess = onRequestUsageAccess,
                            onRequestNotificationAccess = onRequestNotificationAccess,
                            onRestoreHiddenApp = onRestoreHiddenApp,
                            onOpenSetup = onOpenSetup
                        )

                        SettingsSection.GUIDE -> KansoGuidePage(
                            systemSnapshot = systemSnapshot,
                            onRequestDefaultHome = onRequestDefaultHome,
                            onRequestAllFilesAccess = onRequestAllFilesAccess,
                            onRequestUsageAccess = onRequestUsageAccess,
                            onRequestNotificationAccess = onRequestNotificationAccess,
                            onOpenSetup = onOpenSetup
                        )

                        SettingsSection.UPDATES -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            UpdatesGroupCard(
                                currentVersionName = currentVersionName,
                                updateState = updateState,
                                onCheckForUpdates = onCheckForUpdates,
                                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                                onInstallReadyUpdate = onInstallReadyUpdate,
                                onOpenLatestReleasePage = onOpenLatestReleasePage,
                                onDismissUpdateState = onDismissUpdateState
                            )
                            SettingsGroupCard(title = "Support & Onboarding") {
                                SystemActionRow(
                                    icon = Icons.Rounded.AutoStories,
                                    title = "Kanso Guide & Help",
                                    subtitle = "Gestures, Spotlight >commands, Finder & troubleshooting",
                                    actionLabel = "Open",
                                    isActive = false,
                                    onClick = {
                                        haptics.morphExpand()
                                        activeSection = SettingsSection.GUIDE
                                    }
                                )
                                GlassHairline()
                                SystemActionRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Replay Welcome Setup",
                                    subtitle = "Open the 3-step appearance, permissions & gesture walkthrough",
                                    actionLabel = "Open",
                                    isActive = false,
                                    onClick = {
                                        haptics.tap()
                                        onOpenSetup()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
