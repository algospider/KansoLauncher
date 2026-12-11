package com.algospider.kansolauncher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.data.AppEntry
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.glassPanel
import kotlinx.coroutines.launch

@Composable
fun GlassHairline(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 0.75.dp, color = GlassTokens.DividerHairline)
}

@Composable
fun GlassSectionBar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(GlassTokens.DividerHairline)
    )
}

@Composable
fun AlphabetScrubRail(
    letters: List<Char>,
    apps: List<AppEntry>,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var activeScrubChar by remember { mutableStateOf<Char?>(null) }
    var railHeightPx by remember { mutableIntStateOf(1) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.90f)
                .width(28.dp)
                .padding(end = 4.dp)
                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(letters, apps) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            val idx = ((offset.y / railHeightPx) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                            val ch = letters[idx]
                            if (activeScrubChar != ch) {
                                activeScrubChar = ch
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val targetIdx = apps.indexOfFirst { it.sectionChar == ch }
                                if (targetIdx >= 0) scope.launch { listState.scrollToItem(targetIdx) }
                            }
                        },
                        onVerticalDrag = { change, _ ->
                            val idx = ((change.position.y / railHeightPx) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                            val ch = letters[idx]
                            if (activeScrubChar != ch) {
                                activeScrubChar = ch
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val targetIdx = apps.indexOfFirst { it.sectionChar == ch }
                                if (targetIdx >= 0) scope.launch { listState.scrollToItem(targetIdx) }
                            }
                        },
                        onDragEnd = { activeScrubChar = null },
                        onDragCancel = { activeScrubChar = null }
                    )
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            letters.forEach { ch ->
                val active = activeScrubChar == ch
                Text(
                    text = ch.toString(),
                    style = TextStyle(
                        color = if (active) GlassTokens.Accent else GlassTokens.TextMuted,
                        fontSize = if (active) 12.sp else 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    ),
                    modifier = Modifier.clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val targetIdx = apps.indexOfFirst { it.sectionChar == ch }
                        if (targetIdx >= 0) scope.launch { listState.scrollToItem(targetIdx) }
                    }
                )
            }
        }

        activeScrubChar?.let { ch ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(70.dp)
                    .glassPanel(
                        shape = CircleShape,
                        fill = GlassTokens.Accent.copy(alpha = 0.24f),
                        highlightStrength = 1.4f,
                        topGlowRadiusDp = 35.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    color = GlassTokens.TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
