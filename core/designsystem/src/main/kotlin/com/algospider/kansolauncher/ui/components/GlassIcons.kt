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
import com.algospider.kansolauncher.domain.IconStyleMode
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.notificationSummaryFor
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.KansoSquircleShape
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.kansoGlass
import androidx.compose.ui.text.TextStyle

@Composable
fun AppIconBadge(
    app: AppEntry,
    modifier: Modifier = Modifier,
    iconCache: AppIconResolver = LocalAppIconResolver.current,
    size: Dp = 28.dp,
    cornerRadius: Dp = 7.dp,
    allowGlassTile: Boolean = true,
    showNotificationBadge: Boolean = allowGlassTile
) {
    val density = LocalDensity.current
    val appearanceKey = LocalAppIconAppearanceKey.current
    val iconStyle = LocalKansoIconStyle.current
    val palette = LocalAdaptiveGlassPalette.current
    val notifCount = if (showNotificationBadge) {
        notificationSummaryFor(app, LocalKansoNotifications.current)?.count ?: 0
    } else {
        0
    }
    val sizePx = remember(size, density) {
        with(density) { size.roundToPx() }.coerceAtLeast(24)
    }
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = iconCache.getCached(app, sizePx) ?: iconCache.getCached(app),
        key1 = app.key,
        key2 = sizePx,
        key3 = appearanceKey
    ) {
        value = iconCache.getOrLoadIcon(app, sizePx)
    }

    val shape = remember(cornerRadius) { KansoSquircleShape(cornerRadius, smoothing = 0.65f) }
    val useGlassFrame = allowGlassTile && iconStyle != IconStyleMode.ORIGINAL
    val clearTileFill = palette.menuBarFill.copy(
        alpha = (palette.menuBarFill.alpha + 0.08f).coerceIn(0.14f, 0.72f)
    )
    Box(modifier = modifier.size(size)) {
        val loaded = iconBitmap
        if (loaded != null) {
            if (useGlassFrame) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .kansoGlass(
                            role = GlassSurfaceRole.DockIcon,
                            cornerRadius = cornerRadius,
                            active = iconStyle == IconStyleMode.TINTED,
                            fillOverride = if (iconStyle == IconStyleMode.CLEAR) clearTileFill else null
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = loaded,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Image(
                    bitmap = loaded,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
            }
        } else {
            val monogram = remember(app.label) {
                app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .kansoGlass(
                        role = GlassSurfaceRole.DockIcon,
                        cornerRadius = cornerRadius
                    ),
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

        if (showNotificationBadge && notifCount > 0) {
            NotificationBadgeDot(
                count = notifCount,
                compact = size < 32.dp,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        if (app.profileType != ProfileType.PERSONAL) {
            val badgeBg = if (app.profileType == ProfileType.WORK) {
                GlassTokens.ProfileWorkBg
            } else {
                GlassTokens.ProfilePrivateBg
            }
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
                brush = Brush.verticalGradient(0f to GlassTokens.FinderFolderBackTop, 1f to GlassTokens.FinderFolderBackBottom)
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to GlassTokens.FinderFolderFrontTop,
                    0.55f to GlassTokens.FinderFolderFrontMid,
                    1f to GlassTokens.FinderFolderFrontBottom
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
            FileKind.IMAGE -> GlassTokens.FileImage to Icons.Rounded.Image
            FileKind.VIDEO -> GlassTokens.FileVideo to Icons.Rounded.Movie
            FileKind.AUDIO -> GlassTokens.FileAudio to Icons.Rounded.AudioFile
            FileKind.DOCUMENT -> GlassTokens.FileDocument to Icons.Rounded.Description
            FileKind.ARCHIVE -> GlassTokens.FileArchive to Icons.Rounded.FolderZip
            FileKind.APK -> GlassTokens.FileApk to Icons.Rounded.Android
            FileKind.CODE -> GlassTokens.FileCode to Icons.Rounded.Code
            FileKind.FOLDER, FileKind.OTHER -> GlassTokens.TextSecondary to Icons.AutoMirrored.Rounded.InsertDriveFile
        }
        val radius = size * 0.26f
        val fileShape = remember(radius) { KansoSquircleShape(radius, smoothing = 0.65f) }
        Box(
            modifier = modifier
                .size(size)
                .clip(fileShape)
                .background(tint.copy(alpha = 0.14f))
                .border(0.75.dp, tint.copy(alpha = 0.34f), fileShape),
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
    val notifMap = LocalKansoNotifications.current
    val folderNotifCount = remember(apps, notifMap) {
        apps.distinctBy { it.key }.sumOf { notificationSummaryFor(it, notifMap)?.count ?: 0 }
    }
    val innerPad = (size * 0.1f).coerceIn(3.5.dp, 6.dp)
    val gridGap = (size * 0.06f).coerceIn(2.dp, 3.5.dp)
    val miniSize = ((size - innerPad * 2 - gridGap) / 2f).coerceAtLeast(8.dp)
    val miniCorner = (cornerRadius * 0.36f).coerceIn(3.dp, 5.5.dp)
    val dockIconSpec = palette.surfaceSpec(GlassSurfaceRole.DockIcon)
    val glassFill = dockIconSpec.fill
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .kansoGlass(
                    role = GlassSurfaceRole.DockIcon,
                    cornerRadius = cornerRadius,
                    fillOverride = glassFill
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
                                        cornerRadius = miniCorner,
                                        allowGlassTile = false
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
        if (folderNotifCount > 0) {
            NotificationBadgeDot(
                count = folderNotifCount,
                compact = size < 34.dp,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

@Composable
private fun NotificationBadgeDot(
    count: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val label = if (count > 99) "99+" else count.toString()
    if (compact) {
        Box(
            modifier = modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(GlassTokens.NotificationBadgeBg)
        )
    } else {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(GlassTokens.NotificationBadgeBg)
                .padding(horizontal = 4.5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = GlassTokens.NotificationBadgeText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
