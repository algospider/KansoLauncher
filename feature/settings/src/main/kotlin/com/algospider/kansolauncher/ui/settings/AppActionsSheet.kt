package com.algospider.kansolauncher.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.ProfileTag
import com.algospider.kansolauncher.ui.components.SheetActionRow
import com.algospider.kansolauncher.ui.components.SheetLiquidDragHandle
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.theme.BindScrollStateBoundaryHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun AppActionsSheet(
    overlay: LauncherOverlay.AppActions,
    prefs: LauncherPrefs,
    maxPinned: Int,
    isDefaultHome: Boolean,
    iconCache: AppIconResolver,
    onPinToggle: (AppEntry) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onCreateDockFolder: (String, List<String>) -> Unit,
    onToggleAppInFolder: (String, String) -> Unit,
    onShortcutClick: (AppShortcutSummary, LaunchBounds?) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onHideApp: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalKansoHaptics.current
    val target = overlay.app
    val pinnedIdx = prefs.pinnedKeys.indexOf(target.key)
    val isPinned = pinnedIdx >= 0
    val dockFull = !isPinned && prefs.pinnedKeys.size >= maxPinned
    val currentFolder = prefs.dockFolders.firstOrNull { target.key in it.appKeys }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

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
                .testTag("app_actions_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            val appActionsScroll = rememberScrollState()
            BindScrollStateBoundaryHaptics(state = appActionsScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(appActionsScroll)
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = MotionTokens.scaledStiffness(350f, animSpeed)
                                )
                            )
                        }
                    )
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
                    AppIconBadge(
                        app = target,
                        iconCache = iconCache,
                        size = 40.dp,
                        cornerRadius = 10.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = target.label,
                                color = GlassTokens.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (target.profileType != ProfileType.PERSONAL) {
                                ProfileTag(target.profileType)
                            }
                        }
                        Text(
                            text = target.packageName,
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                when {
                    overlay.isLoadingShortcuts -> {
                        Text(
                            text = "Loading app shortcuts…",
                            color = GlassTokens.TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        GlassHairline()
                    }
                    !isDefaultHome -> {
                        Text(
                            text = "Set Kanso as Home to unlock app shortcuts",
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        GlassHairline()
                    }
                    overlay.shortcuts.isNotEmpty() -> {
                        Text(
                            text = "Shortcuts",
                            color = GlassTokens.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                        overlay.shortcuts.take(5).forEach { shortcut ->
                            var rowBounds by remember { mutableStateOf<LaunchBounds?>(null) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInWindow()
                                        rowBounds = LaunchBounds(
                                            rect.left.roundToInt(),
                                            rect.top.roundToInt(),
                                            rect.right.roundToInt(),
                                            rect.bottom.roundToInt()
                                        )
                                    }
                                    .clickable { onShortcutClick(shortcut, rowBounds) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowOutward,
                                    contentDescription = null,
                                    tint = GlassTokens.Accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = shortcut.longLabel ?: shortcut.shortLabel,
                                    color = GlassTokens.TextPrimary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        GlassHairline()
                    }
                    else -> {
                        GlassHairline()
                    }
                }

                if (isPinned && pinnedIdx > 0) {
                    SheetActionRow(
                        label = "Move Left in Dock",
                        leadingIcon = Icons.Rounded.ChevronLeft,
                        modifier = Modifier.testTag("sheet_move_left")
                    ) {
                        onMovePinned(target.key, -1)
                        onDismiss()
                    }
                }
                if (isPinned && pinnedIdx < prefs.pinnedKeys.lastIndex) {
                    SheetActionRow(
                        label = "Move Right in Dock",
                        leadingIcon = Icons.Rounded.ChevronRight,
                        modifier = Modifier.testTag("sheet_move_right")
                    ) {
                        onMovePinned(target.key, 1)
                        onDismiss()
                    }
                }

                val pinLabel = when {
                    isPinned -> "Unpin from Dock"
                    dockFull -> "Dock full (${prefs.pinnedKeys.size}/$maxPinned)"
                    else -> "Pin to Dock (${prefs.pinnedKeys.size}/$maxPinned)"
                }
                SheetActionRow(
                    label = pinLabel,
                    textColor = if (dockFull) GlassTokens.TextMuted else GlassTokens.TextPrimary,
                    modifier = Modifier.testTag("sheet_pin_action")
                ) {
                    onPinToggle(target)
                    if (!dockFull) onDismiss()
                }

                SheetActionRow(
                    label = if (currentFolder != null) {
                        "In Folder '${currentFolder.name}' · Change"
                    } else {
                        "Add to Dock Folder…"
                    },
                    leadingIcon = Icons.Rounded.Folder,
                    modifier = Modifier.testTag("sheet_folder_action")
                ) {
                    val expanding = !showFolderPicker
                    if (expanding) haptics.morphExpand() else haptics.morphCollapse()
                    showFolderPicker = expanding
                }

                AnimatedVisibility(
                    visible = showFolderPicker,
                    enter = if (reducedMotion) {
                        fadeIn(tween(MotionTokens.REDUCED_FADE_MS))
                    } else {
                        expandVertically(
                            spring(
                                dampingRatio = 0.88f,
                                stiffness = MotionTokens.scaledStiffness(360f, animSpeed)
                            )
                        ) +
                            scaleIn(initialScale = 0.94f, animationSpec = MotionTokens.morphExpandSpring(animSpeed)) +
                            fadeIn(tween(MotionTokens.scaledMs(180, animSpeed)))
                    },
                    exit = if (reducedMotion) {
                        fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
                    } else {
                        shrinkVertically(tween(MotionTokens.scaledMs(140, animSpeed))) +
                            fadeOut(tween(MotionTokens.scaledMs(125, animSpeed)))
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            prefs.dockFolders.forEach { folder ->
                                val inThisFolder = currentFolder?.id == folder.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (inThisFolder) GlassTokens.AccentSubtle else palette.panelFill)
                                        .clickable(role = Role.Button) {
                                            haptics.threshold()
                                            onToggleAppInFolder(folder.id, target.key)
                                            onDismiss()
                                        }
                                        .testTag("sheet_folder_chip_${folder.id}")
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = if (inThisFolder) "✓ ${folder.name}" else folder.name,
                                        color = if (inThisFolder) GlassTokens.Accent else GlassTokens.TextPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(GlassTokens.AccentSubtle)
                                    .clickable(role = Role.Button) {
                                        haptics.tap()
                                        showCreateFolderDialog = true
                                    }
                                    .testTag("sheet_folder_new_btn")
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "+ New Folder",
                                    color = GlassTokens.Accent,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        GlassHairline()
                    }
                }

                SheetActionRow(
                    label = "App Info",
                    modifier = Modifier.testTag("sheet_app_info")
                ) {
                    haptics.tap()
                    onAppInfo(target)
                }

                SheetActionRow(
                    label = "Hide from Kanso",
                    modifier = Modifier.testTag("sheet_hide_app")
                ) {
                    onHideApp(target)
                }

                SheetActionRow(
                    label = "Uninstall",
                    textColor = GlassTokens.Danger,
                    showDivider = false,
                    modifier = Modifier.testTag("sheet_uninstall")
                ) {
                    haptics.threshold()
                    onUninstall(target)
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        FolderNameDialog(
            title = "New Dock Folder",
            initialName = "",
            confirmLabel = "Create",
            onConfirm = { cleanName ->
                showCreateFolderDialog = false
                onCreateDockFolder(cleanName, listOf(target.key))
                onDismiss()
            },
            onDismiss = { showCreateFolderDialog = false }
        )
    }
}

