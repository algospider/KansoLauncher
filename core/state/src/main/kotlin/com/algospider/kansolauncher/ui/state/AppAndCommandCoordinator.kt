package com.algospider.kansolauncher.ui.state

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.HapticType
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.UpdateGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Coordinates app launches, shortcuts, quick commands, app actions, and status bar actions. */
internal class AppAndCommandCoordinator(
    private val prefsGateway: PrefsGateway,
    private val catalogGateway: CatalogGateway,
    private val systemGateway: SystemGateway,
    private val updateGateway: UpdateGateway,
    private val internalState: MutableStateFlow<InternalUiState>,
    private val uiStateProvider: () -> LauncherUiState,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val emitEffect: (UiEffect) -> Unit,
    private val onOpenFinder: () -> Unit,
    private val onOpenSettings: (SettingsSection) -> Unit,
    private val onOpenDockManager: () -> Unit,
    private val onCloseSearch: () -> Unit,
    private val onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit
) {
    private var shortcutLoadJob: Job? = null

    fun cancelShortcutLoads() {
        shortcutLoadJob?.cancel()
    }

    fun launchApp(app: AppEntry, bounds: LaunchBounds?) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        when (val result = catalogGateway.launchApp(app, bounds)) {
            is LaunchResult.Launched -> {
                scope.launch { prefsGateway.recordLaunch(app.key) }
                shortcutLoadJob?.cancel()
                internalState.update {
                    it.copy(
                        query = "",
                        prevQueryLength = 0,
                        finderQuery = "",
                        overlay = LauncherOverlay.None,
                        activeDockFolderId = null,
                        selectedResultIndex = 0
                    )
                }
            }
            is LaunchResult.Failed -> {
                emitEffect(UiEffect.LaunchFailed(app.label))
                emitEffect(UiEffect.Toast(result.reason))
            }
        }
    }

    fun openAppActions(app: AppEntry) {
        emitEffect(UiEffect.Haptic(HapticType.LONG_PRESS))
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            val fromSearch = prev.overlay == LauncherOverlay.Search ||
                (prev.overlay as? LauncherOverlay.AppActions)?.fromSearch == true
            prev.copy(
                overlay = LauncherOverlay.AppActions(
                    app = app,
                    shortcuts = emptyList(),
                    isLoadingShortcuts = true,
                    fromSearch = fromSearch
                )
            )
        }
        shortcutLoadJob = scope.launch {
            val loaded = withContext(ioDispatcher) { catalogGateway.loadShortcutsForApp(app) }
            internalState.update { current ->
                val active = current.overlay
                if (active is LauncherOverlay.AppActions && active.app.key == app.key) {
                    current.copy(overlay = active.copy(shortcuts = loaded, isLoadingShortcuts = false))
                } else {
                    current
                }
            }
        }
    }

    fun hideApp(app: AppEntry) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.AppActions) prev.copy(overlay = LauncherOverlay.None) else prev
        }
        onUpdatePrefs { prefs -> prefs.copy(pinnedKeys = prefs.pinnedKeys - app.key, hiddenKeys = prefs.hiddenKeys + app.key) }
    }

    fun restoreHiddenApp(key: String) {
        emitEffect(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { prefs -> prefs.copy(hiddenKeys = prefs.hiddenKeys - key) }
    }

    fun openAppInfo(app: AppEntry) {
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.AppActions) prev.copy(overlay = LauncherOverlay.None) else prev
        }
        if (!catalogGateway.openAppInfo(app.packageName, app.profileId)) {
            emitEffect(UiEffect.Toast("Unable to open App Info for ${app.label}"))
        }
    }

    fun uninstallApp(app: AppEntry) {
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.AppActions) prev.copy(overlay = LauncherOverlay.None) else prev
        }
        if (!catalogGateway.requestUninstall(app.packageName, app.profileId)) {
            emitEffect(UiEffect.Toast("Unable to uninstall ${app.label}"))
        }
    }

    fun executeCommand(id: QuickCommandId) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        when (val result = systemGateway.executeCommand(id)) {
            is CommandExecResult.OpenKansoSettings -> onOpenSettings(SettingsSection.HUB)
            is CommandExecResult.OpenKansoGuide -> onOpenSettings(SettingsSection.GUIDE)
            is CommandExecResult.OpenDockManager -> onOpenDockManager()
            is CommandExecResult.CheckForUpdates -> {
                onOpenSettings(SettingsSection.UPDATES)
                updateGateway.checkForUpdates()
            }
            is CommandExecResult.OpenFinder -> onOpenFinder()
            is CommandExecResult.RequestDefaultHomeRole -> {
                onCloseSearch()
                emitEffect(UiEffect.RequestDefaultHomeRole)
            }
            is CommandExecResult.OpenedNotificationAccess -> onCloseSearch()
            is CommandExecResult.ToggledTorch -> {
                onCloseSearch()
                emitEffect(UiEffect.Toast(if (result.isOn) "Flashlight on" else "Flashlight off"))
            }
            is CommandExecResult.ToggledPrivateSpace -> {
                onCloseSearch()
                scope.launch { catalogGateway.refreshCatalog() }
                emitEffect(UiEffect.Toast(if (result.isLocked) "Private Space locked" else "Unlock Private Space"))
            }
            is CommandExecResult.Executed -> onCloseSearch()
            is CommandExecResult.Failed -> emitEffect(UiEffect.Toast(result.message))
        }
    }

    fun launchShortcut(shortcut: AppShortcutSummary, bounds: LaunchBounds?) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        when (val result = catalogGateway.launchShortcut(shortcut, bounds)) {
            is LaunchResult.Launched -> {
                shortcutLoadJob?.cancel()
                internalState.update {
                    it.copy(
                        query = "",
                        prevQueryLength = 0,
                        finderQuery = "",
                        overlay = LauncherOverlay.None,
                        activeDockFolderId = null,
                        selectedResultIndex = 0
                    )
                }
            }
            is LaunchResult.Failed -> emitEffect(UiEffect.Toast(result.reason))
        }
    }

    fun submitSearch() {
        val state = uiStateProvider()
        val eval = state.evalResult
        val commands = state.matchedCommands
        val apps = state.filteredApps
        val trimmed = state.query.trim()
        val hasWebFallback = trimmed.isNotEmpty() && !state.isCommandMode && eval == null

        var cursor = state.selectedResultIndex
        if (eval != null) {
            if (cursor == 0) {
                copyEvalResult()
                return
            }
            cursor -= 1
        }
        if (cursor < commands.size) {
            executeCommand(commands[cursor].id)
            return
        }
        cursor -= commands.size
        if (cursor < apps.size) {
            launchApp(apps[cursor], null)
            return
        }
        if (hasWebFallback) openWebSearch()
    }

    fun openWebSearch() {
        val trimmed = uiStateProvider().query.trim()
        if (trimmed.isEmpty()) return
        if (systemGateway.openWebSearch(trimmed)) {
            onCloseSearch()
        } else {
            emitEffect(UiEffect.Toast("No browser available"))
        }
    }

    fun copyEvalResult() {
        val eval = uiStateProvider().evalResult ?: return
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        emitEffect(UiEffect.CopyToClipboard("Spotlight", eval.copyValue))
        emitEffect(UiEffect.Toast("Copied ${eval.copyValue}"))
    }

    fun clickAirBridge() {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        val status = systemGateway.snapshot.value.airBridgeStatus
        if (status == AirBridgeStatus.PERMISSION_REQUIRED) {
            emitEffect(UiEffect.RequestLocalNetworkPermission)
        } else if (!systemGateway.openAirBridgeApp()) {
            emitEffect(UiEffect.Toast("Unable to open AirBridge"))
        }
    }

    fun clickClock() {
        if (!systemGateway.openClockAlarms()) emitEffect(UiEffect.Toast("No clock app available"))
    }

    fun clickDate() {
        if (!systemGateway.openCalendar()) emitEffect(UiEffect.Toast("No calendar app available"))
    }

    fun toggleTorchPill() {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        if (!systemGateway.toggleTorch()) emitEffect(UiEffect.Toast("Flashlight is in use or unavailable"))
    }

    fun requestDefaultHome() {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        emitEffect(UiEffect.RequestDefaultHomeRole)
    }

    fun requestNotificationAccess() {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        if (!systemGateway.requestNotificationAccess()) {
            emitEffect(UiEffect.Toast("Unable to open Notification Access"))
        }
    }

    fun clearAppNotifications(packageName: String, profileId: Int = 0) {
        emitEffect(UiEffect.Haptic(HapticType.TICK))
        systemGateway.clearPackageNotifications(packageName, profileId)
    }

    fun toggleMediaPlayPause() {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        if (!systemGateway.toggleMediaPlayPause()) {
            emitEffect(UiEffect.Toast("No active media player"))
        }
    }

    fun skipMediaNext() {
        emitEffect(UiEffect.Haptic(HapticType.TICK))
        if (!systemGateway.skipMediaNext()) {
            emitEffect(UiEffect.Toast("Unable to skip track"))
        }
    }

    fun openActiveMediaApp() {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        if (!systemGateway.openActiveMediaApp()) {
            emitEffect(UiEffect.Toast("Unable to open media player"))
        }
    }
}
