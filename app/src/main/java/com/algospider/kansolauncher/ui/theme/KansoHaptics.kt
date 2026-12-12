package com.algospider.kansolauncher.ui.theme

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

@Immutable
class KansoHaptics(
    private val view: View?,
    val enabled: Boolean
) {
    private val appContext: Context? = view?.context?.applicationContext ?: view?.context

    private val vibrator: Vibrator? by lazy(LazyThreadSafetyMode.NONE) {
        val ctx = appContext ?: return@lazy null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }?.takeIf { it.hasVibrator() }
        } catch (_: Throwable) {
            null
        }
    }

    private val supportsTick: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        supportsPredefinedEffect(VibrationEffect.EFFECT_TICK)
    }

    private val supportsClick: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        supportsPredefinedEffect(VibrationEffect.EFFECT_CLICK)
    }

    private val supportsHeavyClick: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        supportsPredefinedEffect(VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    private val supportsDoubleClick: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        supportsPredefinedEffect(VibrationEffect.EFFECT_DOUBLE_CLICK)
    }

    private var lastTickAtMs: Long = 0L

    fun tap() {
        performEffect(
            predefinedId = if (supportsClick) VibrationEffect.EFFECT_CLICK else null,
            fallbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
            minIntervalMs = 0L
        )
    }

    fun wheelTick() {
        performEffect(
            predefinedId = if (supportsTick) VibrationEffect.EFFECT_TICK else null,
            fallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            minIntervalMs = 26L
        )
    }

    fun tick() {
        performEffect(
            predefinedId = if (supportsTick) VibrationEffect.EFFECT_TICK else null,
            fallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            minIntervalMs = 38L
        )
    }

    fun threshold() {
        performEffect(
            predefinedId = if (supportsClick) VibrationEffect.EFFECT_CLICK else null,
            fallbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
            minIntervalMs = 30L
        )
    }

    fun longPress() {
        performEffect(
            predefinedId = if (supportsHeavyClick) VibrationEffect.EFFECT_HEAVY_CLICK else null,
            fallbackConstant = HapticFeedbackConstants.LONG_PRESS,
            minIntervalMs = 0L
        )
    }

    fun confirm() {
        val effect = when {
            supportsDoubleClick -> VibrationEffect.EFFECT_DOUBLE_CLICK
            supportsClick -> VibrationEffect.EFFECT_CLICK
            else -> null
        }
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        performEffect(predefinedId = effect, fallbackConstant = constant, minIntervalMs = 0L)
    }

    fun reject() {
        val effect = when {
            supportsDoubleClick -> VibrationEffect.EFFECT_DOUBLE_CLICK
            supportsHeavyClick -> VibrationEffect.EFFECT_HEAVY_CLICK
            else -> null
        }
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        performEffect(predefinedId = effect, fallbackConstant = constant, minIntervalMs = 0L)
    }

    private fun supportsPredefinedEffect(effectId: Int): Boolean {
        val vib = vibrator ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                vib.areAllEffectsSupported(effectId) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES
            } else {
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun performEffect(
        predefinedId: Int?,
        fallbackConstant: Int,
        minIntervalMs: Long
    ) {
        if (!enabled || view == null) return

        if (minIntervalMs > 0L) {
            val now = SystemClock.uptimeMillis()
            if (now - lastTickAtMs < minIntervalMs) return
            lastTickAtMs = now
        }

        val vib = vibrator
        if (predefinedId != null && vib != null) {
            try {
                val effect = VibrationEffect.createPredefined(predefinedId)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    vib.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vib.vibrate(effect, attrs)
                }
                return
            } catch (_: Throwable) {
                // Fall back to view haptic constants cleanly if Vibrator fails
            }
        }

        view.performHapticFeedback(fallbackConstant)
    }
}

val LocalKansoHaptics = staticCompositionLocalOf {
    KansoHaptics(view = null, enabled = false)
}

@Composable
fun rememberKansoHaptics(enabled: Boolean): KansoHaptics {
    val view = LocalView.current
    return remember(view, enabled) {
        KansoHaptics(view = view, enabled = enabled)
    }
}
