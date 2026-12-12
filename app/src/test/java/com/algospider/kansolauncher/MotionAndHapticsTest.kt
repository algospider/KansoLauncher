package com.algospider.kansolauncher

import androidx.compose.ui.graphics.TransformOrigin
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.ui.theme.KansoHaptics
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.ScrollFormationTransform
import com.algospider.kansolauncher.ui.theme.computeScrollEdgeFormation
import com.algospider.kansolauncher.ui.theme.formationDirectionalMorph
import com.algospider.kansolauncher.ui.theme.formationDockFolderTransform
import com.algospider.kansolauncher.ui.theme.formationModeSwap
import com.algospider.kansolauncher.ui.theme.formationOverlayEnter
import com.algospider.kansolauncher.ui.theme.formationOverlayExit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionAndHapticsTest {

    @Test
    fun scroll_edge_formation_keeps_center_sharp_and_folds_edges_cleanly() {
        val center = computeScrollEdgeFormation(
            itemStartPx = 420f,
            itemSizePx = 120f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        assertEquals(ScrollFormationTransform.Identity, center)

        val topEdge = computeScrollEdgeFormation(
            itemStartPx = -20f,
            itemSizePx = 100f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        assertTrue(topEdge.scale in 0.90f..0.99f)
        assertTrue(topEdge.alpha in 0.60f..0.99f)
        assertTrue(topEdge.tiltXDeg > 0f)
        assertTrue(topEdge.pivotY > 0.5f)

        val bottomEdge = computeScrollEdgeFormation(
            itemStartPx = 940f,
            itemSizePx = 100f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        assertTrue(bottomEdge.scale in 0.90f..0.99f)
        assertTrue(bottomEdge.alpha in 0.60f..0.99f)
        assertTrue(bottomEdge.tiltXDeg < 0f)
        assertTrue(bottomEdge.pivotY < 0.5f)

        val degenerate = computeScrollEdgeFormation(
            itemStartPx = 0f,
            itemSizePx = 0f,
            viewportStartPx = 0f,
            viewportEndPx = 0f
        )
        assertEquals(ScrollFormationTransform.Identity, degenerate)
    }

    @Test
    fun formation_motion_specs_and_disabled_haptics_are_safe() {
        assertNotNull(MotionTokens.morphExpandSpring())
        assertNotNull(MotionTokens.morphIntOffsetSpring())
        assertNotNull(MotionTokens.dockFolderMorphSpring())
        assertTrue(MotionTokens.MORPH_ENTER_MS > MotionTokens.MORPH_EXIT_MS)

        for (reduced in listOf(false, true)) {
            for (spd in listOf(0.35f, 0.65f, 1.25f)) {
                assertNotNull(formationOverlayEnter(TransformOrigin.Center, reduced, spd))
                assertNotNull(formationOverlayExit(TransformOrigin.Center, reduced, spd))
                assertNotNull(formationDirectionalMorph(forward = true, reducedMotion = reduced, speed = spd))
                assertNotNull(formationDirectionalMorph(forward = false, reducedMotion = reduced, speed = spd))
                assertNotNull(formationDockFolderTransform(opening = true, reducedMotion = reduced, speed = spd))
                assertNotNull(formationDockFolderTransform(opening = false, reducedMotion = reduced, speed = spd))
                assertNotNull(formationModeSwap(reducedMotion = reduced, speed = spd))
            }
        }

        // Animation speed scales duration inversely and stiffness quadratically
        assertEquals(0.65f, LauncherPrefs().animationSpeed, 1e-4f)
        assertTrue(MotionTokens.scaledMs(200, 0.40f) > MotionTokens.scaledMs(200, 1.0f))
        assertTrue(MotionTokens.scaledStiffness(360f, 0.40f) < MotionTokens.scaledStiffness(360f, 1.0f))
        assertEquals(0.35f, MotionTokens.normalizeSpeed(0.01f), 1e-4f)
        assertEquals(1.50f, MotionTokens.normalizeSpeed(9.9f), 1e-4f)
        assertEquals(MotionTokens.DEFAULT_ANIMATION_SPEED, MotionTokens.normalizeSpeed(Float.NaN), 1e-4f)

        val haptics = KansoHaptics(view = null, enabled = false)
        haptics.tap()
        haptics.wheelTick()
        haptics.scrollDetent(strong = false)
        haptics.scrollDetent(strong = true)
        haptics.boundaryThud()
        haptics.morphExpand()
        haptics.morphCollapse()
        haptics.mechanicalDetent()
        haptics.confirm()
        haptics.reject()
    }
}
