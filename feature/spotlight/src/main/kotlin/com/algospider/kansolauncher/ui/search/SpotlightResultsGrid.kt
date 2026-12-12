package com.algospider.kansolauncher.ui.search

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.GridAlphabetScrubRail
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.BindLazyGridScrollMotionAndHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.formationGridItem

@Composable
internal fun BoxScope.SpotlightResultsContent(
    uiState: LauncherUiState,
    gridState: LazyGridState,
    iconCache: AppIconResolver,
    focusManager: FocusManager,
    keyboard: SoftwareKeyboardController?,
    onLaunchApp: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onCommandClick: (QuickCommandId) -> Unit,
    onCopyEvalResult: () -> Unit,
    onWebSearchClick: () -> Unit,
    onLaunchPinnedShortcut: (PinnedShortcut, LaunchBounds?) -> Unit = { _, _ -> },
    onRemovePinnedShortcut: (String) -> Unit = {}
) {
    val trimmed = uiState.query.trim()
    val isCommandMode = uiState.isCommandMode
    val evalResult = uiState.evalResult
    val matchedCommands = uiState.matchedCommands
    val filteredApps = uiState.filteredApps
    val hasWebFallback = trimmed.isNotEmpty() && !isCommandMode && evalResult == null
    val showSelectionHighlight = trimmed.isNotEmpty() || uiState.hasKeyboardSelection
    val hasAlphaRail = uiState.sectionLetters.isNotEmpty()
    val showQuickRecents = !isCommandMode &&
        evalResult == null &&
        trimmed.isEmpty() &&
        uiState.prefs.sortMode != AppSortMode.RECENT &&
        uiState.recentApps.isNotEmpty()
    val quickRecentsHeaderCount = if (showQuickRecents) 1 else 0
    val commandsOffset = if (evalResult != null) 1 else 0
    val appsOffset = uiState.searchHeaderItemCount
    val webFallbackIndex = appsOffset + filteredApps.size
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current

    BindLazyGridScrollMotionAndHaptics(state = gridState)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 76.dp),
        state = gridState,
        modifier = Modifier
            .testTag("spotlight_results")
            .fillMaxWidth()
            .padding(end = if (hasAlphaRail) 30.dp else 0.dp),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = if (hasAlphaRail) 6.dp else 12.dp,
            top = 8.dp,
            bottom = 14.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showQuickRecents) {
            item(
                key = "quick_recents",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Column(
                    modifier = Modifier
                        .then(
                            if (reducedMotion) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    tween(MotionTokens.scaledMs(185, animSpeed)),
                                    MotionTokens.morphIntOffsetSpring(animSpeed),
                                    tween(MotionTokens.scaledMs(135, animSpeed))
                                )
                            }
                        )
                        .formationGridItem(gridState, "quick_recents", reducedMotion),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpotlightQuickRecentsStrip(
                        recentApps = uiState.recentApps.take(5),
                        iconCache = iconCache,
                        onLaunchApp = { app, bounds ->
                            focusManager.clearFocus(force = true)
                            keyboard?.hide()
                            onLaunchApp(app, bounds)
                        },
                        onAppLongClick = onAppLongClick
                    )
                    GlassHairline(color = GlassTokens.DividerHairline)
                }
            }
        }

        if (evalResult != null) {
            item(
                key = "eval_result",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                val isSelected = showSelectionHighlight && uiState.selectedResultIndex == 0
                EvalResultCard(
                    result = evalResult,
                    selected = isSelected,
                    showReturnHint = isSelected,
                    onClick = onCopyEvalResult,
                    modifier = Modifier
                        .then(
                            if (reducedMotion) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    tween(MotionTokens.scaledMs(185, animSpeed)),
                                    MotionTokens.morphIntOffsetSpring(animSpeed),
                                    tween(MotionTokens.scaledMs(135, animSpeed))
                                )
                            }
                        )
                        .formationGridItem(gridState, "eval_result", reducedMotion)
                )
            }
        }

        if (uiState.pinnedShortcuts.isNotEmpty() && !isCommandMode && evalResult == null) {
            item(
                key = "pinned_shortcuts_strip",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                SpotlightPinnedShortcutsRow(
                    shortcuts = uiState.pinnedShortcuts,
                    onShortcutClick = { sc, bounds ->
                        focusManager.clearFocus(force = true)
                        keyboard?.hide()
                        onLaunchPinnedShortcut(sc, bounds)
                    },
                    onRemoveShortcut = onRemovePinnedShortcut
                )
            }
        }

        if (matchedCommands.isNotEmpty()) {
            itemsIndexed(
                items = matchedCommands,
                key = { _, cmd -> "cmd_${cmd.id}" },
                span = { _, _ -> GridItemSpan(maxLineSpan) }
            ) { idx, cmd ->
                val cmdKey = "cmd_${cmd.id}"
                val isSelected = showSelectionHighlight &&
                    uiState.selectedResultIndex == (commandsOffset + idx)
                CommandRow(
                    command = cmd,
                    selected = isSelected,
                    showReturnHint = isSelected,
                    onClick = { onCommandClick(cmd.id) },
                    modifier = Modifier
                        .then(
                            if (reducedMotion) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    tween(MotionTokens.scaledMs(185, animSpeed)),
                                    MotionTokens.morphIntOffsetSpring(animSpeed),
                                    tween(MotionTokens.scaledMs(135, animSpeed))
                                )
                            }
                        )
                        .formationGridItem(gridState, cmdKey, reducedMotion)
                )
            }
        }

        itemsIndexed(
            items = filteredApps,
            key = { _, app -> app.key }
        ) { idx, app ->
            val isSelected = showSelectionHighlight &&
                uiState.selectedResultIndex == (appsOffset + idx)
            SpotlightAppTile(
                app = app,
                iconCache = iconCache,
                selected = isSelected,
                onClick = { bounds ->
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onLaunchApp(app, bounds)
                },
                onLongClick = { onAppLongClick(app) },
                modifier = Modifier
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateItem(
                                tween(MotionTokens.scaledMs(185, animSpeed)),
                                MotionTokens.morphIntOffsetSpring(animSpeed),
                                tween(MotionTokens.scaledMs(135, animSpeed))
                            )
                        }
                    )
                    .formationGridItem(gridState, app.key, reducedMotion)
            )
        }

        if (!isCommandMode &&
            evalResult == null &&
            matchedCommands.isEmpty() &&
            filteredApps.isEmpty() &&
            trimmed.isNotEmpty()
        ) {
            item(
                key = "empty_query_state",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Text(
                    text = "No matching apps",
                    color = GlassTokens.TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                )
            }
        }

        if (isCommandMode && matchedCommands.isEmpty()) {
            item(
                key = "empty_cmd_state",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Text(
                    text = "No matching >command",
                    color = GlassTokens.TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                )
            }
        }

        if (hasWebFallback) {
            item(
                key = "web_fallback",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                val isSelected = showSelectionHighlight &&
                    uiState.selectedResultIndex == webFallbackIndex
                WebSearchRow(
                    query = trimmed,
                    selected = isSelected,
                    showReturnHint = isSelected,
                    onClick = onWebSearchClick,
                    modifier = Modifier
                        .then(
                            if (reducedMotion) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    tween(MotionTokens.scaledMs(185, animSpeed)),
                                    MotionTokens.morphIntOffsetSpring(animSpeed),
                                    tween(MotionTokens.scaledMs(135, animSpeed))
                                )
                            }
                        )
                        .formationGridItem(gridState, "web_fallback", reducedMotion)
                )
            }
        }
    }

    if (hasAlphaRail) {
        GridAlphabetScrubRail(
            letters = uiState.sectionLetters,
            apps = filteredApps,
            gridState = gridState,
            headerItemCount = quickRecentsHeaderCount,
            modifier = Modifier.matchParentSize()
        )
    }
}
