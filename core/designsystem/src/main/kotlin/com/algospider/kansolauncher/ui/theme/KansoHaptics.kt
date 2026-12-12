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

    private val supportsScrollPrimitives: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> checkPrimitivesSupported {
                it.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> checkPrimitivesSupported {
                it.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
            }
            else -> false
        }
    }

    private val supportsStrongWheelCog: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            checkPrimitivesSupported {
                it.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
            }
        } else {
            false
        }
    }

    private val supportsDetentPrimitives: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            checkPrimitivesSupported {
                it.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
            }
        } else {
            false
        }
    }

    private val supportsBoundaryStopPrimitives: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> checkPrimitivesSupported {
                it.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> checkPrimitivesSupported {
                it.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
            }
            else -> false
        }
    }

    private val supportsMorphLatchPrimitives: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        supportsDetentPrimitives && supportsBoundaryStopPrimitives
    }

    private var lastTickAtMs: Long = 0L
    private var lastScrollDetentAtMs: Long = 0L
    private var lastBoundaryAtMs: Long = 0L
    private var lastMorphAtMs: Long = 0L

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

    fun scrollDetent(strong: Boolean = false) {
        if (!enabled || view == null) return
        val now = SystemClock.uptimeMillis()
        // Calibrated 56ms gate keeps each ~38ms single-primitive LRA pulse atomic without HAL overlap
        if (now - lastScrollDetentAtMs < 56L) return
        if (now - lastBoundaryAtMs < 64L || now - lastMorphAtMs < 64L) return
        lastScrollDetentAtMs = now
        val vib = vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vib != null) {
            if (strong && supportsStrongWheelCog) {
                try {
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.54f)
                        .compose()
                    vibrateWithTouchAttributes(vib, comp)
                    return
                } catch (_: Throwable) {
                }
            } else if (supportsScrollPrimitives) {
                try {
                    val primitiveId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                    } else {
                        VibrationEffect.Composition.PRIMITIVE_TICK
                    }
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(primitiveId, if (strong) 0.56f else 0.36f)
                        .compose()
                    vibrateWithTouchAttributes(vib, comp)
                    return
                } catch (_: Throwable) {
                }
            }
        }
        wheelTick()
    }

    fun boundaryThud() {
        if (!enabled || view == null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastBoundaryAtMs < 260L) return
        lastBoundaryAtMs = now
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsBoundaryStopPrimitives) {
            val vib = vibrator
            if (vib != null) {
                try {
                    // Tight ~56ms machined stop calibrated for LRA without 300ms thud overlap
                    val leadId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                    } else {
                        VibrationEffect.Composition.PRIMITIVE_TICK
                    }
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(leadId, 0.76f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.50f, 16)
                        .compose()
                    vibrateWithTouchAttributes(vib, comp)
                    return
                } catch (_: Throwable) {
                }
            }
        }
        threshold()
    }

    fun morphExpand() {
        if (!enabled || view == null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastMorphAtMs < 85L) return
        lastMorphAtMs = now
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsMorphLatchPrimitives) {
            val vib = vibrator
            if (vib != null) {
                try {
                    // Two-stage ~58ms mechanical shutter unlatch (sharp metallic click lock)
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.68f, 18)
                        .compose()
                    vibrateWithTouchAttributes(vib, comp)
                    return
                } catch (_: Throwable) {
                }
            }
        }
        threshold()
    }

    fun morphCollapse() {
        if (!enabled || view == null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastMorphAtMs < 85L) return
        lastMorphAtMs = now
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsMorphLatchPrimitives) {
            val vib = vibrator
            if (vib != null) {
                try {
                    val settleId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                    } else {
                        VibrationEffect.Composition.PRIMITIVE_TICK
                    }
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.48f)
                        .addPrimitive(settleId, 0.44f, 16)
                        .compose()
                    vibrateWithTouchAttributes(vib, comp)
                    return
                } catch (_: Throwable) {
                }
            }
        }
        tick()
    }

    fun mechanicalDetent() {
        if (!enabled || view == null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastTickAtMs < 36L) return
        lastTickAtMs = now
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsDetentPrimitives) {
            val vib = vibrator
            if (vib != null) {
                try {
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.30f, 10)
                        .compose()
                    vibrateWithTouchAttributes(vib, comp)
                    return
                } catch (_: Throwable) {
                }
            }
        }
        threshold()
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

    private inline fun checkPrimitivesSupported(crossinline predicate: (Vibrator) -> Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val vib = vibrator ?: return false
        return try {
            predicate(vib)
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
                vibrateWithTouchAttributes(vib, effect)
                return
            } catch (_: Throwable) {
                // Fall back to view haptic constants cleanly if Vibrator fails
            }
        }

        view.performHapticFeedback(fallbackConstant)
    }

    private fun vibrateWithTouchAttributes(vib: Vibrator, effect: VibrationEffect) {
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
