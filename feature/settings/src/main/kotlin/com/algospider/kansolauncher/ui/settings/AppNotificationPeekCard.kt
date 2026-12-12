package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.NotificationSummary
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.kansoGlass

/** Niagara/Kvaesitso-style inline unread notification preview shown inside long-press App Actions. */
@Composable
internal fun AppNotificationPeekCard(
    notification: NotificationSummary,
    onOpenApp: () -> Unit,
    onClearNotification: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kansoGlass(role = GlassSurfaceRole.Control, active = true)
            .clickable(role = Role.Button, onClick = onOpenApp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("sheet_notification_peek"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = GlassTokens.Accent,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notification.latestTitle.ifBlank { "${notification.count} unread" },
                color = GlassTokens.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (notification.latestText.isNotBlank()) {
                Text(
                    text = notification.latestText,
                    color = GlassTokens.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(KansoRadii.Pill))
                .background(GlassTokens.AccentSubtle)
                .clickable(role = Role.Button, onClick = onClearNotification)
                .padding(horizontal = 9.dp, vertical = 4.dp)
                .testTag("sheet_notification_clear")
        ) {
            Text(
                text = "Clear",
                color = GlassTokens.Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}
