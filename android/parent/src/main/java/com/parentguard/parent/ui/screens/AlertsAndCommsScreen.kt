package com.parentguard.parent.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.model.AlertType
import com.parentguard.shared.model.SafetyAlert
import com.parentguard.shared.theme.CyanAccent
import com.parentguard.shared.theme.StatusAmber
import com.parentguard.shared.theme.StatusRed
import com.parentguard.shared.theme.TextSecondary
import com.parentguard.shared.ui.GuardCard
import com.parentguard.shared.ui.GuardPrimaryButton

@Composable
fun AlertsAndCommsScreen() {
    val context = LocalContext.current

    val alerts = remember {
        listOf(
            SafetyAlert(
                id = "1",
                type = AlertType.ARRIVED_SCHOOL,
                title = "Прибытие в школу",
                description = "SAPER зафиксировал вход в безопасную зону «Школа №61».",
                timestampLabel = "08:14"
            ),
            SafetyAlert(
                id = "2",
                type = AlertType.NEW_STATS,
                title = "Обновлена статистика экранного времени",
                description = "Синхронизирован дневной отчёт за сегодня.",
                timestampLabel = "13:00"
            ),
            SafetyAlert(
                id = "3",
                type = AlertType.PERMISSION_REVOKED,
                title = "Изменение разрешений",
                description = "Уведомления отображают честный статус при отзыве доступа ребёнком.",
                timestampLabel = "Вчера"
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("События и связь", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            GuardPrimaryButton(
                text = stringResource(SharedR.string.call_child),
                icon = Icons.Rounded.Call,
                onClick = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:"))
                    context.startActivity(dialIntent)
                }
            )
        }

        items(alerts) { alert ->
            val accent = when {
                alert.type == AlertType.SOS -> StatusRed
                alert.type == AlertType.CONNECTION_LOST || alert.type == AlertType.PERMISSION_REVOKED -> StatusAmber
                else -> CyanAccent
            }

            GuardCard(borderColor = if (alert.isUrgent) StatusRed else accent.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (alert.type == AlertType.SOS) Icons.Rounded.Sos else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = accent
                        )
                        Text(alert.title, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(alert.timestampLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(alert.description, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
