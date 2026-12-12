package com.algospider.kansolauncher.ui.finder

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.GlassVerticalHairline
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
fun FinderScreen(
    uiState: LauncherUiState,
    onNavigateTo: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSortModeChange: (FileSortMode) -> Unit,
    onViewModeChange: (FinderViewMode) -> Unit,
    onToggleShowHidden: () -> Unit,
    onFileClick: (FileItem) -> Unit,
    onFileLongClick: (FileItem) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRequestStorageAccess: () -> Unit,
    onOpenAirBridgeFiles: () -> Unit,
    onOpenSystemFiles: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val filterFocusRequester = remember { FocusRequester() }
    val locale = LocalLocale.current.platformLocale

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    val currentTitle = uiState.finderBreadcrumbs.lastOrNull()?.label ?: "Home"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onClose()
                }
            )
    ) {
        val wideLayout = maxWidth >= 600.dp
        val maxWindowHeight = (maxHeight * 0.86f).coerceIn(300.dp, 780.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(
                    horizontal = if (wideLayout) 24.dp else 10.dp,
                    vertical = if (wideLayout) 20.dp else 10.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .testTag("finder_window")
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .heightIn(min = 380.dp, max = maxWindowHeight)
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(
                                spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)
                            )
                        }
                    )
                    .liquidGlass(
                        cornerRadius = 26.dp,
                        fill = palette.panelFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 1.dp,
                        highlightStrength = palette.borderHighlightStrength,
                        innerHighlightAlpha = palette.innerHighlightAlpha
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* absorb outside dismiss taps */ }
                    )
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.Escape -> {
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                onClose()
                                true
                            }
                            else -> false
                        }
                    }
            ) {
                val showSidebar = maxWidth >= 560.dp

                Column(modifier = Modifier.fillMaxWidth()) {
                    // macOS Finder Titlebar Chrome
                    FinderToolbar(
                        title = currentTitle,
                        itemCount = uiState.finderFiles.size,
                        canGoUp = uiState.finderParentPath != null,
                        viewMode = uiState.prefs.finderViewMode,
                        showHidden = uiState.prefs.finderShowHidden,
                        hasWriteAccess = uiState.systemSnapshot.hasAllFilesAccess,
                        onNavigateUp = onNavigateUp,
                        onToggleViewMode = {
                            val next = if (uiState.prefs.finderViewMode == FinderViewMode.LIST) {
                                FinderViewMode.GRID
                            } else {
                                FinderViewMode.LIST
                            }
                            onViewModeChange(next)
                        },
                        onToggleHidden = onToggleShowHidden,
                        onNewFolderClick = {
                            newFolderName = ""
                            showNewFolderDialog = true
                        },
                        onClose = {
                            focusManager.clearFocus(force = true)
                            keyboard?.hide()
                            onClose()
                        }
                    )

                    if (!showSidebar) {
                        FinderLocationsStrip(
                            locations = uiState.finderLocations,
                            currentPath = uiState.finderPath,
                            airBridgeInstalled = uiState.systemSnapshot.airBridgeInstalled,
                            onSelectLocation = { loc -> onNavigateTo(loc.path) },
                            onOpenAirBridgeFiles = onOpenAirBridgeFiles,
                            onOpenSystemFiles = onOpenSystemFiles
                        )
                    }

                    // Breadcrumbs + Filter + Sort
                    FinderBreadcrumbsBar(
                        breadcrumbs = uiState.finderBreadcrumbs,
                        onSelectBreadcrumb = { crumb -> onNavigateTo(crumb.path) }
                    )

                    FinderFilterAndSortRow(
                        query = uiState.finderQuery,
                        folderTitle = currentTitle,
                        sortMode = uiState.prefs.finderSortMode,
                        focusRequester = filterFocusRequester,
                        onQueryChange = onQueryChange,
                        onClearQuery = { onQueryChange("") },
                        onFocusFilter = {
                            try {
                                filterFocusRequester.requestFocus()
                                keyboard?.show()
                            } catch (_: Throwable) {
                            }
                        },
                        onSortModeChange = onSortModeChange
                    )

                    GlassHairline(color = GlassTokens.DividerHairline)

                    // Main Content Body (Optional Left Sidebar on Wide Displays + Directory Pane)
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                    ) {
                        if (showSidebar) {
                            FinderSidebar(
                                locations = uiState.finderLocations,
                                currentPath = uiState.finderPath,
                                airBridgeInstalled = uiState.systemSnapshot.airBridgeInstalled,
                                onSelectLocation = { loc -> onNavigateTo(loc.path) },
                                onOpenAirBridgeFiles = onOpenAirBridgeFiles,
                                onOpenSystemFiles = onOpenSystemFiles
                            )
                            GlassVerticalHairline(height = 360.dp)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (!uiState.systemSnapshot.hasAllFilesAccess) {
                                StorageAccessPromptCard(
                                    onGrantAccess = onRequestStorageAccess,
                                    onOpenSystemFiles = onOpenSystemFiles
                                )
                            }

                            when {
                                uiState.finderIsLoading && uiState.finderFiles.isEmpty() -> {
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
                                !uiState.finderReadable -> {
                                    FinderUnreadableState(
                                        message = uiState.finderError ?: "Cannot open folder",
                                        canGoUp = uiState.finderParentPath != null,
                                        onNavigateUp = onNavigateUp,
                                        onOpenSystemFiles = onOpenSystemFiles
                                    )
                                }
                                uiState.finderFiles.isEmpty() -> {
                                    FinderEmptyDirectoryState(
                                        hasQuery = uiState.finderQuery.isNotBlank(),
                                        hasAccess = uiState.systemSnapshot.hasAllFilesAccess,
                                        onClearQuery = { onQueryChange("") }
                                    )
                                }
                                uiState.prefs.finderViewMode == FinderViewMode.GRID -> {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 86.dp),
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
                                                onClick = { onFileClick(item) },
                                                onLongClick = { onFileLongClick(item) }
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    LazyColumn(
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
                                                onClick = { onFileClick(item) },
                                                onLongClick = { onFileLongClick(item) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GlassHairline(color = GlassTokens.DividerHairline)

                    // macOS Finder Bottom Status Bar
                    FinderStatusBar(
                        itemCount = uiState.finderFiles.size,
                        freeBytes = uiState.systemSnapshot.storageFreeBytes,
                        totalBytes = uiState.systemSnapshot.storageTotalBytes,
                        currentPath = uiState.finderPath
                    )
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = palette.sheetFill,
            titleContentColor = GlassTokens.TextPrimary,
            textContentColor = GlassTokens.TextSecondary,
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GlassTokens.Accent,
                        unfocusedBorderColor = GlassTokens.SpecularTopLeft,
                        focusedLabelColor = GlassTokens.Accent,
                        unfocusedLabelColor = GlassTokens.TextSecondary,
                        focusedTextColor = GlassTokens.TextPrimary,
                        unfocusedTextColor = GlassTokens.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                val haptics = LocalKansoHaptics.current
                val candidate = newFolderName.trim()
                TextButton(
                    enabled = candidate.isNotEmpty(),
                    onClick = {
                        haptics.confirm()
                        showNewFolderDialog = false
                        onCreateFolder(candidate)
                    }
                ) {
                    Text(
                        text = "Create",
                        color = if (candidate.isNotEmpty()) GlassTokens.Accent else GlassTokens.TextMuted
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel", color = GlassTokens.TextSecondary)
                }
            }
        )
    }
}
