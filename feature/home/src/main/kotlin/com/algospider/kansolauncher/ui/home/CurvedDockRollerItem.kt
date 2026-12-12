package com.algospider.kansolauncher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.DockFolderMosaicIcon
import com.algospider.kansolauncher.ui.components.rememberPressScale
import kotlin.math.roundToInt

private data class DockArcMetrics(val progress: Float, val signedU: Float) {
    companion object {
        val Hidden = DockArcMetrics(progress = 0f, signedU = 0f)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CurvedDockRollerItem(
    item: DockItem,
    rollerState: LazyListState,
    archDeltaPx: Float,
    centerZoom: Float,
    ribbonHeightDp: Dp,
    endTopOffsetDp: Dp,
    dockVisualHeightDp: Dp,
    itemWidthDp: Dp,
    baseIconDp: Dp,
    lazyRowStartInDockPx: Float,
    dockMidX: Float,
    dockHalfSpan: Float,
    iconCache: AppIconResolver,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    onAppClick: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onFolderClick: (String) -> Unit,
    onFolderLongClick: (String) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = rememberPressScale(interactionSource)
    var bounds by remember { mutableStateOf<LaunchBounds?>(null) }

    val arcMetrics by remember(item.key, rollerState, dockMidX, dockHalfSpan, lazyRowStartInDockPx) {
        derivedStateOf {
            val layoutInfo = rollerState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == item.key }
            if (itemInfo == null) {
                DockArcMetrics.Hidden
            } else {
                val visualXInLazyRow = itemInfo.offset - layoutInfo.viewportStartOffset
                val itemCenterInDock = lazyRowStartInDockPx + visualXInLazyRow + (itemInfo.size / 2f)
                val u = ((itemCenterInDock - dockMidX) / dockHalfSpan).coerceIn(-1f, 1f)
                DockArcMetrics(progress = (1f - u * u).coerceIn(0f, 1f), signedU = u)
            }
        }
    }
    val curveProgress = arcMetrics.progress

    val itemTestTag = when (item) {
        is DockItem.App -> "dock_app_${item.app.packageName}"
        is DockItem.Folder -> "dock_folder_${item.folder.id}"
    }
    val itemDesc = when (item) {
        is DockItem.App -> item.app.label
        is DockItem.Folder -> "${item.folder.name} folder, ${item.apps.size} apps"
    }

    Box(
        modifier = modifier
            .width(itemWidthDp)
            .height(dockVisualHeightDp)
            .zIndex(curveProgress),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .padding(top = endTopOffsetDp)
                .fillMaxWidth()
                .height(ribbonHeightDp)
                .graphicsLayer {
                    val p2 = curveProgress * curveProgress
                    val waveZoom = p2 * p2 * curveProgress
                    val curveScale = if (reducedMotion) {
                        1f
                    } else {
                        0.92f + ((centerZoom - 0.92f).coerceAtLeast(0f) * waveZoom)
                    }
                    val totalScale = curveScale * (if (pressed && !reducedMotion) 1.07f else pressScale)
                    scaleX = totalScale
                    scaleY = totalScale
                    translationY = if (reducedMotion) {
                        0f
                    } else {
                        -(archDeltaPx * curveProgress) - (if (pressed) 4f else 0f)
                    }
                    if (!reducedMotion) {
                        rotationY = -arcMetrics.signedU * 14f
                        alpha = 0.72f + (0.28f * curveProgress)
                        cameraDistance = 16f
                    }
                    transformOrigin = TransformOrigin.Center
                }
                .onGloballyPositioned { coords ->
                    val r = coords.boundsInWindow()
                    bounds = LaunchBounds(
                        r.left.roundToInt(),
                        r.top.roundToInt(),
                        r.right.roundToInt(),
                        r.bottom.roundToInt()
                    )
                }
                .drawBehind {
                    if (pressed) {
                        val haloRadius = size.minDimension * 0.62f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.rimGlow.copy(alpha = 0.42f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = haloRadius
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = haloRadius
                        )
                    }
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        when (item) {
                            is DockItem.App -> onAppClick(item.app, bounds)
                            is DockItem.Folder -> onFolderClick(item.folder.id)
                        }
                    },
                    onLongClick = {
                        when (item) {
                            is DockItem.App -> onAppLongClick(item.app)
                            is DockItem.Folder -> onFolderLongClick(item.folder.id)
                        }
                    }
                )
                .semantics { contentDescription = itemDesc }
                .testTag(itemTestTag),
            contentAlignment = Alignment.Center
        ) {
            when (item) {
                is DockItem.App -> AppIconBadge(
                    app = item.app,
                    iconCache = iconCache,
                    size = baseIconDp,
                    cornerRadius = 13.dp
                )
                is DockItem.Folder -> DockFolderMosaicIcon(
                    apps = item.apps,
                    iconCache = iconCache,
                    size = baseIconDp,
                    cornerRadius = 13.dp
                )
            }
        }
    }
}
