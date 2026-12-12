package com.algospider.kansolauncher.ui.finder

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderBreadcrumb
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.ui.theme.BindScrollStateBoundaryHaptics
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.liquidGlass
import java.util.Date

@Composable
internal fun FinderLocationsStrip(
    locations: List<FinderLocation>,
    currentPath: String,
    airBridgeInstalled: Boolean,
    onSelectLocation: (FinderLocation) -> Unit,
    onOpenAirBridgeFiles: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    val stripScroll = rememberScrollState()
    BindScrollStateBoundaryHaptics(state = stripScroll)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(stripScroll)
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
internal fun FinderSidebar(
    locations: List<FinderLocation>,
    currentPath: String,
    airBridgeInstalled: Boolean,
    onSelectLocation: (FinderLocation) -> Unit,
    onOpenAirBridgeFiles: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    val sidebarScroll = rememberScrollState()
    BindScrollStateBoundaryHaptics(state = sidebarScroll)
    Column(
        modifier = Modifier
            .width(164.dp)
            .verticalScroll(sidebarScroll)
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
internal fun FinderBreadcrumbsBar(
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
internal fun FinderFilterAndSortRow(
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
