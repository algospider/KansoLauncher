package com.algospider.kansolauncher.ui.finder

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.ui.components.WindowCloseButton
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.formationModeSwap
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
internal fun FinderToolbar(
    title: String,
    itemCount: Int,
    canGoUp: Boolean,
    viewMode: FinderViewMode,
    showHidden: Boolean,
    hasWriteAccess: Boolean,
    onNavigateUp: () -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleHidden: () -> Unit,
    onNewFolderClick: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .testTag("finder_up_btn")
                    .size(32.dp)
                    .liquidGlass(
                        cornerRadius = 9.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = if (canGoUp) 0.5f else 0.2f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * if (canGoUp) 0.75f else 0.3f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
                    )
                    .alpha(if (canGoUp) 1f else 0.42f)
                    .clickable(enabled = canGoUp, role = Role.Button) {
                        haptics.tap()
                        onNavigateUp()
                    }
                    .semantics { contentDescription = "Parent folder" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = GlassTokens.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedContent(
                targetState = title,
                transitionSpec = { formationModeSwap(reducedMotion, animSpeed) },
                modifier = Modifier.weight(1f, fill = false),
                label = "finderToolbarTitle"
            ) { animatedTitle ->
                Text(
                    text = animatedTitle,
                    color = GlassTokens.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.7f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$itemCount",
                    color = GlassTokens.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasWriteAccess) {
                ToolbarIconButton(
                    icon = Icons.Rounded.CreateNewFolder,
                    description = "New Folder",
                    testTag = "finder_new_folder_btn",
                    active = false,
                    onClick = onNewFolderClick
                )
            }
            ToolbarIconButton(
                icon = if (showHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                description = if (showHidden) "Hide dotfiles" else "Show hidden files",
                testTag = "finder_hidden_toggle",
                active = showHidden,
                onClick = onToggleHidden
            )
            ToolbarIconButton(
                icon = if (viewMode == FinderViewMode.LIST) {
                    Icons.Rounded.GridView
                } else {
                    Icons.AutoMirrored.Rounded.FormatListBulleted
                },
                description = if (viewMode == FinderViewMode.LIST) "Grid view" else "List view",
                testTag = "finder_view_toggle",
                active = viewMode == FinderViewMode.GRID,
                useDetentHaptic = true,
                onClick = onToggleViewMode
            )
            WindowCloseButton(
                closeTestTag = "finder_close_btn",
                closeDescription = "Close Finder",
                onClose = onClose
            )
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: ImageVector,
    description: String,
    testTag: String,
    active: Boolean,
    useDetentHaptic: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    Box(
        modifier = Modifier
            .testTag(testTag)
            .size(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                cornerRadius = 9.dp,
                fill = if (active) GlassTokens.AccentSubtle else palette.subtlePillFill,
                rimGlow = if (active) GlassTokens.Accent else palette.rimGlow.copy(alpha = 0.45f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.75f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (useDetentHaptic) haptics.mechanicalDetent() else haptics.tap()
                    onClick()
                }
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) GlassTokens.Accent else GlassTokens.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

