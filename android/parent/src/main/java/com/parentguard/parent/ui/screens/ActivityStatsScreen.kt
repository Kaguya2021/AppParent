package com.parentguard.parent.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.model.AppUsageEntry
import com.parentguard.shared.model.DailyScreenTime
import com.parentguard.shared.theme.BlueAccent
import com.parentguard.shared.theme.CyanAccent
import com.parentguard.shared.theme.NavyCard
import com.parentguard.shared.theme.StatusAmber
import com.parentguard.shared.theme.TextPrimary
import com.parentguard.shared.theme.TextSecondary
import com.parentguard.shared.ui.GuardCard

@Composable
fun ActivityStatsScreen() {
    var showWeekly by remember { mutableStateOf(false) }
    val usageAccessGranted by remember { mutableStateOf(true) }

    val dailySeries = remember {
        listOf(
            DailyScreenTime("Пн", 110),
            DailyScreenTime("Вт", 95),
            DailyScreenTime("Ср", 140),
            DailyScreenTime("Чт", 80),
            DailyScreenTime("Пт", 155),
            DailyScreenTime("Сб", 190),
            DailyScreenTime("Вс", 125)
        )
    }

    val apps = remember {
        listOf(
            AppUsageEntry("org.telegram.messenger", "Telegram", 42, 260),
            AppUsageEntry("com.google.android.youtube", "YouTube", 38, 310),
            AppUsageEntry("com.duolingo", "Duolingo", 25, 145),
            AppUsageEntry("com.android.chrome", "Chrome", 20, 95)
        )
    }

    val totalMinutes = if (showWeekly) apps.sumOf { it.minutesWeek } else apps.sumOf { it.minutesToday }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Экранное время", style = MaterialTheme.typography.headlineMedium)
        }

        if (!usageAccessGranted) {
            item {
                GuardCard(borderColor = StatusAmber.copy(alpha = 0.6f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber)
                        Text(
                            text = stringResource(SharedR.string.usage_access_missing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusAmber
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showWeekly,
                    onClick = { showWeekly = false },
                    label = { Text("Сегодня") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BlueAccent,
                        selectedLabelColor = TextPrimary,
                        containerColor = NavyCard,
                        labelColor = TextSecondary
                    )
                )
                FilterChip(
                    selected = showWeekly,
                    onClick = { showWeekly = true },
                    label = { Text("За неделю") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BlueAccent,
                        selectedLabelColor = TextPrimary,
                        containerColor = NavyCard,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        item {
            GuardCard {
                Text(
                    text = if (showWeekly) "Всего за 7 дней" else "Всего сегодня",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${totalMinutes / 60} ч ${totalMinutes % 60} мин",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CyanAccent
                )
                Spacer(modifier = Modifier.height(16.dp))

                val maxMinutes = (dailySeries.maxOfOrNull { it.totalMinutes } ?: 1).coerceAtLeast(1)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val barCount = dailySeries.size
                    val slotWidth = size.width / barCount
                    val barWidth = slotWidth * 0.48f
                    dailySeries.forEachIndexed { index, item ->
                        val ratio = item.totalMinutes.toFloat() / maxMinutes.toFloat()
                        val barHeight = size.height * ratio
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = if (index == barCount - 1) CyanAccent else BlueAccent,
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    dailySeries.forEach { day ->
                        Text(day.dayLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Text("Приложения", style = MaterialTheme.typography.titleLarge)
        }

        items(apps) { app ->
            val minutes = if (showWeekly) app.minutesWeek else app.minutesToday
            GuardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = BlueAccent)
                        Column {
                            Text(app.appName, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        text = "${minutes / 60} ч ${minutes % 60} м",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanAccent
                    )
                }
            }
        }
    }
}
