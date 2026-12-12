package com.algospider.kansolauncher.ui.finder

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.BindLazyGridScrollMotionAndHaptics
import com.algospider.kansolauncher.ui.theme.BindLazyListScrollMotionAndHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.formationDirectionalMorph
import com.algospider.kansolauncher.ui.theme.formationGridItem
import com.algospider.kansolauncher.ui.theme.formationLazyItem
import com.algospider.kansolauncher.ui.theme.formationModeSwap
import java.util.Locale

private enum class FinderPanePhase { LOADING, UNREADABLE, EMPTY, CONTENT }

private data class FinderPaneKey(
    val path: String,
    val viewMode: FinderViewMode,
    val phase: FinderPanePhase
)

@Composable
internal fun FinderDirectoryPane(
    uiState: LauncherUiState,
    locale: Locale,
    onNavigateUp: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFileClick: (FileItem) -> Unit,
    onFileLongClick: (FileItem) -> Unit,
    onRequestStorageAccess: () -> Unit,
    onOpenSystemFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val finderHaptics = LocalKansoHaptics.current

    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = !uiState.systemSnapshot.hasAllFilesAccess,
            enter = expandVertically() + fadeIn(tween(MotionTokens.scaledMs(170, animSpeed))),
            exit = shrinkVertically() + fadeOut(tween(MotionTokens.scaledMs(130, animSpeed)))
        ) {
            StorageAccessPromptCard(
                onGrantAccess = onRequestStorageAccess,
                onOpenSystemFiles = onOpenSystemFiles
            )
        }

        val finderPhase = when {
            uiState.finderIsLoading && uiState.finderFiles.isEmpty() -> FinderPanePhase.LOADING
            !uiState.finderReadable -> FinderPanePhase.UNREADABLE
            uiState.finderFiles.isEmpty() -> FinderPanePhase.EMPTY
            else -> FinderPanePhase.CONTENT
        }
        val paneKey = FinderPaneKey(
            path = uiState.finderPath,
            viewMode = uiState.prefs.finderViewMode,
            phase = finderPhase
        )

        AnimatedContent(
            targetState = paneKey,
            transitionSpec = {
                when {
                    targetState.viewMode != initialState.viewMode ||
                        targetState.phase != initialState.phase -> formationModeSwap(reducedMotion, animSpeed)
                    else -> {
                        val oldDepth = initialState.path.count { it == '/' }
                        val newDepth = targetState.path.count { it == '/' }
                        if (oldDepth == newDepth) {
                            formationModeSwap(reducedMotion, animSpeed)
                        } else {
                            formationDirectionalMorph(
                                forward = newDepth > oldDepth,
                                reducedMotion = reducedMotion,
                                speed = animSpeed
                            )
                        }
                    }
                }
            },
            label = "finderPaneMorph"
        ) { stateKey ->
            when (stateKey.phase) {
                FinderPanePhase.LOADING -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = GlassTokens.Accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                FinderPanePhase.UNREADABLE -> {
                    FinderUnreadableState(
                        message = uiState.finderError ?: "Cannot open folder",
                        canGoUp = uiState.finderParentPath != null,
                        onNavigateUp = onNavigateUp,
                        onOpenSystemFiles = onOpenSystemFiles
                    )
                }
                FinderPanePhase.EMPTY -> {
                    FinderEmptyDirectoryState(
                        hasQuery = uiState.finderQuery.isNotBlank(),
                        hasAccess = uiState.systemSnapshot.hasAllFilesAccess,
                        onClearQuery = { onQueryChange("") }
                    )
                }
                FinderPanePhase.CONTENT -> {
                    if (stateKey.viewMode == FinderViewMode.GRID) {
                        val gridState = rememberLazyGridState()
                        BindLazyGridScrollMotionAndHaptics(state = gridState)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 86.dp),
                            state = gridState,
                            modifier = Modifier
                                .testTag("finder_grid")
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.finderFiles,
                                key = { it.path }
                            ) { item ->
                                FinderFileGridTile(
                                    item = item,
                                    locale = locale,
                                    onClick = {
                                        finderHaptics.tap()
                                        onFileClick(item)
                                    },
                                    onLongClick = { onFileLongClick(item) },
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
                                        .formationGridItem(gridState, item.path, reducedMotion)
                                )
                            }
                        }
                    } else {
                        val listState = rememberLazyListState()
                        BindLazyListScrollMotionAndHaptics(state = listState)
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .testTag("finder_list")
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(
                                items = uiState.finderFiles,
                                key = { it.path }
                            ) { item ->
                                FinderFileListRow(
                                    item = item,
                                    locale = locale,
                                    onClick = {
                                        finderHaptics.tap()
                                        onFileClick(item)
                                    },
                                    onLongClick = { onFileLongClick(item) },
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
                                        .formationLazyItem(listState, item.path, reducedMotion)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
