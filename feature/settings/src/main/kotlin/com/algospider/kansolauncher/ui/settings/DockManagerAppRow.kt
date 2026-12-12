package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.ProfileTag
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
internal fun DockManagerAppRow(
    app: AppEntry,
    rankBadge: String?,
    usageSubtitle: String,
    actionLabel: String,
    isEmphasized: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    showReorder: Boolean,
    iconCache: AppIconResolver,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(
                cornerRadius = 14.dp,
                fill = palette.subtlePillFill,
                rimGlow = if (isEmphasized) GlassTokens.Accent.copy(alpha = 0.55f) else palette.rimGlow.copy(alpha = 0.45f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.7f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.65f
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (rankBadge != null) {
            Text(
                text = rankBadge,
                color = if (isEmphasized) GlassTokens.Accent else GlassTokens.TextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.widthIn(min = 24.dp)
            )
        }
        AppIconBadge(
            app = app,
            iconCache = iconCache,
            size = 34.dp,
            cornerRadius = 9.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = app.label,
                    color = GlassTokens.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.profileType != ProfileType.PERSONAL) {
                    ProfileTag(app.profileType)
                }
            }
            Text(
                text = usageSubtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        if (showReorder) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (canMoveUp) palette.panelFill else Color.Transparent)
                    .clickable(enabled = canMoveUp, role = Role.Button, onClick = onMoveUp)
                    .semantics { contentDescription = "Move ${app.label} earlier" }
                    .testTag("dock_move_up_${app.packageName}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = if (canMoveUp) GlassTokens.TextPrimary else GlassTokens.TextMuted.copy(alpha = 0.3f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (canMoveDown) palette.panelFill else Color.Transparent)
                    .clickable(enabled = canMoveDown, role = Role.Button, onClick = onMoveDown)
                    .semantics { contentDescription = "Move ${app.label} later" }
                    .testTag("dock_move_down_${app.packageName}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (canMoveDown) GlassTokens.TextPrimary else GlassTokens.TextMuted.copy(alpha = 0.3f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(if (isEmphasized) GlassTokens.AccentSubtle else palette.panelFill)
                .clickable(role = Role.Button, onClick = onActionClick)
                .testTag("dock_pin_toggle_${app.packageName}")
                .padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Text(
                text = actionLabel,
                color = if (isEmphasized) GlassTokens.Accent else GlassTokens.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

