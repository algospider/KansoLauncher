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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.DockFolderMosaicIcon
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.formatAppUsageSubtitle
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
internal fun DockSearchBar(
    query: String,
    placeholder: String,
    testTag: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                cornerRadius = 12.dp,
                fill = palette.subtlePillFill,
                rimGlow = palette.rimGlow.copy(alpha = 0.55f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.7f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = GlassTokens.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear filter",
                tint = GlassTokens.TextSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(role = Role.Button, onClick = onClear)
            )
        }
    }
}

@Composable
internal fun DockFolderManagerRow(
    folder: DockFolder,
    allFolders: List<DockFolder>,
    memberApps: List<AppEntry>,
    visibleApps: List<AppEntry>,
    usage: Map<String, AppUsage>,
    nowMs: Long,
    isExpanded: Boolean,
    memberFilter: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    iconCache: AppIconResolver,
    onToggleExpand: () -> Unit,
    onMemberFilterChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onToggleApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val memberKeySet = remember(folder.appKeys) { folder.appKeys.toSet() }
    val eligibleApps = remember(visibleApps, folder, allFolders) {
        SearchEngine.availableAppsForFolderPicker(
            visibleApps = visibleApps,
            targetFolder = folder,
            allFolders = allFolders
        )
    }
    val orderedPickerApps = remember(eligibleApps, memberKeySet, memberFilter, usage) {
        if (memberFilter.isBlank()) {
            eligibleApps.sortedWith(
                compareByDescending<AppEntry> { it.key in memberKeySet }
                    .thenBy { it.label.lowercase() }
            )
        } else {
            SearchEngine.searchApps(
                apps = eligibleApps,
                rawQuery = memberFilter,
                sortMode = AppSortMode.ALPHA,
                usage = usage
            )
        }
    }
    val memberPreview = if (memberApps.isEmpty()) {
        "Empty folder · Tap Apps to add"
    } else {
        "${memberApps.size} ${if (memberApps.size == 1) "app" else "apps"} · ${
            memberApps.take(3).joinToString(", ") { it.label }
        }"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (reducedMotion) {
                    Modifier
                } else {
                    Modifier.animateContentSize(
                        animationSpec = spring(
                            stiffness = MotionTokens.scaledStiffness(380f, animSpeed),
                            dampingRatio = 0.86f
                        )
                    )
                }
            )
            .liquidGlass(
                cornerRadius = 15.dp,
                fill = palette.subtlePillFill,
                rimGlow = if (isExpanded) GlassTokens.Accent.copy(alpha = 0.6f) else palette.rimGlow.copy(alpha = 0.45f),
                borderWidth = 0.8.dp,
                highlightStrength = palette.borderHighlightStrength * 0.75f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.65f
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DockFolderMosaicIcon(
                apps = memberApps,
                iconCache = iconCache,
                size = 38.dp,
                cornerRadius = 10.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onToggleExpand),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = folder.name,
                    color = GlassTokens.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = memberPreview,
                    color = GlassTokens.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (canMoveUp) palette.panelFill else Color.Transparent)
                    .clickable(enabled = canMoveUp, role = Role.Button, onClick = onMoveUp)
                    .semantics { contentDescription = "Move ${folder.name} earlier" }
                    .testTag("dock_folder_up_${folder.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = if (canMoveUp) GlassTokens.TextPrimary else GlassTokens.TextMuted.copy(alpha = 0.3f),
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (canMoveDown) palette.panelFill else Color.Transparent)
                    .clickable(enabled = canMoveDown, role = Role.Button, onClick = onMoveDown)
                    .semantics { contentDescription = "Move ${folder.name} later" }
                    .testTag("dock_folder_down_${folder.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (canMoveDown) GlassTokens.TextPrimary else GlassTokens.TextMuted.copy(alpha = 0.3f),
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isExpanded) GlassTokens.AccentSubtle else palette.panelFill)
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .testTag("dock_folder_edit_${folder.id}")
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isExpanded) "Done" else "Apps",
                    color = if (isExpanded) GlassTokens.Accent else GlassTokens.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassHairline()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.panelFill)
                            .clickable(role = Role.Button) {
                                haptics.tap()
                                onRenameClick()
                            }
                            .testTag("dock_folder_rename_${folder.id}")
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DriveFileRenameOutline,
                                contentDescription = null,
                                tint = GlassTokens.TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Rename",
                                color = GlassTokens.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassTokens.Danger.copy(alpha = 0.14f))
                            .clickable(role = Role.Button) {
                                haptics.threshold()
                                onDeleteClick()
                            }
                            .testTag("dock_folder_delete_${folder.id}")
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = GlassTokens.Danger,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Delete",
                                color = GlassTokens.Danger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (eligibleApps.size > 6) {
                    DockSearchBar(
                        query = memberFilter,
                        placeholder = "Find unassigned apps…",
                        testTag = "dock_folder_filter_${folder.id}",
                        onQueryChange = onMemberFilterChange,
                        onClear = {
                            haptics.tap()
                            onMemberFilterChange("")
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    orderedPickerApps.forEach { app ->
                        val inThisFolder = app.key in memberKeySet
                        val sub = if (inThisFolder) {
                            "In ${folder.name} · ${formatAppUsageSubtitle(SearchEngine.mergedUsage(app, usage), nowMs)}"
                        } else {
                            formatAppUsageSubtitle(SearchEngine.mergedUsage(app, usage), nowMs)
                        }
                        DockManagerAppRow(
                            app = app,
                            rankBadge = null,
                            usageSubtitle = sub,
                            actionLabel = if (inThisFolder) "In Folder" else "Add",
                            isEmphasized = inThisFolder,
                            canMoveUp = false,
                            canMoveDown = false,
                            showReorder = false,
                            iconCache = iconCache,
                            onMoveUp = {},
                            onMoveDown = {},
                            onActionClick = { onToggleApp(app.key) }
                        )
                    }
                }
            }
        }
    }
}
