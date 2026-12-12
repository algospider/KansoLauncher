package com.algospider.kansolauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.glassPanel
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.specularBorderBrush
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    fill: Color = LocalAdaptiveGlassPalette.current.panelFill,
    borderWidth: Dp = 1.dp,
    highlightStrength: Float = LocalAdaptiveGlassPalette.current.borderHighlightStrength,
    contentAlignment: Alignment = Alignment.TopStart,
    rimGlow: Color? = LocalAdaptiveGlassPalette.current.rimGlow,
    innerHighlightAlpha: Float = LocalAdaptiveGlassPalette.current.innerHighlightAlpha,
    clipContent: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.liquidGlass(
            cornerRadius = cornerRadius,
            fill = fill,
            rimGlow = rimGlow,
            borderWidth = borderWidth,
            highlightStrength = highlightStrength,
            innerHighlightAlpha = innerHighlightAlpha,
            clipContent = clipContent
        ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun GlassHairline(
    modifier: Modifier = Modifier,
    color: Color = GlassTokens.DividerHairline
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.75.dp,
        color = color
    )
}

@Composable
fun GlassVerticalHairline(
    modifier: Modifier = Modifier,
    height: Dp = 26.dp,
    color: Color = GlassTokens.DividerHairline
) {
    Box(
        modifier = modifier
            .width(1.dp)
            .height(height)
            .clip(RoundedCornerShape(0.5.dp))
            .background(color)
    )
}

@Composable
fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) MotionTokens.PRESS_SCALE else 1f,
        animationSpec = MotionTokens.pressSpring(),
        label = "kansoPressScale"
    )
    return scale
}

@Composable
fun AppIconBadge(
    app: AppEntry,
    iconCache: AppIconCache,
    modifier: Modifier = Modifier,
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
            val badgeBg = if (app.profileType == ProfileType.WORK) {
                Color(0xFF17314A)
            } else {
                Color(0xFF281D3A)
            }
            val badgeIcon = if (app.profileType == ProfileType.WORK) {
                Icons.Rounded.WorkOutline
            } else {
                Icons.Rounded.Lock
            }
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
fun FinderDockIcon(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 11.dp
) {
    val palette = LocalAdaptiveGlassPalette.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val crPx = minOf(cornerRadius.toPx(), this.size.minDimension / 2f)
            val cr = CornerRadius(crPx, crPx)

            // Left plane: rich Finder azure gradient
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF5FC0FF),
                    0.55f to Color(0xFF2B87F3),
                    1.0f to Color(0xFF155AD0)
                ),
                cornerRadius = cr
            )

            // Right plane: frosted ice-silver Liquid Glass with signature curved nose profile
            val rightPlane = Path().apply {
                moveTo(w * 0.53f, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(w * 0.50f, h)
                cubicTo(
                    w * 0.49f, h * 0.78f,
                    w * 0.49f, h * 0.65f,
                    w * 0.43f, h * 0.57f
                )
                lineTo(w * 0.49f, h * 0.55f)
                cubicTo(
                    w * 0.46f, h * 0.36f,
                    w * 0.48f, h * 0.16f,
                    w * 0.53f, 0f
                )
                close()
            }
            drawPath(
                path = rightPlane,
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFFF3F8FF),
                    0.55f to Color(0xFFDFECFC),
                    1.0f to Color(0xFFC2D9F4)
                )
            )

            // Sculpted center ridge along the nose split
            val ridgePath = Path().apply {
                moveTo(w * 0.53f, 0f)
                cubicTo(
                    w * 0.48f, h * 0.16f,
                    w * 0.46f, h * 0.36f,
                    w * 0.49f, h * 0.55f
                )
                lineTo(w * 0.43f, h * 0.57f)
                cubicTo(
                    w * 0.49f, h * 0.65f,
                    w * 0.49f, h * 0.78f,
                    w * 0.50f, h
                )
            }
            drawPath(
                path = ridgePath,
                color = Color(0x38082347),
                style = Stroke(width = (w * 0.028f).coerceAtLeast(1f), cap = StrokeCap.Round)
            )

            // Crisp Finder eyes
            val eyeColor = Color(0xFF0E2644)
            val eyeWidth = w * 0.082f
            val eyeHeight = h * 0.165f
            val eyeRadius = CornerRadius(eyeWidth / 2f, eyeWidth / 2f)
            val eyeTop = h * 0.285f
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(w * 0.275f, eyeTop),
                size = Size(eyeWidth, eyeHeight),
                cornerRadius = eyeRadius
            )
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(w * 0.643f, eyeTop),
                size = Size(eyeWidth, eyeHeight),
                cornerRadius = eyeRadius
            )

            // Finder smile
            val smilePath = Path().apply {
                moveTo(w * 0.25f, h * 0.665f)
                cubicTo(
                    w * 0.38f, h * 0.81f,
                    w * 0.62f, h * 0.81f,
                    w * 0.75f, h * 0.665f
                )
            }
            drawPath(
                path = smilePath,
                color = eyeColor,
                style = Stroke(width = (w * 0.068f).coerceAtLeast(2f), cap = StrokeCap.Round)
            )

            // Liquid Glass top specular sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.28f),
                    0.38f to Color.Transparent
                ),
                cornerRadius = cr
            )

            // Crisp 45° specular rim stroke
            val strokePx = 0.9.dp.toPx()
            val half = strokePx / 2f
            val insetCr = (crPx - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = specularBorderBrush(
                    highlightAlpha = palette.borderHighlightStrength,
                    rimGlow = palette.rimGlow
                ),
                topLeft = Offset(half, half),
                size = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(insetCr, insetCr),
                style = Stroke(width = strokePx)
            )
        }
    }
}

