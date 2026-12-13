package com.parentguard.saper.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.theme.BlueAccent
import com.parentguard.shared.theme.CyanAccent
import com.parentguard.shared.theme.NavyBackground
import com.parentguard.shared.theme.NavyBorder
import com.parentguard.shared.theme.NavyCard
import com.parentguard.shared.theme.StatusGreen
import com.parentguard.shared.theme.TextPrimary
import com.parentguard.shared.theme.TextSecondary
import com.parentguard.shared.ui.GuardCard
import com.parentguard.shared.ui.GuardPrimaryButton

@Composable
fun OnboardingPairingScreen(onPaired: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var acknowledged by remember { mutableStateOf(false) }

    val sharedItems = listOf(
        "Геолокация и точность GPS (только при вашем разрешении)",
        "События входа/выхода из безопасных зон (Дом, Школа)",
        "Суммарное время использования приложений (без переписок и паролей)",
        "Статус интернета, GPS и активных разрешений",
        "Добровольные SOS-сигналы, фото и голосовые сообщения"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = CyanAccent)
            Text("SAPER", style = MaterialTheme.typography.headlineMedium, color = CyanAccent)
        }

        Text(
            text = stringResource(SharedR.string.saper_welcome_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = stringResource(SharedR.string.saper_welcome_subtitle),
            style = MaterialTheme.typography.bodyMedium
        )

        GuardCard {
            Text(
                text = "Какие данные будут передаваться родителю:",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            sharedItems.forEach { item ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = StatusGreen
                    )
                    Text(item, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        GuardCard {
            Text(
                text = stringResource(SharedR.string.enter_family_code),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { input ->
                    if (input.length <= 6 && input.all { it.isDigit() }) code = input
                },
                placeholder = { Text("Например: 482915", color = TextSecondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanAccent,
                    unfocusedBorderColor = NavyBorder,
                    focusedContainerColor = NavyCard,
                    unfocusedContainerColor = NavyCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = acknowledged,
                onCheckedChange = { acknowledged = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = BlueAccent,
                    uncheckedColor = TextSecondary
                )
            )
            Text(
                text = "Я понимаю, какие данные будут передаваться, и подтверждаю подключение к семье.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }

        GuardPrimaryButton(
            text = stringResource(SharedR.string.confirm_pairing),
            icon = Icons.Rounded.Link,
            enabled = code.length == 6 && acknowledged,
            onClick = onPaired
        )
    }
}
