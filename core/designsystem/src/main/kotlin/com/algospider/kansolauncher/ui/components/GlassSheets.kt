package com.algospider.kansolauncher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlin.math.roundToInt

@Composable
fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = GlassTokens.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .kansoGlass(
                    role = GlassSurfaceRole.Panel,
                    cornerRadius = KansoRadii.SheetCard
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun SheetLiquidDragHandle(rimGlow: Color) {
    Box(
        modifier = Modifier
            .padding(top = 12.dp, bottom = 8.dp)
            .size(width = 38.dp, height = 4.dp)
            .clip(CircleShape)
            .background(rimGlow.copy(alpha = 0.32f))
    )
}

@Composable
fun ProfileTag(profileType: ProfileType) {
    val label = if (profileType == ProfileType.WORK) "Work" else "Private"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(GlassTokens.AccentSubtle)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = GlassTokens.Accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SheetActionRow(
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    textColor: Color = GlassTokens.TextPrimary,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
    if (showDivider) GlassHairline()
}

@Composable
fun SystemActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) GlassTokens.Live else GlassTokens.Accent,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(if (isActive) GlassTokens.Live.copy(alpha = 0.16f) else GlassTokens.AccentSubtle)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = actionLabel,
                color = if (isActive) GlassTokens.Live else GlassTokens.Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) {
                haptics.mechanicalDetent()
                onCheckedChange(!checked)
            }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { next ->
                haptics.mechanicalDetent()
                onCheckedChange(next)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = GlassTokens.AccentOnFill,
                checkedTrackColor = GlassTokens.Accent
            )
        )
    }
}

@Composable
fun SettingSliderRow(
    title: String,
    subtitle: String?,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    hapticBuckets: Int,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    var lastBucket by remember(testTag) {
        mutableIntStateOf((((value - valueRange.start) / span) * hapticBuckets).roundToInt())
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { next ->
                val clamped = next.coerceIn(valueRange.start, valueRange.endInclusive)
                val bucket = (((clamped - valueRange.start) / span) * hapticBuckets).roundToInt()
                if (bucket != lastBucket) {
                    lastBucket = bucket
                    when (bucket) {
                        0, hapticBuckets -> haptics.boundaryThud()
                        hapticBuckets / 2 -> haptics.mechanicalDetent()
                        else -> haptics.scrollDetent(strong = false)
                    }
                }
                onValueChange(clamped)
            },
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = GlassTokens.Accent,
                activeTrackColor = GlassTokens.Accent
            )
        )
    }
}

@Composable
fun QuickPresetChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val animSpeed = LocalAnimationSpeed.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val chipMs = MotionTokens.scaledMs(150, animSpeed)
    val bgColor by animateColorAsState(
        targetValue = if (selected) GlassTokens.AccentSubtle else palette.controlFill,
        animationSpec = tween(chipMs),
        label = "chipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
        animationSpec = tween(chipMs),
        label = "chipText"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun formatAppUsageSubtitle(usage: AppUsage, nowMs: Long): String {
    val parts = ArrayList<String>(3)
    val osMinutes = (usage.osForegroundMs.coerceAtLeast(0L) / 60_000L)
    if (osMinutes >= 60L) {
        val h = osMinutes / 60L
        val m = osMinutes % 60L
        parts.add(if (m > 0L) "${h}h ${m}m" else "${h}h")
    } else if (osMinutes >= 1L) {
        parts.add("${osMinutes}m")
    } else if (usage.osForegroundMs > 0L) {
        parts.add("<1m")
    }

    if (usage.count > 0) {
        parts.add("${usage.count} ${if (usage.count == 1) "launch" else "launches"}")
    }

    val lastMs = usage.effectiveLastUsedMs
    if (lastMs > 0L) {
        val ageHours = (nowMs - lastMs).coerceAtLeast(0L) / 3_600_000L
        val recency = when {
            ageHours < 1L -> "Just now"
            ageHours < 24L -> "Today"
            ageHours < 48L -> "Yesterday"
            else -> "${ageHours / 24L}d ago"
        }
        parts.add(recency)
    }
    return if (parts.isEmpty()) "Unused recently" else parts.joinToString(" · ")
}
