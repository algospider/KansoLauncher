package com.algospider.kansolauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
fun AppIconBadge(
    app: AppEntry,
    modifier: Modifier = Modifier,
    iconCache: AppIconResolver = LocalAppIconResolver.current,
    size: Dp = 28.dp,
    cornerRadius: Dp = 7.dp
) {
    val density = LocalDensity.current
    val sizePx = remember(size, density) {
        with(density) { size.roundToPx() }.coerceAtLeast(24)
    }
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = iconCache.getCached(app, sizePx) ?: iconCache.getCached(app),
        key1 = app.key,
        key2 = sizePx
    ) {
        value = iconCache.getOrLoadIcon(app, sizePx)
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier.size(size)) {
        val loaded = iconBitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            val monogram = remember(app.label) {
                app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(GlassTokens.GlassFillElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = monogram,
                    color = GlassTokens.TextSecondary,
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (app.profileType != ProfileType.PERSONAL) {
            val badgeBg = if (app.profileType == ProfileType.WORK) Color(0xFF17314A) else Color(0xFF281D3A)
            val badgeIcon = if (app.profileType == ProfileType.WORK) Icons.Rounded.WorkOutline else Icons.Rounded.Lock
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = if (app.profileType == ProfileType.WORK) "Work profile" else "Private space",
                    tint = GlassTokens.Accent,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
    }
}

@Composable
fun FinderEntryIcon(
    item: FileItem,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    if (item.isDirectory) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val tabWidth = w * 0.42f
            val tabHeight = h * 0.16f
            val backTop = h * 0.14f
            val bodyTop = h * 0.24f
            val corner = w * 0.14f

            val tabPath = Path().apply {
                moveTo(w * 0.08f, backTop + corner * 0.45f)
                quadraticTo(w * 0.08f, backTop, w * 0.08f + corner * 0.45f, backTop)
                lineTo(tabWidth - corner * 0.35f, backTop)
                quadraticTo(tabWidth + w * 0.03f, backTop, tabWidth + w * 0.07f, backTop + tabHeight * 0.65f)
                lineTo(w * 0.92f - corner * 0.5f, backTop + tabHeight * 0.65f)
                quadraticTo(w * 0.92f, backTop + tabHeight * 0.65f, w * 0.92f, backTop + tabHeight * 0.65f + corner * 0.5f)
                lineTo(w * 0.92f, h * 0.84f)
                lineTo(w * 0.08f, h * 0.84f)
                close()
            }
            drawPath(
                path = tabPath,
                brush = Brush.verticalGradient(0f to Color(0xFF4CA5EC), 1f to Color(0xFF287BC8))
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFF83D0FF),
                    0.55f to Color(0xFF53B2F6),
                    1f to Color(0xFF2F8BDC)
                ),
                topLeft = Offset(w * 0.06f, bodyTop),
                size = Size(w * 0.88f, h * 0.64f),
                cornerRadius = CornerRadius(corner, corner)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.26f),
                topLeft = Offset(w * 0.06f, bodyTop),
                size = Size(w * 0.88f, h * 0.64f),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = w * 0.028f)
            )
        }
    } else {
        val (tint, icon) = when (item.kind) {
            FileKind.IMAGE -> Color(0xFF6DD4FF) to Icons.Rounded.Image
            FileKind.VIDEO -> Color(0xFFFF8E72) to Icons.Rounded.Movie
            FileKind.AUDIO -> Color(0xFF66E4B4) to Icons.Rounded.AudioFile
            FileKind.DOCUMENT -> Color(0xFF7CB8FF) to Icons.Rounded.Description
            FileKind.ARCHIVE -> Color(0xFFFFCA62) to Icons.Rounded.FolderZip
            FileKind.APK -> Color(0xFF5CE0A8) to Icons.Rounded.Android
            FileKind.CODE -> Color(0xFFB39DFF) to Icons.Rounded.Code
            FileKind.FOLDER, FileKind.OTHER -> GlassTokens.TextSecondary to Icons.AutoMirrored.Rounded.InsertDriveFile
        }
        val radius = size * 0.26f
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(radius))
                .background(tint.copy(alpha = 0.14f))
                .border(0.75.dp, tint.copy(alpha = 0.34f), RoundedCornerShape(radius)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun DockFolderMosaicIcon(
    apps: List<AppEntry>,
    size: Dp,
    modifier: Modifier = Modifier,
    iconCache: AppIconResolver = LocalAppIconResolver.current,
    cornerRadius: Dp = 13.dp
) {
    val palette = LocalAdaptiveGlassPalette.current
    val innerPad = (size * 0.1f).coerceIn(3.5.dp, 6.dp)
    val gridGap = (size * 0.06f).coerceIn(2.dp, 3.5.dp)
    val miniSize = ((size - innerPad * 2 - gridGap) / 2f).coerceAtLeast(8.dp)
    val miniCorner = (cornerRadius * 0.36f).coerceIn(3.dp, 5.5.dp)
    val glassFill = palette.subtlePillFill.copy(
        alpha = (palette.subtlePillFill.alpha + 0.16f).coerceIn(0.28f, 0.72f)
    )
    Box(
        modifier = modifier
            .size(size)
            .liquidGlass(
                cornerRadius = cornerRadius,
                fill = glassFill,
                rimGlow = palette.rimGlow,
                borderWidth = 0.9.dp,
                highlightStrength = palette.borderHighlightStrength,
                innerHighlightAlpha = palette.innerHighlightAlpha,
                clipContent = true
            )
            .padding(innerPad),
        contentAlignment = Alignment.Center
    ) {
        if (apps.isEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = GlassTokens.TextSecondary,
                modifier = Modifier.size(size * 0.48f)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gridGap)) {
                for (row in 0 until 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gridGap)) {
                        for (col in 0 until 2) {
                            val app = apps.getOrNull(row * 2 + col)
                            if (app != null) {
                                AppIconBadge(
                                    app = app,
                                    iconCache = iconCache,
                                    size = miniSize,
                                    cornerRadius = miniCorner
                                )
                            } else {
                                Spacer(modifier = Modifier.size(miniSize))
                            }
                        }
                    }
                }
            }
        }
    }
}
