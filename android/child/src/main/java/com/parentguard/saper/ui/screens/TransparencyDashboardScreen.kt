package com.parentguard.saper.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.theme.CyanAccent
import com.parentguard.shared.theme.StatusGreen
import com.parentguard.shared.theme.StatusRed
import com.parentguard.shared.ui.GuardCard
import com.parentguard.shared.ui.GuardPrimaryButton
import com.parentguard.shared.ui.GuardSecondaryButton
import com.parentguard.shared.ui.MetricRow
import com.parentguard.shared.ui.StatusPill

@Composable
fun TransparencyDashboardScreen(
    onOpenPermissions: () -> Unit,
    onDisconnect: () -> Unit
) {
    val context = LocalContext.current
    var sosSent by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Кабинет SAPER", style = MaterialTheme.typography.headlineMedium)
                StatusPill(label = "Подключено", color = StatusGreen, pulse = true)
            }
        }

        item {
            GuardCard {
                Text("Что сейчас передаётся родителю", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow("Геолокация", "Только при разрешении", StatusGreen)
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow("Статистика приложений", "Суммарные минуты", CyanAccent)
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow("Камера и микрофон", "Всегда выключены", StatusGreen)
                Spacer(modifier = Modifier.height(12.dp))
                GuardSecondaryButton(
                    text = "Управление разрешениями",
                    icon = Icons.Rounded.Settings,
                    onClick = onOpenPermissions
                )
            }
        }

        item {
            GuardCard(borderColor = StatusRed.copy(alpha = 0.55f)) {
                Text("Экстренная и добровольная связь", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                GuardPrimaryButton(
                    text = if (sosSent) "SOS отправлен родителю" else stringResource(SharedR.string.sos_button),
                    icon = Icons.Rounded.Sos,
                    containerColor = StatusRed,
                    onClick = { sosSent = true }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuardSecondaryButton(
                        text = stringResource(SharedR.string.send_voice),
                        icon = Icons.Rounded.Mic,
                        modifier = Modifier.weight(1f),
                        onClick = { /* Явная запись и отправка голосового сообщения */ }
                    )
                    GuardSecondaryButton(
                        text = stringResource(SharedR.string.send_photo),
                        icon = Icons.Rounded.PhotoCamera,
                        modifier = Modifier.weight(1f),
                        onClick = { /* Явный выбор/снимок фото пользователем */ }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GuardPrimaryButton(
                    text = stringResource(SharedR.string.call_parent),
                    icon = Icons.Rounded.Call,
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
                    }
                )
            }
        }

        item {
            GuardSecondaryButton(
                text = stringResource(SharedR.string.disconnect_device),
                icon = Icons.Rounded.LinkOff,
                accentColor = StatusRed,
                onClick = onDisconnect
            )
        }
    }
}
