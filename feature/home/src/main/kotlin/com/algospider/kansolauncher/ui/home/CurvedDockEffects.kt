package com.algospider.kansolauncher.ui.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlin.math.abs

@Composable
internal fun BindCurvedDockEffects(
    rollerState: LazyListState,
    displayedItems: List<DockItem>,
    activeFolderId: String?,
    dockSeedSignature: String,
    homeDefaultIndex: Int,
    homeResetToken: Long,
    centeredAppIndex: Int,
    centeredOffsetPx: Float,
    centeredItemState: State<Triple<Int, String, Float>?>,
    dockUsageWeights: Map<String, Float>,
    dockSmartFriction: Boolean,
    reducedMotion: Boolean,
    isAutoResetting: Boolean,
    hasUserScrolledDock: Boolean,
    lastActiveFolderId: String?,
    lastAutoCenteredSignature: String,
    showScrollLabel: Boolean,
    onAutoResettingChange: (Boolean) -> Unit,
    onHasUserScrolledChange: (Boolean) -> Unit,
    onLastActiveFolderIdChange: (String?) -> Unit,
    onLastAutoCenteredSignatureChange: (String) -> Unit,
    onShowScrollLabelChange: (Boolean) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val latestDisplayedItems by rememberUpdatedState(displayedItems)
    val latestDockUsageWeights by rememberUpdatedState(dockUsageWeights)
    val latestSmartFriction by rememberUpdatedState(dockSmartFriction)
    val latestAutoResetting by rememberUpdatedState(isAutoResetting)

    LaunchedEffect(activeFolderId) {
        if (activeFolderId != lastActiveFolderId) {
            if (lastActiveFolderId != null || activeFolderId != null) {
                if (activeFolderId != null) haptics.morphExpand() else haptics.morphCollapse()
            }
            onLastActiveFolderIdChange(activeFolderId)
        }
    }

    LaunchedEffect(dockSeedSignature, homeDefaultIndex, activeFolderId) {
        if (activeFolderId == null && displayedItems.isNotEmpty() && !hasUserScrolledDock && lastAutoCenteredSignature != dockSeedSignature) {
            snapshotFlow { rollerState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
            onLastAutoCenteredSignatureChange(dockSeedSignature)
            onAutoResettingChange(true)
            try {
                rollerState.scrollToItem(homeDefaultIndex)
            } finally {
                onAutoResettingChange(false)
            }
        }
    }

    LaunchedEffect(rollerState) {
        snapshotFlow { rollerState.isScrollInProgress to latestAutoResetting }
            .distinctUntilChanged()
            .collect { (scrolling, resetting) ->
                if (scrolling && !resetting) {
                    onHasUserScrolledChange(true)
                }
            }
    }

    val latestCenteredOffsetPx by rememberUpdatedState(centeredOffsetPx)

    LaunchedEffect(homeResetToken, displayedItems.size, homeDefaultIndex, activeFolderId) {
        if (homeResetToken > 0L && activeFolderId == null && displayedItems.isNotEmpty() &&
            (centeredAppIndex != homeDefaultIndex || latestCenteredOffsetPx > 6f)
        ) {
            onHasUserScrolledChange(false)
            onAutoResettingChange(true)
            try {
                if (reducedMotion) {
                    rollerState.scrollToItem(homeDefaultIndex)
                } else {
                    rollerState.animateScrollToItem(homeDefaultIndex)
                }
            } finally {
                onAutoResettingChange(false)
            }
        }
    }

    LaunchedEffect(rollerState, haptics) {
        var lastTickIndex = -1
        var wasCanBack = false
        var wasCanFwd = false
        snapshotFlow {
            Triple(
                rollerState.isScrollInProgress to latestAutoResetting,
                centeredItemState.value?.first ?: -1,
                rollerState.canScrollBackward to rollerState.canScrollForward
            )
        }
            .distinctUntilChanged()
            .collect { (flags, idx, bounds) ->
                val (scrolling, resetting) = flags
                val (canBack, canFwd) = bounds
                if (scrolling && !resetting && idx >= 0) {
                    val boundaryHit = (wasCanBack && !canBack) || (wasCanFwd && !canFwd)
                    if (boundaryHit) {
                        haptics.boundaryThud()
                    } else if (lastTickIndex != -1 && lastTickIndex != idx) {
                        val centeredKey = latestDisplayedItems.getOrNull(idx)?.key
                        val weight = latestDockUsageWeights[centeredKey] ?: 0f
                        if (latestSmartFriction && weight >= 0.45f) {
                            haptics.scrollDetent(strong = true)
                        } else {
                            haptics.scrollDetent(strong = false)
                        }
                    }
                    lastTickIndex = idx
                } else if (!scrolling) {
                    lastTickIndex = idx
                }
                wasCanBack = canBack
                wasCanFwd = canFwd
            }
    }

    LaunchedEffect(rollerState.isScrollInProgress, isAutoResetting) {
        if (rollerState.isScrollInProgress && !isAutoResetting) {
            onShowScrollLabelChange(true)
        } else if (showScrollLabel) {
            delay(460)
            onShowScrollLabelChange(false)
        }
    }
}

internal fun resolveCenteredDockItem(
    rollerState: LazyListState,
    displayedItems: List<DockItem>,
    targetCenterInViewport: Float
): Triple<Int, String, Float>? {
    val layoutInfo = rollerState.layoutInfo
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty() || displayedItems.isEmpty()) return null
    val targetCenter = if (targetCenterInViewport > 0f) {
        targetCenterInViewport
    } else {
        (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
    }
    var closestOffsetPx = Float.MAX_VALUE
    var closestItem = visible.first()
    for (item in visible) {
        val itemCenter = if (targetCenterInViewport > 0f) {
            (item.offset - layoutInfo.viewportStartOffset) + (item.size / 2f)
        } else {
            item.offset + (item.size / 2f)
        }
        val dist = abs(itemCenter - targetCenter)
        if (dist < closestOffsetPx) {
            closestOffsetPx = dist
            closestItem = item
        }
    }
    val dockItem = displayedItems.getOrNull(closestItem.index) ?: return null
    val displayLabel = when (dockItem) {
        is DockItem.App -> dockItem.app.label
        is DockItem.Folder -> "${dockItem.folder.name} · ${dockItem.apps.size}"
    }
    return Triple(closestItem.index, displayLabel, closestOffsetPx)
}
