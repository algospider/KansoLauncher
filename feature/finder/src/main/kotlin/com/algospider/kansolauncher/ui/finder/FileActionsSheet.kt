package com.algospider.kansolauncher.ui.finder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.ui.components.FinderEntryIcon
import com.algospider.kansolauncher.ui.components.SheetActionRow
import com.algospider.kansolauncher.ui.components.SheetLiquidDragHandle
import com.algospider.kansolauncher.ui.theme.BindScrollStateBoundaryHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun FileActionsSheet(
    item: FileItem,
    onOpen: (FileItem) -> Unit,
    onOpenWith: (FileItem) -> Unit,
    onShare: (FileItem) -> Unit,
    onCopyPath: (FileItem) -> Unit,
    onRename: (FileItem, String) -> Unit,
    onDelete: (FileItem) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    var showRenameDialog by remember(item.path) { mutableStateOf(false) }
    var renameText by remember(item.path) { mutableStateOf(item.name) }
    var confirmDelete by remember(item.path) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetFill,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("file_actions_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            val fileScroll = rememberScrollState()
            BindScrollStateBoundaryHaptics(state = fileScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(fileScroll)
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            cornerRadius = 16.dp,
                            fill = palette.subtlePillFill,
                            rimGlow = palette.rimGlow,
                            borderWidth = 0.75.dp,
                            highlightStrength = palette.borderHighlightStrength * 0.75f,
                            innerHighlightAlpha = palette.innerHighlightAlpha * 0.8f
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinderEntryIcon(item = item, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            color = GlassTokens.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = if (item.isDirectory) {
                            val count = item.childCount
                            if (count != null) "$count items · Folder" else "Folder"
                        } else {
                            FinderEngine.formatFileSize(item.sizeBytes)
                        }
                        Text(
                            text = "$meta · ${item.path}",
                            color = GlassTokens.TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SheetActionRow(
                    label = if (item.isDirectory) "Open Folder" else "Open",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    modifier = Modifier.testTag("file_action_open")
                ) {
                    onOpen(item)
                    onDismiss()
                }

                if (!item.isDirectory) {
                    SheetActionRow(
                        label = "Open With…",
                        leadingIcon = Icons.Rounded.ArrowOutward,
                        modifier = Modifier.testTag("file_action_open_with")
                    ) {
                        onOpenWith(item)
                    }
                    SheetActionRow(
                        label = "Share",
                        leadingIcon = Icons.Rounded.Share,
                        modifier = Modifier.testTag("file_action_share")
                    ) {
                        onShare(item)
                    }
                }

                SheetActionRow(
                    label = "Rename",
                    leadingIcon = Icons.Rounded.DriveFileRenameOutline,
                    modifier = Modifier.testTag("file_action_rename")
                ) {
                    haptics.tap()
                    renameText = item.name
                    showRenameDialog = true
                }

                SheetActionRow(
                    label = "Copy Path",
                    leadingIcon = Icons.Rounded.ContentCopy,
                    modifier = Modifier.testTag("file_action_copy_path")
                ) {
                    onCopyPath(item)
                }

                SheetActionRow(
                    label = if (confirmDelete) "Confirm Delete '${item.name}'" else "Delete",
                    leadingIcon = Icons.Rounded.DeleteOutline,
                    textColor = GlassTokens.Danger,
                    showDivider = false,
                    modifier = Modifier.testTag("file_action_delete")
                ) {
                    if (confirmDelete) {
                        haptics.confirm()
                        onDelete(item)
                    } else {
                        haptics.threshold()
                        confirmDelete = true
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = palette.sheetFill,
            titleContentColor = GlassTokens.TextPrimary,
            textContentColor = GlassTokens.TextSecondary,
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("New name") },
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
                val trimmed = renameText.trim()
                TextButton(
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        haptics.confirm()
                        showRenameDialog = false
                        onRename(item, trimmed)
                    }
                ) {
                    Text(
                        text = "Save",
                        color = if (trimmed.isNotEmpty()) GlassTokens.Accent else GlassTokens.TextMuted
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = GlassTokens.TextSecondary)
                }
            }
        )
    }
}
