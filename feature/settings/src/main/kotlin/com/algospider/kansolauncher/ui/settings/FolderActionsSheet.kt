package com.algospider.kansolauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.DockFolderMosaicIcon
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.SheetActionRow
import com.algospider.kansolauncher.ui.components.SheetLiquidDragHandle
import com.algospider.kansolauncher.ui.theme.BindScrollStateBoundaryHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun FolderActionsSheet(
    folder: DockFolder,
    allFolders: List<DockFolder>,
    allApps: List<AppEntry>,
    hiddenKeys: Set<String>,
    usage: Map<String, AppUsage>,
    iconCache: AppIconResolver,
    onOpenInDock: () -> Unit,
    onOpenManagerFolders: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onToggleAppInFolder: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val visibleApps = remember(allApps, hiddenKeys) {
        allApps.filter { it.key !in hiddenKeys }
    }
    val pickerApps = remember(visibleApps, folder, allFolders) {
        SearchEngine.availableAppsForFolderPicker(
            visibleApps = visibleApps,
            targetFolder = folder,
            allFolders = allFolders
        )
    }
    val visibleAppByKey = remember(visibleApps) { visibleApps.associateBy { it.key } }
    val memberApps = remember(folder.appKeys, visibleAppByKey, usage) {
        folder.appKeys.mapNotNull { visibleAppByKey[it] }
            .sortedByDescending { SearchEngine.usageScore(SearchEngine.mergedUsage(it, usage)) }
    }
    var showRenameDialog by remember(folder.id) { mutableStateOf(false) }
    var confirmDelete by remember(folder.id) { mutableStateOf(false) }
    var showAddAppsPicker by remember(folder.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetFill,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("folder_actions_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            val folderScroll = rememberScrollState()
            BindScrollStateBoundaryHaptics(state = folderScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(folderScroll)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DockFolderMosaicIcon(
                        apps = memberApps,
                        iconCache = iconCache,
                        size = 46.dp,
                        cornerRadius = 13.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = folder.name,
                            color = GlassTokens.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${memberApps.size} ${if (memberApps.size == 1) "app" else "apps"} · Dock folder",
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                GlassHairline()

                SheetActionRow(
                    label = "Open in Dock Wheel",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    modifier = Modifier.testTag("folder_open_in_dock")
                ) {
                    onOpenInDock()
                }

                SheetActionRow(
                    label = if (showAddAppsPicker) "Hide App Picker" else "Add / Remove Apps (${memberApps.size})",
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier.testTag("folder_edit_apps_btn")
                ) {
                    val expanding = !showAddAppsPicker
                    if (expanding) haptics.morphExpand() else haptics.morphCollapse()
                    showAddAppsPicker = expanding
                }

                AnimatedVisibility(
                    visible = showAddAppsPicker,
                    enter = if (reducedMotion) {
                        fadeIn(tween(MotionTokens.REDUCED_FADE_MS))
                    } else {
                        expandVertically(spring(dampingRatio = 0.88f, stiffness = MotionTokens.scaledStiffness(360f, animSpeed))) +
                            scaleIn(initialScale = 0.94f, animationSpec = MotionTokens.morphExpandSpring(animSpeed)) +
                            fadeIn(tween(MotionTokens.scaledMs(185, animSpeed)))
                    },
                    exit = if (reducedMotion) {
                        fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
                    } else {
                        shrinkVertically(tween(MotionTokens.scaledMs(155, animSpeed))) +
                            fadeOut(tween(MotionTokens.scaledMs(130, animSpeed)))
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val memberKeySet = folder.appKeys.toSet()
                        pickerApps
                            .sortedWith(
                                compareByDescending<AppEntry> { it.key in memberKeySet }
                                    .thenBy { it.label.lowercase() }
                            )
                            .forEach { app ->
                                val inFolder = app.key in memberKeySet
                                DockManagerAppRow(
                                    app = app,
                                    rankBadge = null,
                                    usageSubtitle = if (inFolder) "In ${folder.name}" else "Tap to add",
                                    actionLabel = if (inFolder) "In Folder" else "Add",
                                    isEmphasized = inFolder,
                                    canMoveUp = false,
                                    canMoveDown = false,
                                    showReorder = false,
                                    iconCache = iconCache,
                                    onMoveUp = {},
                                    onMoveDown = {},
                                    onActionClick = { onToggleAppInFolder(app.key) }
                                )
                            }
                        GlassHairline()
                    }
                }

                SheetActionRow(
                    label = "Manage All Folders",
                    leadingIcon = Icons.Rounded.Folder,
                    modifier = Modifier.testTag("folder_manage_all")
                ) {
                    onOpenManagerFolders()
                }

                SheetActionRow(
                    label = "Rename Folder",
                    leadingIcon = Icons.Rounded.DriveFileRenameOutline,
                    modifier = Modifier.testTag("folder_rename_btn")
                ) {
                    haptics.tap()
                    showRenameDialog = true
                }

                SheetActionRow(
                    label = "Delete Folder",
                    leadingIcon = Icons.Rounded.DeleteOutline,
                    textColor = GlassTokens.Danger,
                    showDivider = false,
                    modifier = Modifier.testTag("folder_delete_btn")
                ) {
                    haptics.threshold()
                    confirmDelete = true
                }
            }
        }
    }

    if (showRenameDialog) {
        FolderNameDialog(
            title = "Rename Folder",
            initialName = folder.name,
            confirmLabel = "Save",
            onConfirm = { newName ->
                showRenameDialog = false
                onRenameFolder(newName)
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (confirmDelete) {
        ConfirmDeleteFolderDialog(
            folderName = folder.name,
            appCount = memberApps.size,
            onConfirm = {
                confirmDelete = false
                onDeleteFolder()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FolderNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    var text by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = text.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetFill,
        titleContentColor = GlassTokens.TextPrimary,
        textContentColor = GlassTokens.TextSecondary,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 24) text = it },
                singleLine = true,
                label = { Text("Folder name") },
                placeholder = { Text("e.g. Work, Finance, Social") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GlassTokens.Accent,
                    unfocusedBorderColor = GlassTokens.SpecularTopLeft,
                    focusedLabelColor = GlassTokens.Accent,
                    unfocusedLabelColor = GlassTokens.TextSecondary,
                    focusedTextColor = GlassTokens.TextPrimary,
                    unfocusedTextColor = GlassTokens.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { testTagsAsResourceId = true }
                    .testTag("folder_name_input")
            )
        },
        confirmButton = {
            TextButton(
                enabled = trimmed.isNotEmpty(),
                modifier = Modifier.testTag("folder_name_confirm"),
                onClick = {
                    haptics.confirm()
                    onConfirm(trimmed)
                }
            ) {
                Text(
                    text = confirmLabel,
                    color = if (trimmed.isNotEmpty()) GlassTokens.Accent else GlassTokens.TextMuted
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GlassTokens.TextSecondary)
            }
        }
    )
}

@Composable
internal fun ConfirmDeleteFolderDialog(
    folderName: String,
    appCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetFill,
        titleContentColor = GlassTokens.TextPrimary,
        textContentColor = GlassTokens.TextSecondary,
        title = { Text("Delete \"$folderName\"?") },
        text = {
            Text(
                text = if (appCount > 0) {
                    "Apps inside ($appCount) will stay installed and return to your Dock automatically."
                } else {
                    "Remove this empty Dock folder?"
                }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.confirm()
                    onConfirm()
                }
            ) {
                Text("Delete", color = GlassTokens.Danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GlassTokens.TextSecondary)
            }
        }
    )
}

