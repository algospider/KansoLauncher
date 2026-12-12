package com.algospider.kansolauncher.ui.finder

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.ui.components.FinderEntryIcon
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun StorageAccessPromptCard(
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
internal fun FinderFileListRow(
    item: FileItem,
    locale: Locale,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberPressScale(interactionSource)
    val subtitle = remember(item, locale) { formatItemSubtitle(item, locale) }
    val textShadow = rememberGlassTextShadow(0.75f)

    Column(modifier = modifier.fillMaxWidth()) {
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
internal fun FinderFileGridTile(
    item: FileItem,
    locale: Locale,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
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
        modifier = modifier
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
internal fun FinderEmptyDirectoryState(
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
internal fun FinderUnreadableState(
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
internal fun FinderStatusBar(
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
