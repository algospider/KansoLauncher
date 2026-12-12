package com.algospider.kansolauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.liquidGlass
import kotlinx.coroutines.launch
import java.util.Locale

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
            haptics.scrollDetent(strong = false)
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
