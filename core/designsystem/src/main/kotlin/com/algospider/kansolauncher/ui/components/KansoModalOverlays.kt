package com.algospider.kansolauncher.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.KansoSquircleShape
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette

/**
 * Unified modal bottom sheet container ensuring consistent glass fill, scrim, drag handle,
 * rounded top corners, and light-on-dark system bar icon contrast across all overlays.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KansoModalSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = KansoRadii.Window, topEnd = KansoRadii.Window),
        containerColor = palette.sheetFill,
        contentColor = GlassTokens.TextPrimary,
        scrimColor = palette.modalScrim,
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        val view = LocalView.current
        val density = LocalDensity.current.density
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            val insets = WindowCompat.getInsetsController(dialogWindow, view)
            insets.isAppearanceLightStatusBars = false
            insets.isAppearanceLightNavigationBars = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (palette.blurActive) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radiusPx = (18f * density).roundToInt().coerceIn(8, 48)
                    val lp = dialogWindow.attributes
                    if (lp.blurBehindRadius != radiusPx) {
                        lp.blurBehindRadius = radiusPx
                        dialogWindow.attributes = lp
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
        content()
    }
}

/** Unified modal dialog styled from the active [LocalAdaptiveGlassPalette] sheet fill and squircle shape. */
@Composable
fun KansoAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null
) {
    val palette = LocalAdaptiveGlassPalette.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = KansoSquircleShape(KansoRadii.Dialog),
        containerColor = palette.sheetFill,
        titleContentColor = GlassTokens.TextPrimary,
        textContentColor = GlassTokens.TextSecondary,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}

@Composable
fun kansoOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GlassTokens.Accent,
    unfocusedBorderColor = GlassTokens.SpecularTopLeft,
    focusedLabelColor = GlassTokens.Accent,
    unfocusedLabelColor = GlassTokens.TextSecondary,
    focusedTextColor = GlassTokens.TextPrimary,
    unfocusedTextColor = GlassTokens.TextPrimary,
    cursorColor = GlassTokens.Accent
)
