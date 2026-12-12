package com.algospider.kansolauncher.ui.search

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.SoftwareKeyboardController
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.state.LauncherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
internal fun BindSpotlightEffects(
    uiState: LauncherUiState,
    trimmed: String,
    isCommandMode: Boolean,
    hasWebFallback: Boolean,
    showQuickRecents: Boolean,
    gridState: LazyGridState,
    focusRequester: FocusRequester,
    focusManager: FocusManager,
    keyboard: SoftwareKeyboardController?,
    isTextFieldPositioned: Boolean,
    lastFocusedSessionId: Long,
    onLastFocusedSessionIdChange: (Long) -> Unit,
    onLaunchApp: (AppEntry, LaunchBounds?) -> Unit
) {
    LaunchedEffect(uiState.searchSessionId, uiState.searchAutoFocus, uiState.prefs.autoOpenKeyboard) {
        if (uiState.searchAutoFocus &&
            uiState.prefs.autoOpenKeyboard &&
            lastFocusedSessionId != uiState.searchSessionId
        ) {
            snapshotFlow { isTextFieldPositioned }.first { it }
            withFrameNanos { }
            try {
                focusRequester.requestFocus()
                keyboard?.show()
                onLastFocusedSessionIdChange(uiState.searchSessionId)
            } catch (_: Throwable) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    LaunchedEffect(
        uiState.query,
        uiState.prevQueryLength,
        uiState.filteredApps,
        uiState.evalResult,
        uiState.prefs.autoLaunchSingleMatch
    ) {
        if (uiState.prefs.autoLaunchSingleMatch &&
            uiState.isExpandingQuery &&
            trimmed.length >= 2 &&
            !isCommandMode &&
            uiState.evalResult == null &&
            uiState.filteredApps.size == 1
        ) {
            delay(180)
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onLaunchApp(uiState.filteredApps.first(), null)
        }
    }

    LaunchedEffect(uiState.prefs.sortMode, trimmed) {
        if (gridState.firstVisibleItemIndex > 0) {
            gridState.scrollToItem(0)
        }
    }

    LaunchedEffect(uiState.selectedResultIndex, showQuickRecents) {
        val quickHeaderCount = if (showQuickRecents) 1 else 0
        val totalCount = quickHeaderCount + uiState.searchHeaderItemCount + uiState.filteredApps.size + (if (hasWebFallback) 1 else 0)
        val targetGridIdx = quickHeaderCount + uiState.selectedResultIndex
        if (totalCount > 0 && targetGridIdx in 0 until totalCount) {
            val isVisible = gridState.layoutInfo.visibleItemsInfo.any { it.index == targetGridIdx }
            if (!isVisible) {
                gridState.animateScrollToItem(targetGridIdx)
            }
        }
    }
}
