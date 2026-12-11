package com.algospider.kansolauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.data.AppEntry
import com.algospider.kansolauncher.data.LauncherPrefs
import com.algospider.kansolauncher.data.PackageCatalog
import com.algospider.kansolauncher.ui.theme.GlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(
    target: AppEntry,
    prefs: LauncherPrefs,
    onUpdatePrefs: (LauncherPrefs) -> Unit,
    onDismiss: () -> Unit,
    context: android.content.Context
) {
    val pinnedIdx = prefs.pinnedKeys.indexOf(target.key)
    val isPinned = pinnedIdx >= 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = GlassTokens.SheetGlassFill,
        scrimColor = Color.Black.copy(alpha = 0.56f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(target.label, color = GlassTokens.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(target.packageName, color = GlassTokens.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            GlassHairline()

            if (isPinned && pinnedIdx > 0) {
                SheetActionRow("Move Up on Home") {
                    val next = prefs.pinnedKeys.toMutableList().apply {
                        val item = removeAt(pinnedIdx)
                        add(pinnedIdx - 1, item)
                    }
                    onUpdatePrefs(prefs.copy(pinnedKeys = next))
                    onDismiss()
                }
            }
            if (isPinned && pinnedIdx < prefs.pinnedKeys.lastIndex) {
                SheetActionRow("Move Down on Home") {
                    val next = prefs.pinnedKeys.toMutableList().apply {
                        val item = removeAt(pinnedIdx)
                        add(pinnedIdx + 1, item)
                    }
                    onUpdatePrefs(prefs.copy(pinnedKeys = next))
                    onDismiss()
                }
            }
            SheetActionRow(if (isPinned) "Unpin from Home" else "Pin to Home") {
                val nextPinned = if (isPinned) prefs.pinnedKeys.filter { it != target.key } else prefs.pinnedKeys + target.key
                onUpdatePrefs(prefs.copy(pinnedKeys = nextPinned))
                onDismiss()
            }
            SheetActionRow("App Info") {
                PackageCatalog.openAppInfo(context, target.packageName)
                onDismiss()
            }
            SheetActionRow("Hide from Kanso") {
                onUpdatePrefs(
                    prefs.copy(
                        pinnedKeys = prefs.pinnedKeys.filter { it != target.key },
                        hiddenKeys = prefs.hiddenKeys + target.key
                    )
                )
                onDismiss()
            }
            SheetActionRow("Uninstall", textColor = GlassTokens.Danger, showDivider = false) {
                PackageCatalog.requestUninstall(context, target.packageName)
                onDismiss()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: LauncherPrefs,
    allApps: List<AppEntry>,
    onUpdatePrefs: (LauncherPrefs) -> Unit,
    onDismiss: () -> Unit
) {
    val hiddenApps = allApps.filter { it.key in prefs.hiddenKeys }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = GlassTokens.SheetGlassFill,
        scrimColor = Color.Black.copy(alpha = 0.56f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Kanso Settings", color = GlassTokens.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Swipe up for search · Swipe down for shade · Double-tap or >kanso for settings",
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
            GlassHairline()

            SettingToggleRow(
                title = "Frosted wallpaper glass",
                subtitle = "Hardware blur behind Search drawer & sheets",
                checked = prefs.glassBlurEnabled && !prefs.amoledPureBlack,
                onCheckedChange = {
                    onUpdatePrefs(prefs.copy(glassBlurEnabled = it, amoledPureBlack = false))
                }
            )
            SettingToggleRow(
                title = "Pure AMOLED Black",
                subtitle = "Zero wallpaper distraction on OLED display",
                checked = prefs.amoledPureBlack,
                onCheckedChange = { onUpdatePrefs(prefs.copy(amoledPureBlack = it)) }
            )
            if (!prefs.amoledPureBlack) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Wallpaper Scrim (${(prefs.scrimStrength * 100).toInt()}%)",
                        color = GlassTokens.TextPrimary,
                        fontSize = 14.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Slider(
                        value = prefs.scrimStrength,
                        onValueChange = { onUpdatePrefs(prefs.copy(scrimStrength = it)) },
                        valueRange = 0.15f..0.95f,
                        colors = SliderDefaults.colors(
                            thumbColor = GlassTokens.Accent,
                            activeTrackColor = GlassTokens.Accent
                        )
                    )
                }
            }
            SettingToggleRow(
                title = "Auto-launch single search match",
                subtitle = "Launch immediately when 1 app remains (2+ chars)",
                checked = prefs.autoLaunchSingleMatch,
                onCheckedChange = { onUpdatePrefs(prefs.copy(autoLaunchSingleMatch = it)) }
            )
            SettingToggleRow(
                title = "Auto-open keyboard on swipe up",
                subtitle = "Start typing right away in drawer",
                checked = prefs.autoOpenKeyboard,
                onCheckedChange = { onUpdatePrefs(prefs.copy(autoOpenKeyboard = it)) }
            )
            SettingToggleRow(
                title = "Show AirBridge status pill",
                subtitle = "Live wireless Mac sync pill under date",
                checked = prefs.showAirBridgePill,
                onCheckedChange = { onUpdatePrefs(prefs.copy(showAirBridgePill = it)) }
            )
            if (hiddenApps.isNotEmpty()) {
                GlassHairline()
                Text("Hidden apps (tap to restore)", color = GlassTokens.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hiddenApps.take(4).forEach { ha ->
                        TextButton(onClick = { onUpdatePrefs(prefs.copy(hiddenKeys = prefs.hiddenKeys - ha.key)) }) {
                            Text(ha.label, color = GlassTokens.Accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    textColor: Color = GlassTokens.TextPrimary,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    Text(
        text = label,
        color = textColor,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
    )
    if (showDivider) GlassHairline()
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = GlassTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = GlassTokens.TextSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GlassTokens.AccentOnFill,
                checkedTrackColor = GlassTokens.Accent
            )
        )
    }
}
