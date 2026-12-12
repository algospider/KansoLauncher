package com.algospider.kansolauncher.ui.finder

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderBreadcrumb
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.ui.components.FinderEntryIcon
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.GlassVerticalHairline
import com.algospider.kansolauncher.ui.components.WindowCloseButton
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

@Composable
private fun FinderToolbar(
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

            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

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
                    haptics.tap()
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

@Composable
private fun FinderLocationsStrip(
    locations: List<FinderLocation>,
    currentPath: String,
    airBridgeInstalled: Boolean,
    onSelectLocation: (FinderLocation) -> Unit,
    onOpenAirBridgeFiles: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        locations.forEach { loc ->
            val selected = currentPath.trimEnd('/') == loc.path.trimEnd('/')
            LocationPill(
                icon = locationIcon(loc.id),
                label = loc.label,
                selected = selected,
                accented = false,
                onClick = { onSelectLocation(loc) }
            )
        }
        if (airBridgeInstalled) {
            LocationPill(
                icon = Icons.Rounded.CloudQueue,
                label = "Mac Drive",
                selected = false,
                accented = true,
                onClick = onOpenAirBridgeFiles
            )
        }
        LocationPill(
            icon = Icons.Rounded.FolderOpen,
            label = "Files App",
            selected = false,
            accented = false,
            onClick = onOpenSystemFiles
        )
    }
}

