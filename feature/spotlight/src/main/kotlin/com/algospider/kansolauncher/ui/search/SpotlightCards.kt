package com.algospider.kansolauncher.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.CommandSpec
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SpotlightEvalResult
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotlightQuickRecentsStrip(
    recentApps: List<AppEntry>,
    iconCache: AppIconResolver,
    onLaunchApp: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Recent",
            color = GlassTokens.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
            recentApps.forEach { app ->
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale = rememberPressScale(interactionSource)
                var bounds by remember { mutableStateOf<LaunchBounds?>(null) }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (pressed) GlassTokens.AccentSubtle else Color.Transparent)
                        .onGloballyPositioned { coords ->
                            val r = coords.boundsInWindow()
                            bounds = LaunchBounds(
                                r.left.roundToInt(),
                                r.top.roundToInt(),
                                r.right.roundToInt(),
                                r.bottom.roundToInt()
                            )
                        }
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onLaunchApp(app, bounds) },
                            onLongClick = { onAppLongClick(app) }
                        )
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AppIconBadge(
                        app = app,
                        iconCache = iconCache,
                        size = 42.dp,
                        cornerRadius = 11.dp
                    )
                    Text(
                        text = app.label,
                        color = GlassTokens.TextPrimary.copy(alpha = 0.92f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            repeat((5 - recentApps.size).coerceAtLeast(0)) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun EvalResultCard(
    result: SpotlightEvalResult,
    selected: Boolean,
    showReturnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val selectionBorder = if (selected) GlassTokens.Accent.copy(alpha = 0.65f) else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .kansoGlass(
                role = GlassSurfaceRole.Elevated,
                cornerRadius = KansoRadii.Input,
                active = selected
            )
            .border(1.dp, selectionBorder, RoundedCornerShape(KansoRadii.Input))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val swatch = result.swatchArgb
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(swatch))
                    .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = GlassTokens.Accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "= ${result.displayValue}",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = "${result.expressionLabel}  ·  Tap to copy",
                color = GlassTokens.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showReturnHint) {
            ReturnKeycapPill()
        }
    }
}

@Composable
internal fun CommandRow(
    command: CommandSpec,
    selected: Boolean,
    showReturnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val icon = remember(command.id) { commandIcon(command.id) }
    val rowBg = if (selected) palette.rimGlow.copy(alpha = 0.16f) else Color.Transparent
    val rowBorder = if (selected) palette.rimGlow.copy(alpha = 0.34f) else Color.Transparent
    val tint = if (command.id == QuickCommandId.KANSO_SETTINGS || command.id == QuickCommandId.FINDER) {
        GlassTokens.Accent
    } else {
        GlassTokens.Live
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(12.dp))
                .background(rowBg)
                .border(0.75.dp, rowBorder, RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = command.title,
                    color = tint,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = command.subtitle,
                    color = GlassTokens.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showReturnHint) {
                ReturnKeycapPill()
            }
        }
        GlassHairline()
    }
}

@Composable
internal fun WebSearchRow(
    query: String,
    selected: Boolean,
    showReturnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalKansoHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val selectionBorder = if (selected) GlassTokens.Accent.copy(alpha = 0.65f) else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .kansoGlass(
                role = GlassSurfaceRole.Panel,
                cornerRadius = KansoRadii.Input,
                active = selected
            )
            .border(1.dp, selectionBorder, RoundedCornerShape(KansoRadii.Input))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ArrowOutward,
            contentDescription = null,
            tint = GlassTokens.Accent,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = "Search web for \"$query\"",
            color = GlassTokens.Accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showReturnHint) {
            ReturnKeycapPill()
        }
    }
}

@Composable
private fun ReturnKeycapPill() {
    Box(
        modifier = Modifier
            .kansoGlass(
                role = GlassSurfaceRole.Pill,
                cornerRadius = KansoRadii.Badge
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "↵",
            color = GlassTokens.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun commandIcon(id: QuickCommandId): ImageVector = when (id) {
    QuickCommandId.KANSO_SETTINGS -> Icons.Rounded.Tune
    QuickCommandId.KANSO_GUIDE -> Icons.Rounded.AutoStories
    QuickCommandId.DOCK_MANAGER -> Icons.Rounded.ViewCarousel
    QuickCommandId.CHECK_UPDATES -> Icons.Rounded.SystemUpdateAlt
    QuickCommandId.FINDER -> Icons.Rounded.Folder
    QuickCommandId.DEFAULT_HOME -> Icons.Rounded.Home
    QuickCommandId.TORCH_TOGGLE -> Icons.Rounded.FlashlightOn
    QuickCommandId.PRIVATE_SPACE_TOGGLE -> Icons.Rounded.Lock
    QuickCommandId.NOTIFICATION_ACCESS -> Icons.Rounded.NotificationsActive
    QuickCommandId.MEDIA_PLAY_PAUSE -> Icons.Rounded.MusicNote
    QuickCommandId.MEDIA_NEXT -> Icons.Rounded.SkipNext
    QuickCommandId.TIMER -> Icons.Rounded.Timer
    QuickCommandId.WIFI -> Icons.Rounded.Wifi
    QuickCommandId.BLUETOOTH -> Icons.Rounded.Bluetooth
    QuickCommandId.VOLUME_PANEL -> Icons.AutoMirrored.Rounded.VolumeUp
    QuickCommandId.DISPLAY -> Icons.Rounded.Brightness6
    QuickCommandId.WALLPAPER -> Icons.Rounded.Wallpaper
    QuickCommandId.BATTERY -> Icons.Rounded.BatteryChargingFull
    QuickCommandId.STORAGE -> Icons.Rounded.Storage
    QuickCommandId.ALARMS -> Icons.Rounded.Alarm
    QuickCommandId.SYSTEM_SETTINGS -> Icons.Rounded.Settings
    QuickCommandId.AIRBRIDGE_SYNC -> Icons.Rounded.Sync
    QuickCommandId.AIRBRIDGE_FILES -> Icons.Rounded.FolderOpen
}
