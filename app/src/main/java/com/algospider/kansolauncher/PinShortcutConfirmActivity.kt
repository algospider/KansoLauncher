package com.algospider.kansolauncher

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.KansoSquircleShape
import com.algospider.kansolauncher.ui.theme.KansoTheme
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlinx.coroutines.launch

/** Handles OS `CONFIRM_PIN_SHORTCUT` requests cleanly inside a translucent Liquid Glass dialog. */
class PinShortcutConfirmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val la = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val request = la?.let { runCatching { it.getPinItemRequest(intent) }.getOrNull() }
        val info: ShortcutInfo? = if (request?.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) {
            request.shortcutInfo
        } else {
            null
        }
        if (request == null || info == null) {
            finish()
            return
        }

        val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim().orEmpty().ifEmpty { info.id }
        val densityDpi = resources.displayMetrics.densityDpi
        val iconBitmap = runCatching {
            la.getShortcutIconDrawable(info, densityDpi)
                ?.toBitmap(128, 128, Bitmap.Config.ARGB_8888)
                ?.asImageBitmap()
        }.getOrNull()

        val kansoApp = application as KansoApp
        val profileId = kansoApp.catalogRepository.resolveProfileId(info.userHandle)

        setContent {
            val prefs by kansoApp.prefsRepository.prefs.collectAsStateWithLifecycle()
            val snapshot by kansoApp.systemBridge.snapshot.collectAsStateWithLifecycle()
            KansoTheme(prefs = prefs, snapshot = snapshot) {
                val palette = LocalAdaptiveGlassPalette.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.dialogBackdropScrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() }
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .fillMaxWidth()
                            .kansoGlass(
                                role = GlassSurfaceRole.Sheet,
                                cornerRadius = KansoRadii.Dialog
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(KansoSquircleShape(KansoRadii.Control))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pin Shortcut to Kanso",
                                    color = GlassTokens.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = label,
                                    color = GlassTokens.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .kansoGlass(role = GlassSurfaceRole.Control)
                                    .clickable(role = Role.Button) { finish() }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Cancel", color = GlassTokens.TextSecondary, fontWeight = FontWeight.Medium)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .kansoGlass(role = GlassSurfaceRole.Control, active = true)
                                    .clickable(role = Role.Button) {
                                        val accepted = runCatching { request.accept() }.getOrDefault(false)
                                        if (accepted) {
                                            val entry = PinnedShortcut(
                                                id = info.id,
                                                packageName = info.`package`,
                                                shortLabel = label,
                                                profileId = profileId
                                            )
                                            kansoApp.applicationContext.let { ctx ->
                                                lifecycleScope.launch {
                                                    kansoApp.prefsRepository.updatePrefs { currentPrefs ->
                                                        val next = (currentPrefs.pinnedShortcuts.filterNot { it.key == entry.key } + entry)
                                                            .takeLast(16)
                                                        currentPrefs.copy(pinnedShortcuts = next)
                                                    }
                                                    Toast.makeText(ctx, "Pinned $label", Toast.LENGTH_SHORT).show()
                                                    finish()
                                                }
                                            }
                                        } else {
                                            finish()
                                        }
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Pin", color = GlassTokens.Accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
