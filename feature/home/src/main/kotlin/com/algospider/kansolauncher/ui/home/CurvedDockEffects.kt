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

@Composable
internal fun BindCurvedDockEffects(
    rollerState: LazyListState,
    displayedItems: List<DockItem>,
    activeFolderId: String?,
    dockSeedSignature: String,
    homeDefaultIndex: Int,
    homeResetToken: Long,
    centeredAppIndex: Int,
    centeredItemState: State<Pair<Int, String>?>,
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

    LaunchedEffect(activeFolderId, displayedItems.size, homeDefaultIndex) {
        if (activeFolderId != lastActiveFolderId) {
            onLastActiveFolderIdChange(activeFolderId)
            onHasUserScrolledChange(false)
            if (displayedItems.isNotEmpty()) {
                snapshotFlow { rollerState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
                onAutoResettingChange(true)
                try {
                    rollerState.scrollToItem(homeDefaultIndex)
                } finally {
                    onAutoResettingChange(false)
                }
            }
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

    LaunchedEffect(homeResetToken, displayedItems.size, homeDefaultIndex, activeFolderId) {
        if (homeResetToken > 0L && activeFolderId == null && displayedItems.isNotEmpty() && centeredAppIndex != homeDefaultIndex) {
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
        snapshotFlow { Triple(rollerState.isScrollInProgress, latestAutoResetting, centeredItemState.value?.first ?: -1) }
            .distinctUntilChanged()
            .collect { (scrolling, resetting, idx) ->
                if (scrolling && !resetting && idx >= 0) {
                    if (lastTickIndex != -1 && lastTickIndex != idx) {
                        val centeredKey = latestDisplayedItems.getOrNull(idx)?.key
                        val weight = latestDockUsageWeights[centeredKey] ?: 0f
                        if (latestSmartFriction && weight >= 0.45f) {
                            haptics.threshold()
                        } else {
                            haptics.wheelTick()
                        }
                    }
                    lastTickIndex = idx
                } else if (!scrolling) {
                    lastTickIndex = idx
                }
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