@Composable
fun SpotlightDockIcon(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 11.dp
) {
    val palette = LocalAdaptiveGlassPalette.current

    Box(
        modifier = modifier
            .size(size)
            .liquidGlass(
                cornerRadius = cornerRadius,
                fill = palette.elevatedFill,
                secondaryFill = palette.dockFill,
                rimGlow = palette.rimGlow,
                borderWidth = 1.dp,
                highlightStrength = palette.borderHighlightStrength,
                innerHighlightAlpha = palette.innerHighlightAlpha,
                clipContent = true
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val lensCenter = Offset(this.size.width * 0.435f, this.size.height * 0.435f)
            val lensRadius = minDim * 0.215f

            // Subtle rimGlow halo behind the lens
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.rimGlow.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = lensCenter,
                    radius = lensRadius * 1.95f
                ),
                center = lensCenter,
                radius = lensRadius * 1.95f
            )

            // Frosted glass lens body
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        palette.rimGlow.copy(alpha = 0.08f)
                    ),
                    start = Offset(lensCenter.x - lensRadius, lensCenter.y - lensRadius),
                    end = Offset(lensCenter.x + lensRadius, lensCenter.y + lensRadius)
                ),
                center = lensCenter,
                radius = lensRadius
            )

            // Magnifying glass handle
            val handleStart = Offset(
                x = lensCenter.x + lensRadius * 0.707f,
                y = lensCenter.y + lensRadius * 0.707f
            )
            val handleEnd = Offset(
                x = this.size.width * 0.765f,
                y = this.size.height * 0.765f
            )
            val strokePx = (minDim * 0.078f).coerceAtLeast(2.dp.toPx())
            drawLine(
                color = GlassTokens.TextPrimary.copy(alpha = 0.95f),
                start = handleStart,
                end = handleEnd,
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )

            // Magnifying glass rim
            drawCircle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.96f),
                center = lensCenter,
                radius = lensRadius,
                style = Stroke(width = strokePx)
            )

            // Specular glint inside upper-left of lens
            val glintInset = lensRadius * 0.34f
            drawArc(
                color = Color.White.copy(alpha = 0.55f),
                startAngle = 205f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = Offset(
                    x = lensCenter.x - lensRadius + glintInset,
                    y = lensCenter.y - lensRadius + glintInset
                ),
                size = Size(
                    width = (lensRadius - glintInset) * 2f,
                    height = (lensRadius - glintInset) * 2f
                ),
                style = Stroke(width = (strokePx * 0.48f).coerceAtLeast(1f), cap = StrokeCap.Round)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassDockIcon(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    onLongClick: (() -> Unit)? = null,
    onBoundsChanged: ((LaunchBounds) -> Unit)? = null,
    iconSize: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val isActive = pressed || focused || hovered

    val liftProgress by animateFloatAsState(
        targetValue = if (isActive && !reducedMotion) 1f else 0f,
        animationSpec = MotionTokens.dockLiftSpring(),
        label = "dockLiftProgress"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = when {
            isActive && reducedMotion -> 0.28f
            isActive -> 0.44f
            else -> 0f
        },
        animationSpec = if (reducedMotion) tween(MotionTokens.REDUCED_FADE_MS) else MotionTokens.dockLiftSpring(),
        label = "dockHaloAlpha"
    )
    val liftMaxPx = remember(density) { with(density) { 4.5.dp.toPx() } }

    Box(
        modifier = modifier
            .size(iconSize)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (onBoundsChanged != null) {
                    Modifier.onGloballyPositioned { coords ->
                        val r = coords.boundsInWindow()
                        onBoundsChanged(
                            LaunchBounds(
                                r.left.roundToInt(),
                                r.top.roundToInt(),
                                r.right.roundToInt(),
                                r.bottom.roundToInt()
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                if (!reducedMotion) {
                    val s = 1f + (0.16f * liftProgress)
                    scaleX = s
                    scaleY = s
                    translationY = -liftMaxPx * liftProgress
                    transformOrigin = TransformOrigin(0.5f, 0.78f)
                }
            }
            .drawBehind {
                if (haloAlpha > 0.005f) {
                    val haloRadius = this.size.maxDimension * 0.92f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.rimGlow.copy(alpha = haloAlpha),
                                palette.rimGlow.copy(alpha = haloAlpha * 0.35f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloRadius
                        ),
                        center = center,
                        radius = haloRadius
                    )
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    accessibilityLabel: String = text,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassPanel(
                cornerRadius = 99.dp,
                fill = palette.subtlePillFill,
                highlightStrength = palette.borderHighlightStrength * 0.9f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = accessibilityLabel }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text,
            color = GlassTokens.TextPrimary.copy(alpha = 0.94f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun AlphabetScrubRail(
    letters: List<Char>,
    apps: List<AppEntry>,
    listState: LazyListState,
    headerItemCount: Int,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty()) return

    val scope = rememberCoroutineScope()
    AlphabetScrubRailContent(
        letters = letters,
        apps = apps,
        headerItemCount = headerItemCount,
        modifier = modifier
    ) { ch ->
        val targetIdx = apps.indexOfFirst { it.sectionChar == ch }
        if (targetIdx >= 0) {
            val listIndex = (headerItemCount + targetIdx).coerceAtLeast(0)
            scope.launch {
                listState.scrollToItem(listIndex)
            }
        }
    }
}

@Composable
fun GridAlphabetScrubRail(
    letters: List<Char>,
    apps: List<AppEntry>,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    headerItemCount: Int = 0,
    onJumpToLetter: ((Char) -> Unit)? = null
) {
    if (letters.isEmpty()) return

    val scope = rememberCoroutineScope()
    AlphabetScrubRailContent(
        letters = letters,
        apps = apps,
        headerItemCount = headerItemCount,
        modifier = modifier
    ) { ch ->
        val targetIdx = apps.indexOfFirst { it.sectionChar == ch }
        if (targetIdx >= 0) {
            val gridIndex = (headerItemCount + targetIdx).coerceAtLeast(0)
            scope.launch {
                gridState.scrollToItem(gridIndex)
            }
        }
        onJumpToLetter?.invoke(ch)
    }
}

@Composable
private fun AlphabetScrubRailContent(
    letters: List<Char>,
    apps: List<AppEntry>,
    headerItemCount: Int,
    modifier: Modifier = Modifier,
    onSelectChar: (Char) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val reducedMotion = LocalReducedMotion.current
    val palette = LocalAdaptiveGlassPalette.current
    var activeScrubChar by remember { mutableStateOf<Char?>(null) }
    var railHeightPx by remember { mutableIntStateOf(1) }

    fun jumpToY(y: Float) {
        if (letters.isEmpty() || railHeightPx <= 0) return
        val idx = ((y / railHeightPx) * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val ch = letters[idx]
        if (activeScrubChar != ch) {
            activeScrubChar = ch
            haptics.tick()
            onSelectChar(ch)
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val displayStep = remember(letters.size, maxHeight) {
            val capacity = ((maxHeight * 0.90f) / 13.dp).toInt().coerceAtLeast(6)
            if (letters.size <= capacity) 1 else ((letters.size + capacity - 1) / capacity).coerceAtLeast(2)
        }
        val visibleLetters = remember(letters, displayStep) {
            if (displayStep <= 1) letters
            else letters.filterIndexed { i, _ -> i % displayStep == 0 || i == letters.lastIndex }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.90f)
                .width(30.dp)
                .padding(end = 4.dp)
                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(letters, apps, headerItemCount) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        try {
                            jumpToY(down.position.y)
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                jumpToY(change.position.y)
                                change.consume()
                            }
                        } finally {
                            activeScrubChar = null
                        }
                    }
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            visibleLetters.forEach { ch ->
                val active = activeScrubChar == ch
                Text(
                    text = ch.toString(),
                    style = TextStyle(
                        color = if (active) GlassTokens.Accent else GlassTokens.TextMuted,
                        fontSize = if (active) 12.sp else 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
        }

        AnimatedVisibility(
            visible = activeScrubChar != null,
            enter = fadeIn(tween(if (reducedMotion) 60 else 90)),
            exit = fadeOut(tween(if (reducedMotion) 60 else 120)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val ch = activeScrubChar ?: return@AnimatedVisibility
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .liquidGlass(
                        cornerRadius = 35.dp,
                        fill = palette.elevatedFill,
                        rimGlow = palette.rimGlow,
                        highlightStrength = 1.35f,
                        innerHighlightAlpha = palette.innerHighlightAlpha
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString().uppercase(Locale.US),
                    color = GlassTokens.TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun WindowCloseButton(
    closeTestTag: String,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)

    Box(
        modifier = modifier
            .testTag(closeTestTag)
            .size(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                cornerRadius = 99.dp,
                fill = palette.subtlePillFill,
                rimGlow = palette.rimGlow.copy(alpha = 0.45f),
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
                    onClose()
                }
            )
            .semantics { contentDescription = closeDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = GlassTokens.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun FinderEntryIcon(
    item: FileItem,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    if (item.isDirectory) {
        Canvas(
            modifier = modifier.size(size)
        ) {
            val w = this.size.width
            val h = this.size.height
            val tabWidth = w * 0.42f
            val tabHeight = h * 0.16f
            val backTop = h * 0.14f
            val bodyTop = h * 0.24f
            val corner = w * 0.14f

            // Back folder silhouette + tab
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
                brush = Brush.verticalGradient(
                    0f to Color(0xFF4CA5EC),
                    1f to Color(0xFF287BC8)
                )
            )

            // Front macOS sky-blue folder face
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
            // Subtle top highlight crease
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
