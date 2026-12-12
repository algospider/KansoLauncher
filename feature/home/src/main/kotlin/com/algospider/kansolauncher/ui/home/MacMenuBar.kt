package com.algospider.kansolauncher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.MediaSessionSummary
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.kansoGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow

@Composable
internal fun HomeCornerControls(
    showDatePill: Boolean,
    dateText: String,
    activeMedia: MediaSessionSummary? = null,
    showAirBridge: Boolean,
    airBridgeStatus: AirBridgeStatus,
    onDateClick: () -> Unit,
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onMediaAppClick: () -> Unit = {},
    onAirBridgeClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val textShadow = rememberGlassTextShadow()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("home_menu_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (showDatePill) {
            val dateInteraction = remember { MutableInteractionSource() }
            val dateScale = rememberPressScale(dateInteraction)
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = dateScale
                        scaleY = dateScale
                    }
                    .kansoGlass(role = GlassSurfaceRole.Pill)
                    .clickable(
                        interactionSource = dateInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onDateClick
                    )
                    .testTag("menu_bar_date")
                    .semantics { contentDescription = "Date $dateText, open calendar" }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                KansoGeometricMark(
                    rimGlow = palette.rimGlow,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = dateText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = GlassTokens.TextPrimary.copy(alpha = 0.94f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = textShadow
                    )
                )
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }

        if (activeMedia != null || showAirBridge) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                if (activeMedia != null) {
                    MenuBarMediaPill(
                        media = activeMedia,
                        onPlayPause = onMediaPlayPause,
                        onNext = onMediaNext,
                        onOpenApp = onMediaAppClick,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (showAirBridge) {
                    MenuBarAirBridgePill(
                        status = airBridgeStatus,
                        onClick = onAirBridgeClick
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuBarMediaPill(
    media: MediaSessionSummary,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val palette = LocalAdaptiveGlassPalette.current
    val textShadow = rememberGlassTextShadow()
    val accentColor = if (media.isPlaying) palette.rimGlow else GlassTokens.TextSecondary

    Row(
        modifier = modifier
            .widthIn(max = 220.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .kansoGlass(role = GlassSurfaceRole.Pill, active = media.isPlaying)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onOpenApp
            )
            .testTag("menu_bar_media")
            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = media.title,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.94f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                shadow = textShadow
            )
        )
        Icon(
            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (media.isPlaying) "Pause media" else "Play media",
            tint = GlassTokens.TextPrimary,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onPlayPause)
                .testTag("menu_bar_media_play")
                .padding(1.dp)
        )
        Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            tint = GlassTokens.TextSecondary,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onNext)
                .testTag("menu_bar_media_next")
                .padding(1.dp)
        )
    }
}

@Composable
private fun KansoGeometricMark(
    rimGlow: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = (size.minDimension * 0.14f).coerceAtLeast(1.8f)
        val inset = stroke / 2f
        val arcSize = size.minDimension - stroke
        drawArc(
            color = GlassTokens.TextPrimary,
            startAngle = -55f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(arcSize, arcSize),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawCircle(
            color = rimGlow,
            radius = size.minDimension * 0.17f,
            center = center
        )
    }
}

@Composable
private fun MenuBarAirBridgePill(
    status: AirBridgeStatus,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val palette = LocalAdaptiveGlassPalette.current
    val textShadow = rememberGlassTextShadow()

    val (dotColor, statusDesc) = when (status) {
        AirBridgeStatus.LIVE -> GlassTokens.Live to "AirBridge live"
        AirBridgeStatus.PERMISSION_REQUIRED -> GlassTokens.Warning to "AirBridge permission needed"
        AirBridgeStatus.OFF, AirBridgeStatus.UNAVAILABLE -> GlassTokens.TextMuted to "AirBridge off"
    }

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .kansoGlass(
                role = GlassSurfaceRole.Pill,
                rimOverride = dotColor
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("menu_bar_airbridge")
            .semantics { contentDescription = statusDesc }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Icon(
            imageVector = Icons.Rounded.Sensors,
            contentDescription = null,
            tint = dotColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "AirBridge",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.92f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                shadow = textShadow
            )
        )
    }
}
