package com.algospider.kansolauncher

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.algospider.kansolauncher.system.SystemBridge
import com.algospider.kansolauncher.ui.components.LocalAppIconResolver
import com.algospider.kansolauncher.ui.state.LauncherViewModel
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.rememberKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.isReducedMotionEnabled
import com.algospider.kansolauncher.ui.theme.rememberAdaptiveGlassPalette

class MainActivity : ComponentActivity() {

    private val kansoApp: KansoApp
        get() = application as KansoApp

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.factory(kansoApp)
    }

    private val reducedMotionState = mutableStateOf(false)

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
    }

    private val localNetworkPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        if (granted) {
            kansoApp.systemBridge.startActiveSession(this)
        }
    }

    private val storageAccessLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        viewModel.refreshFinder()
    }

    private val readStoragePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        viewModel.refreshFinder()
    }

    private val usageAccessLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        viewModel.refreshSystemUsage()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        reducedMotionState.value = isReducedMotionEnabled(this)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val reducedMotion = reducedMotionState.value
            val palette = rememberAdaptiveGlassPalette(
                snapshot = uiState.systemSnapshot,
                amoledPureBlack = uiState.prefs.amoledPureBlack,
                glassBlurEnabled = uiState.prefs.glassBlurEnabled,
                scrimStrength = uiState.prefs.scrimStrength,
                glassTheme = uiState.prefs.glassTheme,
                glassTransparency = uiState.prefs.glassTransparency
            )

            val haptics = rememberKansoHaptics(enabled = uiState.prefs.hapticsEnabled)
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = GlassTokens.CanvasObsidian,
                    surface = GlassTokens.CanvasObsidian,
                    surfaceContainerHigh = GlassTokens.GlassFillElevated,
                    primary = GlassTokens.Accent,
                    onPrimary = GlassTokens.AccentOnFill,
                    onSurface = GlassTokens.TextPrimary,
                    onSurfaceVariant = GlassTokens.TextSecondary
                )
            ) {
                CompositionLocalProvider(
                    LocalReducedMotion provides reducedMotion,
                    LocalAnimationSpeed provides uiState.prefs.animationSpeed,
                    LocalAdaptiveGlassPalette provides palette,
                    LocalKansoHaptics provides haptics,
                    LocalAppIconResolver provides kansoApp.iconResolver
                ) {
                    KansoHost(
                        activity = this,
                        uiState = uiState,
                        iconCache = kansoApp.iconResolver,
                        viewModel = viewModel,
                        onLaunchHomeRole = ::launchDefaultHomePicker,
                        onRequestLocalNetworkPermission = ::requestLocalNetworkPermission,
                        onRequestAllFilesAccess = ::requestAllFilesAccess,
                        onRequestUsageAccess = ::requestUsageAccess
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        reducedMotionState.value = isReducedMotionEnabled(this)
        kansoApp.systemBridge.startActiveSession(this)
        viewModel.refreshSystemUsage()
        viewModel.refreshFinder()
        viewModel.onReturnToHome()
    }

    override fun onStop() {
        kansoApp.systemBridge.stopActiveSession(this)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeIntent()
        }
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
    }

    private fun launchDefaultHomePicker() {
        val intent = kansoApp.systemBridge.createDefaultHomeIntent()
        if (intent != null) {
            try {
                homeRoleLauncher.launch(intent)
                return
            } catch (_: Throwable) {
            }
        }
        Toast.makeText(this, "Open Android Default Apps to set Home", Toast.LENGTH_SHORT).show()
    }

    private fun requestLocalNetworkPermission() {
        if (Build.VERSION.SDK_INT >= 37) {
            localNetworkPermissionLauncher.launch(SystemBridge.PERMISSION_ACCESS_LOCAL_NETWORK)
        } else {
            kansoApp.systemBridge.refreshDynamicTelemetry(this)
        }
    }

    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                storageAccessLauncher.launch(kansoApp.systemBridge.createAllFilesAccessIntent())
                return
            } catch (_: Throwable) {
            }
            Toast.makeText(this, "Open Android Settings to allow file access", Toast.LENGTH_SHORT).show()
        } else {
            readStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun requestUsageAccess() {
        try {
            usageAccessLauncher.launch(kansoApp.systemBridge.createUsageAccessIntent())
            return
        } catch (_: Throwable) {
        }
        Toast.makeText(this, "Open Android Usage Access settings to grant Kanso access", Toast.LENGTH_SHORT).show()
    }
}
