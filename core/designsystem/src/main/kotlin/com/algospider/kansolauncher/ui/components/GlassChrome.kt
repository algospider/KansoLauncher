package com.algospider.kansolauncher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.glassPanel
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    fill: Color = LocalAdaptiveGlassPalette.current.panelFill,
    borderWidth: Dp = 1.dp,
    highlightStrength: Float = LocalAdaptiveGlassPalette.current.borderHighlightStrength,
    contentAlignment: Alignment = Alignment.TopStart,
    rimGlow: Color? = LocalAdaptiveGlassPalette.current.rimGlow,
    innerHighlightAlpha: Float = LocalAdaptiveGlassPalette.current.innerHighlightAlpha,
    clipContent: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.liquidGlass(
            cornerRadius = cornerRadius,
            fill = fill,
            rimGlow = rimGlow,
            borderWidth = borderWidth,
            highlightStrength = highlightStrength,
            innerHighlightAlpha = innerHighlightAlpha,
            clipContent = clipContent
        ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun GlassHairline(
    modifier: Modifier = Modifier,
    color: Color = GlassTokens.DividerHairline
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 0.75.dp,
        color = color
    )
}

@Composable
fun GlassVerticalHairline(
    modifier: Modifier = Modifier,
    height: Dp = 26.dp
) {
    val palette = LocalAdaptiveGlassPalette.current
    Box(
        modifier = modifier
            .width(0.85.dp)
            .height(height)
            .background(palette.rimGlow.copy(alpha = 0.30f))
    )
}

@Composable
fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = MotionTokens.pressSpring(animSpeed),
        label = "pressScale"
    )
    return scale
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    accessibilityLabel: String = text,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassPanel(
                cornerRadius = 99.dp,
                fill = palette.subtlePillFill,
                highlightStrength = palette.borderHighlightStrength * 0.9f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = accessibilityLabel }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text,
            color = GlassTokens.TextPrimary.copy(alpha = 0.94f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun WindowCloseButton(
    closeTestTag: String,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)

    Box(
        modifier = modifier
            .testTag(closeTestTag)
            .size(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                cornerRadius = 99.dp,
                fill = palette.subtlePillFill,
                rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.75f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClose
            )
            .semantics { contentDescription = closeDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = GlassTokens.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}
