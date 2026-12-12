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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotlightAppTile(
    app: AppEntry,
    iconCache: AppIconResolver,
    selected: Boolean,
    onClick: (LaunchBounds?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberPressScale(interactionSource)
    var bounds by remember { mutableStateOf<LaunchBounds?>(null) }

    val tileBg = when {
        pressed -> palette.rimGlow.copy(alpha = 0.18f)
        selected -> palette.rimGlow.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val tileBorder = if (selected) palette.rimGlow.copy(alpha = 0.42f) else Color.Transparent
    val textShadow = rememberGlassTextShadow(0.8f)

    Column(
        modifier = modifier
            .testTag("spotlight_app_${app.packageName}")
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(tileBg)
            .border(0.85.dp, tileBorder, RoundedCornerShape(14.dp))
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
                onClick = { onClick(bounds) },
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppIconBadge(
            app = app,
            iconCache = iconCache,
            size = 48.dp,
            cornerRadius = 12.dp
        )
        Text(
            text = app.label,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.96f),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                shadow = textShadow
            )
        )
    }
}

@Composable
internal fun SpotlightEmptyState(
    hasQuery: Boolean,
    onClear: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (hasQuery) "No matching apps" else "No installed apps found",
            color = GlassTokens.TextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        if (hasQuery) {
            Box(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 0.85.dp,
                        highlightStrength = palette.borderHighlightStrength,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.7f
                    )
                    .clickable(role = Role.Button, onClick = onClear)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Clear search",
                    color = GlassTokens.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
