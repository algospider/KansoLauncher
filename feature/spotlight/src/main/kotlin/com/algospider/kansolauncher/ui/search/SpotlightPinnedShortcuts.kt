package com.algospider.kansolauncher.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotlightPinnedShortcutsRow(
    shortcuts: List<PinnedShortcut>,
    onShortcutClick: (PinnedShortcut, LaunchBounds?) -> Unit,
    onRemoveShortcut: (String) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        shortcuts.forEach { sc ->
            var bounds by remember { mutableStateOf<LaunchBounds?>(null) }
            val interactionSource = remember { MutableInteractionSource() }
            val scale = rememberPressScale(interactionSource)
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .onGloballyPositioned { coords ->
                        val r = coords.boundsInWindow()
                        bounds = LaunchBounds(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
                    }
                    .kansoGlass(role = GlassSurfaceRole.Control)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptics.tap()
                            onShortcutClick(sc, bounds)
                        },
                        onLongClick = {
                            haptics.longPress()
                            onRemoveShortcut(sc.key)
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = GlassTokens.Accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = sc.shortLabel,
                    color = GlassTokens.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
