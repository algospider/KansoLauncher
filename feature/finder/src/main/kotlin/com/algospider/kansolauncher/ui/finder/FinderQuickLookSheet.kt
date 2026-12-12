package com.algospider.kansolauncher.ui.finder

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderPreview
import com.algospider.kansolauncher.ui.components.FinderEntryIcon
import com.algospider.kansolauncher.ui.components.KansoModalSheet
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** macOS-inspired Quick Look modal sheet for safe inline image, code/text, and APK package inspection. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun FinderQuickLookSheet(
    item: FileItem,
    preview: FinderPreview?,
    isLoading: Boolean,
    onOpenWith: (FileItem) -> Unit,
    onShare: (FileItem) -> Unit,
    onCopyPath: (FileItem) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val palette = LocalAdaptiveGlassPalette.current
    val readableFill = palette.sheetFill.copy(alpha = maxOf(palette.sheetFill.alpha, 0.72f))

    KansoModalSheet(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("finder_quick_look_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kansoGlass(role = GlassSurfaceRole.Panel, fillOverride = readableFill)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinderEntryIcon(item = item, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            color = GlassTokens.TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Quick Look · ${FinderEngine.formatFileSize(item.sizeBytes)}",
                            color = GlassTokens.TextSecondary,
                            fontSize = 11.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 380.dp)
                        .kansoGlass(role = GlassSurfaceRole.Control, fillOverride = readableFill)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                color = GlassTokens.Accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        preview is FinderPreview.Image -> {
                            QuickLookImageBody(preview = preview)
                        }
                        preview is FinderPreview.Text -> {
                            QuickLookTextBody(preview = preview)
                        }
                        preview is FinderPreview.Apk -> {
                            QuickLookApkBody(preview = preview)
                        }
                        else -> {
                            Text(
                                text = "Inline preview unavailable — use Open With below",
                                color = GlassTokens.TextMuted,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickLookFooterButton(
                        icon = Icons.Rounded.ArrowOutward,
                        label = "Open With",
                        highlighted = true,
                        modifier = Modifier.weight(1f).testTag("quick_look_open"),
                        onClick = {
                            haptics.tap()
                            onOpenWith(item)
                        }
                    )
                    QuickLookFooterButton(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        highlighted = false,
                        modifier = Modifier.weight(1f).testTag("quick_look_share"),
                        onClick = {
                            haptics.tap()
                            onShare(item)
                        }
                    )
                    QuickLookFooterButton(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Path",
                        highlighted = false,
                        modifier = Modifier.weight(1f).testTag("quick_look_copy"),
                        onClick = {
                            haptics.tap()
                            onCopyPath(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLookImageBody(preview: FinderPreview.Image) {
    val thumb by produceState<ImageBitmap?>(initialValue = null, preview.path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val maxDim = maxOf(preview.widthPx, preview.heightPx).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 768) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(preview.path, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val loaded = thumb
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 290.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            CircularProgressIndicator(
                color = GlassTokens.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "${preview.widthPx} × ${preview.heightPx} px",
            color = GlassTokens.TextSecondary,
            fontSize = 11.5.sp,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun QuickLookTextBody(preview: FinderPreview.Text) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 340.dp)
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val lineMeta = if (preview.truncated) {
            "First 16 KB · ${preview.lineCount}+ lines"
        } else {
            "${preview.lineCount} lines"
        }
        Text(
            text = lineMeta,
            color = GlassTokens.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(
            text = preview.content.ifEmpty { "(Empty file)" },
            color = GlassTokens.TextPrimary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun QuickLookApkBody(preview: FinderPreview.Apk) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = preview.appLabel,
            color = GlassTokens.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = preview.packageName,
            color = GlassTokens.Accent,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Version: ${preview.versionName} (code ${preview.versionCode})",
            color = GlassTokens.TextSecondary,
            fontSize = 12.5.sp,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        val sdkLine = buildString {
            preview.minSdk?.let { append("Min SDK $it") }
            if (preview.minSdk != null && preview.targetSdk != null) append("  ·  ")
            preview.targetSdk?.let { append("Target SDK $it") }
        }
        if (sdkLine.isNotEmpty()) {
            Text(
                text = sdkLine,
                color = GlassTokens.TextMuted,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun QuickLookFooterButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .kansoGlass(role = GlassSurfaceRole.Pill, active = highlighted)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) GlassTokens.Accent else GlassTokens.TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            color = if (highlighted) GlassTokens.Accent else GlassTokens.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
