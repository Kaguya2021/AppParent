package com.parentguard.parent.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parentguard.shared.theme.CyanAccent
import com.parentguard.shared.theme.StatusGreen
import com.parentguard.shared.theme.StatusRed
import com.parentguard.shared.ui.GuardCard
import com.parentguard.shared.ui.GuardPrimaryButton
import com.parentguard.shared.ui.GuardSecondaryButton
import com.parentguard.shared.ui.StatusPill
import kotlin.random.Random

@Composable
fun FamilyPairingScreen() {
    var pairingCode by remember { mutableStateOf("482915") }
    var deviceConnected by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Семейная группа", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            GuardCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = CyanAccent)
                    Text("Одноразовый код подключения", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = pairingCode.chunked(3).joinToString(" "),
                    fontSize = 32.sp,
                    color = CyanAccent,
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Введите этот код в приложении SAPER на смартфоне ребёнка. Код действует 15 минут.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                GuardPrimaryButton(
                    text = "Сгенерировать новый код",
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        pairingCode = Random.nextInt(100000, 999999).toString()
                    }
                )
            }
        }

        item {
            GuardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Устройство ребёнка (SAPER)", style = MaterialTheme.typography.titleMedium)
                        Text("Синхронизация через Render API", style = MaterialTheme.typography.bodyMedium)
                    }
                    StatusPill(
                        label = if (deviceConnected) "Подключено" else "Отключено",
                        color = if (deviceConnected) StatusGreen else StatusRed
                    )
                }
                if (deviceConnected) {
                    Spacer(modifier = Modifier.height(14.dp))
                    GuardSecondaryButton(
                        text = "Отозвать доступ устройства",
                        icon = Icons.Rounded.LinkOff,
                        accentColor = StatusRed,
                        onClick = { deviceConnected = false }
                    )
                }
            }
        }
    }
}
