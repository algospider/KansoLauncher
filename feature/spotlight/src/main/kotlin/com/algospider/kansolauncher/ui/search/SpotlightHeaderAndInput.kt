package com.algospider.kansolauncher.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.ui.components.WindowCloseButton
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.formationModeSwap
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
internal fun SpotlightWindowHeader(
    isCommandMode: Boolean,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    var hasInitializedMode by remember { mutableStateOf(false) }

    LaunchedEffect(isCommandMode) {
        if (!hasInitializedMode) {
            hasInitializedMode = true
        } else if (isCommandMode) {
            haptics.morphExpand()
        } else {
            haptics.morphCollapse()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = GlassTokens.Accent,
                modifier = Modifier
                    .padding(start = 2.dp, end = 6.dp)
                    .size(17.dp)
            )

            AnimatedContent(
                targetState = isCommandMode,
                transitionSpec = { formationModeSwap(reducedMotion, animSpeed) },
                label = "spotlightHeaderMode"
            ) { cmdMode ->
                Text(
                    text = if (cmdMode) "Commands" else "Spotlight",
                    color = if (cmdMode) GlassTokens.Accent else GlassTokens.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val settingsInteraction = remember { MutableInteractionSource() }
            val settingsScale = rememberPressScale(settingsInteraction)
            Box(
                modifier = Modifier
                    .testTag("spotlight_settings_btn")
                    .size(32.dp)
                    .graphicsLayer {
                        scaleX = settingsScale
                        scaleY = settingsScale
                    }
                    .liquidGlass(
                        cornerRadius = 10.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.8f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                    )
                    .clickable(
                        interactionSource = settingsInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenSettings
                    )
                    .semantics { contentDescription = "Kanso Settings" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = GlassTokens.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            WindowCloseButton(
                closeTestTag = "spotlight_close_btn",
                closeDescription = "Close Spotlight",
                onClose = onClose
            )
        }
    }
}

@Composable
internal fun SpotlightInputBar(
    query: String,
    focusRequester: FocusRequester,
    onPositioned: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onEnterCommands: () -> Unit,
    onFocusInput: () -> Unit,
    onSubmit: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
    }
    if (fieldValue.text != query) {
        fieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 10.dp)
            .height(44.dp)
            .liquidGlass(
                cornerRadius = 14.dp,
                fill = palette.subtlePillFill,
                rimGlow = palette.rimGlow.copy(alpha = 0.5f),
                borderWidth = 0.85.dp,
                highlightStrength = palette.borderHighlightStrength * 0.85f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.65f
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFocusInput
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = GlassTokens.Accent,
            modifier = Modifier.size(18.dp)
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Search apps, math, units, or >cmd",
                    color = GlassTokens.TextMuted,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = fieldValue,
                onValueChange = { next ->
                    fieldValue = next
                    if (next.text != query) {
                        onQueryChange(next.text)
                    }
                },
                singleLine = true,
                cursorBrush = SolidColor(GlassTokens.Accent),
                textStyle = TextStyle(
                    color = GlassTokens.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Normal
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { onSubmit() }
                ),
                modifier = Modifier
                    .testTag("spotlight_input")
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onGloballyPositioned { onPositioned() }
            )
        }

        if (query.isNotEmpty()) {
            IconButton(
                onClick = {
                    haptics.tap()
                    onClear()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = GlassTokens.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .testTag("spotlight_cmd_chip")
                    .liquidGlass(
                        cornerRadius = 8.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.7f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
                    )
                    .clickable(role = Role.Button) {
                        haptics.tap()
                        onEnterCommands()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = ">cmd",
                    color = GlassTokens.Accent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
