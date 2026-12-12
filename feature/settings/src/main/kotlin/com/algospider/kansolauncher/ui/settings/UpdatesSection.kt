package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.domain.UpdateChecker
import com.algospider.kansolauncher.ui.components.SettingsGroupCard
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
internal fun UpdatesGroupCard(
    currentVersionName: String,
    updateState: UpdateCheckState,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onInstallReadyUpdate: () -> Unit,
    onOpenLatestReleasePage: () -> Unit,
    onDismissUpdateState: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    SettingsGroupCard(title = "Updates & About") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdateAlt,
                    contentDescription = null,
                    tint = when (updateState) {
                        is UpdateCheckState.UpdateAvailable,
                        is UpdateCheckState.ReadyToInstall -> GlassTokens.Live
                        is UpdateCheckState.Error -> GlassTokens.Danger
                        else -> GlassTokens.Accent
                    },
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Kanso Launcher v$currentVersionName",
                        color = GlassTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    val statusSubtitle = when (updateState) {
                        UpdateCheckState.Idle -> "Check GitHub Releases for newer signed APK builds"
                        UpdateCheckState.Checking -> "Checking github.com/algospider/KansoLauncher…"
                        is UpdateCheckState.UpToDate -> "You are running the latest release (v${updateState.currentVersion})"
                        is UpdateCheckState.UpdateAvailable -> {
                            val sizeLabel = UpdateChecker.formatApkSize(updateState.release.apkSizeBytes)
                            if (sizeLabel.isNotEmpty()) {
                                "${updateState.release.tagName} available · $sizeLabel"
                            } else {
                                "${updateState.release.tagName} available on GitHub"
                            }
                        }
                        is UpdateCheckState.Downloading ->
                            "Downloading ${updateState.release.tagName} (${updateState.progressPct}%)…"
                        is UpdateCheckState.ReadyToInstall ->
                            "${updateState.release.tagName} verified · Ready to install"
                        is UpdateCheckState.Error -> updateState.message
                    }
                    Text(
                        text = statusSubtitle,
                        color = when (updateState) {
                            is UpdateCheckState.Error -> GlassTokens.Danger
                            is UpdateCheckState.UpdateAvailable,
                            is UpdateCheckState.ReadyToInstall,
                            is UpdateCheckState.UpToDate -> GlassTokens.Live
                            else -> GlassTokens.TextSecondary
                        },
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            if (updateState is UpdateCheckState.UpToDate || updateState is UpdateCheckState.Error) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear update status",
                    tint = GlassTokens.TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(role = Role.Button) {
                            haptics.tap()
                            onDismissUpdateState()
                        }
                )
            }
        }

        if (updateState is UpdateCheckState.Downloading) {
            LinearProgressIndicator(
                progress = { (updateState.progressPct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = GlassTokens.Accent,
                trackColor = palette.panelFill
            )
        }

        val releaseNotes = when (updateState) {
            is UpdateCheckState.UpdateAvailable -> updateState.release.notes
            is UpdateCheckState.ReadyToInstall -> updateState.release.notes
            else -> ""
        }
        if (releaseNotes.isNotBlank()) {
            Text(
                text = releaseNotes,
                color = GlassTokens.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        cornerRadius = 12.dp,
                        fill = palette.panelFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.35f),
                        borderWidth = 0.7.dp,
                        highlightStrength = 0.6f,
                        innerHighlightAlpha = 0.06f
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (updateState) {
                is UpdateCheckState.UpdateAvailable -> {
                    UpdateActionButton(
                        icon = Icons.Rounded.Download,
                        label = if (!updateState.release.apkDownloadUrl.isNullOrBlank()) {
                            "Download APK"
                        } else {
                            "View Release"
                        },
                        emphasized = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_update_download"),
                        onClick = onDownloadAndInstallUpdate
                    )
                }
                is UpdateCheckState.ReadyToInstall -> {
                    UpdateActionButton(
                        icon = Icons.Rounded.CheckCircle,
                        label = "Install APK",
                        emphasized = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_update_install"),
                        onClick = onInstallReadyUpdate
                    )
                }
                else -> {
                    UpdateActionButton(
                        icon = Icons.Rounded.Refresh,
                        label = if (updateState is UpdateCheckState.Checking) "Checking…" else "Check for Updates",
                        emphasized = false,
                        enabled = updateState !is UpdateCheckState.Checking &&
                            updateState !is UpdateCheckState.Downloading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_check_updates"),
                        onClick = onCheckForUpdates
                    )
                }
            }

            UpdateActionButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                label = "GitHub",
                emphasized = false,
                modifier = Modifier.testTag("settings_update_github"),
                onClick = onOpenLatestReleasePage
            )
        }
    }
}

@Composable
private fun UpdateActionButton(
    icon: ImageVector,
    label: String,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    !enabled -> palette.panelFill.copy(alpha = 0.45f)
                    emphasized -> GlassTokens.Accent
                    else -> GlassTokens.AccentSubtle
                }
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (emphasized) GlassTokens.AccentOnFill else GlassTokens.Accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            color = if (emphasized) GlassTokens.AccentOnFill else GlassTokens.Accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

