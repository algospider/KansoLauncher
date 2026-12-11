package com.algospider.kansolauncher.ui.search

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.data.AppEntry
import com.algospider.kansolauncher.data.AppSortMode
import com.algospider.kansolauncher.data.AppUsage
import com.algospider.kansolauncher.data.PackageCatalog
import com.algospider.kansolauncher.ui.components.AlphabetScrubRail
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.glassPanel
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    apps: List<AppEntry>,
    usage: Map<String, AppUsage>,
    sortMode: AppSortMode,
    query: String,
    autoLaunchSingleMatch: Boolean,
    autoOpenKeyboard: Boolean,
    onQueryChange: (String) -> Unit,
    onSortModeChange: (AppSortMode) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenKansoSettings: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val trimmed = query.trim()
    val isCommandMode = trimmed.startsWith(">")
    val filteredApps = remember(apps, trimmed, isCommandMode, sortMode, usage) {
        if (isCommandMode) emptyList() else PackageCatalog.searchApps(apps, trimmed, sortMode, usage)
    }
    val mathResult = remember(trimmed) { PackageCatalog.evaluateMath(trimmed) }
    val showKansoCmd = remember(trimmed) {
        val q = trimmed.removePrefix(">").trim().lowercase(Locale.US)
        isCommandMode && (q.isEmpty() || "kanso".contains(q) || "launcher".contains(q) || "settings".contains(q))
    }
    val matchedCommands = remember(trimmed) {
        if (trimmed.isEmpty()) emptyList()
        else {
            val q = trimmed.removePrefix(">").trim().lowercase(Locale.US)
            PackageCatalog.quickCommands.filter { cmd ->
                q.isEmpty() || cmd.title.lowercase(Locale.US).contains(q) || cmd.keywords.any { it.contains(q) }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoOpenKeyboard) {
            delay(40)
            try {
                focusRequester.requestFocus()
                keyboard?.show()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(trimmed, filteredApps, autoLaunchSingleMatch, mathResult) {
        if (autoLaunchSingleMatch && !isCommandMode && mathResult == null && trimmed.length >= 2 && filteredApps.size == 1) {
            delay(90)
            onLaunchApp(filteredApps.first())
        }
    }

    LaunchedEffect(sortMode) {
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }

    val showAlphaRail = sortMode == AppSortMode.ALPHA && trimmed.isEmpty()
    val letters = remember(filteredApps, showAlphaRail) {
        if (!showAlphaRail) emptyList()
        else {
            val present = filteredApps.map { it.sectionChar }.toSet()
            (listOf('#') + ('A'..'Z').toList()).filter { it in present }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Frosted Glass Search Input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .glassPanel(
                        shape = RoundedCornerShape(23.dp),
                        fill = GlassTokens.GlassFill,
                        highlightStrength = 1.1f,
                        topGlowRadiusDp = 23.dp
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = GlassTokens.Accent, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Search apps, 12*4, or >cmd", color = GlassTokens.TextMuted, fontSize = 14.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        cursorBrush = SolidColor(GlassTokens.Accent),
                        textStyle = TextStyle(color = GlassTokens.TextPrimary, fontSize = 15.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                when {
                                    filteredApps.isNotEmpty() -> onLaunchApp(filteredApps.first())
                                    showKansoCmd -> onOpenKansoSettings()
                                    matchedCommands.isNotEmpty() -> {
                                        matchedCommands.first().action(context)
                                        onClose()
                                    }
                                    trimmed.isNotEmpty() -> {
                                        PackageCatalog.openWebSearch(context, trimmed)
                                        onClose()
                                    }
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = GlassTokens.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(
                text = "Done",
                color = GlassTokens.Accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onClose() }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            )
        }

        // Minimal Sort Strip (Smart | A-Z | Recent)
        if (!isCommandMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppSortMode.entries.forEach { mode ->
                        val active = sortMode == mode
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSortModeChange(mode) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = mode.label,
                                color = if (active) GlassTokens.Accent else GlassTokens.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(1.5.dp)
                                    .background(if (active) GlassTokens.Accent else Color.Transparent)
                            )
                        }
                    }
                }
                Text(
                    text = "${filteredApps.size}",
                    color = GlassTokens.TextMuted,
                    fontSize = 11.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
        GlassHairline()

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = if (letters.isNotEmpty()) 30.dp else 0.dp),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 20.dp)
            ) {
                if (mathResult != null) {
                    item(key = "math_result") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .glassPanel(
                                    shape = RoundedCornerShape(14.dp),
                                    fill = GlassTokens.GlassFillElevated,
                                    topGlowRadiusDp = 14.dp
                                )
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Math", mathResult))
                                    Toast.makeText(context, "Copied $mathResult", Toast.LENGTH_SHORT).show()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = GlassTokens.Accent, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    "= $mathResult",
                                    color = GlassTokens.TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Text("Tap to copy", color = GlassTokens.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (showKansoCmd) {
                    item(key = "cmd_kanso") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenKansoSettings() }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = GlassTokens.Accent, modifier = Modifier.size(17.dp))
                            Column {
                                Text("> Kanso Settings", color = GlassTokens.Accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                Text("Wallpaper blur, AMOLED, pinned & hidden apps", color = GlassTokens.TextSecondary, fontSize = 12.sp)
                            }
                        }
                        GlassHairline()
                    }
                }

                if (matchedCommands.isNotEmpty() && (isCommandMode || filteredApps.size <= 3)) {
                    items(matchedCommands, key = { "cmd_${it.id}" }) { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    cmd.action(context)
                                    onClose()
                                }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = GlassTokens.Live, modifier = Modifier.size(17.dp))
                            Column {
                                Text(cmd.title, color = GlassTokens.Live, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                Text(cmd.subtitle, color = GlassTokens.TextSecondary, fontSize = 12.sp)
                            }
                        }
                        GlassHairline()
                    }
                }

                items(filteredApps, key = { it.key }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.label,
                            color = GlassTokens.TextPrimary,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GlassHairline()
                }

                if (trimmed.isNotEmpty() && !isCommandMode && mathResult == null) {
                    item(key = "web_fallback") {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(
                                    shape = RoundedCornerShape(14.dp),
                                    fill = GlassTokens.GlassFill,
                                    topGlowRadiusDp = 14.dp
                                )
                                .clickable {
                                    PackageCatalog.openWebSearch(context, trimmed)
                                    onClose()
                                }
                                .padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowOutward, contentDescription = null, tint = GlassTokens.Accent, modifier = Modifier.size(17.dp))
                            Text("Search web for \"$trimmed\"", color = GlassTokens.Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            if (letters.isNotEmpty()) {
                AlphabetScrubRail(
                    letters = letters,
                    apps = filteredApps,
                    listState = listState,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