@Composable
private fun FinderSidebar(
    locations: List<FinderLocation>,
    currentPath: String,
    airBridgeInstalled: Boolean,
    onSelectLocation: (FinderLocation) -> Unit,
    onOpenAirBridgeFiles: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(164.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "Favorites",
            color = GlassTokens.TextMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
        locations.forEach { loc ->
            val selected = currentPath.trimEnd('/') == loc.path.trimEnd('/')
            SidebarRow(
                icon = locationIcon(loc.id),
                label = loc.label,
                selected = selected,
                onClick = { onSelectLocation(loc) }
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Locations",
            color = GlassTokens.TextMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
        if (airBridgeInstalled) {
            SidebarRow(
                icon = Icons.Rounded.CloudQueue,
                label = "Mac Drive",
                selected = false,
                accentTint = GlassTokens.Live,
                onClick = onOpenAirBridgeFiles
            )
        }
        SidebarRow(
            icon = Icons.Rounded.FolderOpen,
            label = "System Files",
            selected = false,
            onClick = onOpenSystemFiles
        )
    }
}

@Composable
private fun SidebarRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentTint: Color = GlassTokens.Accent,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) palette.rimGlow.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(role = Role.Button) {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accentTint else GlassTokens.TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            color = if (selected) GlassTokens.TextPrimary else GlassTokens.TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LocationPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accented: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val tint = when {
        selected -> GlassTokens.Accent
        accented -> GlassTokens.Live
        else -> GlassTokens.TextSecondary
    }
    Row(
        modifier = Modifier
            .liquidGlass(
                cornerRadius = 99.dp,
                fill = if (selected) GlassTokens.AccentSubtle else palette.subtlePillFill,
                rimGlow = if (selected) GlassTokens.Accent else palette.rimGlow.copy(alpha = 0.45f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.75f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
            )
            .clickable(role = Role.Tab) {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            color = if (selected) GlassTokens.TextPrimary else tint,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FinderBreadcrumbsBar(
    breadcrumbs: List<FinderBreadcrumb>,
    onSelectBreadcrumb: (FinderBreadcrumb) -> Unit
) {
    if (breadcrumbs.isEmpty()) return
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        breadcrumbs.forEachIndexed { idx, crumb ->
            val isLast = idx == breadcrumbs.lastIndex
            Text(
                text = crumb.label,
                color = if (isLast) GlassTokens.TextPrimary else GlassTokens.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = !isLast, role = Role.Button) {
                        haptics.tap()
                        onSelectBreadcrumb(crumb)
                    }
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            )
            if (!isLast) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = GlassTokens.TextMuted,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun FinderFilterAndSortRow(
    query: String,
    folderTitle: String,
    sortMode: FileSortMode,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFocusFilter: () -> Unit,
    onSortModeChange: (FileSortMode) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .liquidGlass(
                    cornerRadius = 12.dp,
                    fill = palette.subtlePillFill,
                    rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                    borderWidth = 0.8.dp,
                    highlightStrength = palette.borderHighlightStrength * 0.8f,
                    innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFocusFilter
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = GlassTokens.Accent,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Filter $folderTitle…",
                        color = GlassTokens.TextMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(GlassTokens.Accent),
                    textStyle = TextStyle(
                        color = GlassTokens.TextPrimary,
                        fontSize = 13.5.sp
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { }),
                    modifier = Modifier
                        .testTag("finder_search_input")
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onClearQuery()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear filter",
                        tint = GlassTokens.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Compact 3-mode file sort strip: Name | Date | Size
        Row(
            modifier = Modifier
                .height(38.dp)
                .liquidGlass(
                    cornerRadius = 12.dp,
                    fill = palette.subtlePillFill,
                    rimGlow = palette.rimGlow.copy(alpha = 0.42f),
                    borderWidth = 0.8.dp,
                    highlightStrength = palette.borderHighlightStrength * 0.75f,
                    innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
                )
                .padding(horizontal = 3.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileSortMode.entries.forEach { mode ->
                val selected = mode == sortMode
                val textColor by animateColorAsState(
                    targetValue = if (selected) GlassTokens.TextPrimary else GlassTokens.TextSecondary,
                    label = "fileSortColor"
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) palette.rimGlow.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable(role = Role.Tab) { onSortModeChange(mode) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageAccessPromptCard(
    onGrantAccess: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .liquidGlass(
                cornerRadius = 16.dp,
                fill = palette.elevatedFill,
                rimGlow = GlassTokens.Accent,
                borderWidth = 0.85.dp,
                highlightStrength = palette.borderHighlightStrength,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.75f
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = GlassTokens.Accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Allow All Files Access",
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "Grant Kanso access to browse Downloads, Documents, media, and device folders directly inside Finder.",
            color = GlassTokens.TextSecondary,
            fontSize = 12.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .testTag("finder_grant_access_btn")
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = GlassTokens.AccentSubtle,
                        rimGlow = GlassTokens.Accent,
                        borderWidth = 0.8.dp,
                        highlightStrength = 0.9f,
                        innerHighlightAlpha = 0.12f
                    )
                    .clickable(role = Role.Button, onClick = onGrantAccess)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Grant Access",
                    color = GlassTokens.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .testTag("finder_system_files_btn")
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 0.8.dp,
                        highlightStrength = 0.75f,
                        innerHighlightAlpha = 0.08f
                    )
                    .clickable(role = Role.Button, onClick = onOpenSystemFiles)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Open System Files",
                    color = GlassTokens.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinderFileListRow(
    item: FileItem,
    locale: Locale,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberPressScale(interactionSource)
    val subtitle = remember(item, locale) { formatItemSubtitle(item, locale) }
    val textShadow = rememberGlassTextShadow(0.75f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .background(if (pressed) palette.rimGlow.copy(alpha = 0.14f) else Color.Transparent)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FinderEntryIcon(item = item, size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = GlassTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = textShadow
                    )
                )
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = GlassTokens.TextPrimary.copy(alpha = 0.72f),
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum",
                        shadow = textShadow
                    )
                )
            }
            if (item.isDirectory) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = GlassTokens.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        GlassHairline(modifier = Modifier.padding(start = 60.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinderFileGridTile(
    item: FileItem,
    locale: Locale,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberPressScale(interactionSource)
    val textShadow = rememberGlassTextShadow(0.8f)
    val meta = remember(item, locale) {
        if (item.isDirectory) {
            item.childCount?.let { if (it == 1) "1 item" else "$it items" } ?: "Folder"
        } else {
            FinderEngine.formatFileSize(item.sizeBytes)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) palette.rimGlow.copy(alpha = 0.16f) else Color.Transparent)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FinderEntryIcon(item = item, size = 44.dp)
        Text(
            text = item.name,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.96f),
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                shadow = textShadow
            )
        )
        Text(
            text = meta,
            maxLines = 1,
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontFeatureSettings = "tnum",
                shadow = textShadow
            )
        )
    }
}

@Composable
private fun FinderEmptyDirectoryState(
    hasQuery: Boolean,
    hasAccess: Boolean,
    onClearQuery: () -> Unit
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
            text = when {
                hasQuery -> "No matching files or folders"
                !hasAccess -> "Grant storage access above to list folders"
                else -> "This folder is empty"
            },
            color = GlassTokens.TextSecondary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        if (hasQuery) {
            Box(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 0.8.dp,
                        highlightStrength = 0.8f,
                        innerHighlightAlpha = 0.1f
                    )
                    .clickable(role = Role.Button, onClick = onClearQuery)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Clear filter",
                    color = GlassTokens.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FinderUnreadableState(
    message: String,
    canGoUp: Boolean,
    onNavigateUp: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = message,
            color = GlassTokens.TextSecondary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canGoUp) {
                Box(
                    modifier = Modifier
                        .liquidGlass(
                            cornerRadius = 99.dp,
                            fill = palette.subtlePillFill,
                            rimGlow = palette.rimGlow,
                            borderWidth = 0.8.dp,
                            highlightStrength = 0.8f,
                            innerHighlightAlpha = 0.1f
                        )
                        .clickable(role = Role.Button, onClick = onNavigateUp)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Go Back",
                        color = GlassTokens.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Box(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = GlassTokens.AccentSubtle,
                        rimGlow = GlassTokens.Accent,
                        borderWidth = 0.8.dp,
                        highlightStrength = 0.9f,
                        innerHighlightAlpha = 0.12f
                    )
                    .clickable(role = Role.Button, onClick = onOpenSystemFiles)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Open System Files",
                    color = GlassTokens.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FinderStatusBar(
    itemCount: Int,
    freeBytes: Long,
    totalBytes: Long,
    currentPath: String
) {
    val label = if (itemCount == 1) "1 item" else "$itemCount items"
    val capacityText = if (totalBytes > 0L) {
        "${FinderEngine.formatFileSize(freeBytes)} available"
    } else {
        currentPath
    }
    val textShadow = rememberGlassTextShadow(0.75f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label · $capacityText",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.78f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
                shadow = textShadow
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Hold item for actions",
            maxLines = 1,
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.65f),
                fontSize = 10.5.sp,
                shadow = textShadow
            )
        )
    }
}

private fun locationIcon(id: String): ImageVector = when (id) {
    "home" -> Icons.Rounded.Home
    "downloads" -> Icons.Rounded.Download
    "documents" -> Icons.Rounded.FolderOpen
    "dcim" -> Icons.Rounded.PhotoCamera
    "pictures" -> Icons.Rounded.Image
    "music" -> Icons.Rounded.MusicNote
    "movies" -> Icons.Rounded.Movie
    else -> Icons.Rounded.FolderOpen
}

private fun formatItemSubtitle(item: FileItem, locale: Locale): String {
    val dateStr = if (item.lastModifiedMs > 0L) {
        SimpleDateFormat("MMM d, HH:mm", locale).format(Date(item.lastModifiedMs))
    } else {
        ""
    }
    val sizeOrCount = if (item.isDirectory) {
        item.childCount?.let { if (it == 1) "1 item" else "$it items" } ?: "Folder"
    } else {
        FinderEngine.formatFileSize(item.sizeBytes)
    }
    return if (dateStr.isEmpty()) sizeOrCount else "$sizeOrCount · $dateStr"
}
