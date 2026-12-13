package com.parentguard.saper.ui.screens

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.parentguard.shared.model.PermissionGuideItem
import com.parentguard.shared.theme.StatusAmber
import com.parentguard.shared.theme.StatusGreen
import com.parentguard.shared.theme.TextPrimary
import com.parentguard.shared.ui.GuardCard
import com.parentguard.shared.ui.GuardPrimaryButton
import com.parentguard.shared.ui.GuardSecondaryButton
import com.parentguard.shared.ui.StatusPill

@Composable
fun PermissionsWizardScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Автоматическая перепроверка статуса разрешений после возвращения из системных настроек
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTrigger++ }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTrigger++ }

    val notificationsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTrigger++ }

    val fineLocationGranted = remember(refreshTrigger) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val bgLocationGranted = remember(refreshTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val notificationsGranted = remember(refreshTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val usageAccessGranted = remember(refreshTrigger) { hasUsageStatsPermission(context) }
    val internetAvailable = remember(refreshTrigger) { isNetworkConnected(context) }

    val items = listOf(
        PermissionGuideItem(
            id = "location",
            title = "Геолокация",
            whyNeeded = "Определяет текущее местоположение устройства и точность GPS.",
            dependentFeatures = "Живая карта в PARENT, кнопка SOS с координатами.",
            dataSharedWithParent = "Широта, долгота, точность в метрах и время обновления.",
            howToDisable = "Настройки Android -> Приложения -> SAPER -> Разрешения -> Местоположение.",
            isGranted = fineLocationGranted,
            requiresSystemSettings = false
        ),
        PermissionGuideItem(
            id = "bg_location",
            title = "Геолокация в фоне",
            whyNeeded = "Позволяет определять вход и выход из безопасных зон (Дом, Школа), даже когда экран выключен.",
            dependentFeatures = "Автоматические уведомления о прибытии в школу и домой.",
            dataSharedWithParent = "Координаты и события входа/выхода из зон.",
            howToDisable = "В системных настройках выберите «Разрешать только во время использования» или «Запретить».",
            isGranted = bgLocationGranted,
            requiresSystemSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        ),
        PermissionGuideItem(
            id = "notifications",
            title = "Уведомления",
            whyNeeded = "Показывает статус работы фоновой службы и сообщения от родителя.",
            dependentFeatures = "Постоянное уведомление прозрачности и оповещения от PARENT.",
            dataSharedWithParent = "Не передаёт данные родителю; требуется самой системе Android для честной работы сервиса.",
            howToDisable = "Настройки Android -> Приложения -> SAPER -> Уведомления.",
            isGranted = notificationsGranted,
            requiresSystemSettings = false
        ),
        PermissionGuideItem(
            id = "usage",
            title = "Usage Access (Статистика приложений)",
            whyNeeded = "Официальный Android UsageStatsManager считывает только длительность запуска приложений.",
            dependentFeatures = "Дневная и недельная статистика экранного времени и графики.",
            dataSharedWithParent = "Название приложения и минуты использования. Переписки, пароли и браузер НЕ собираются.",
            howToDisable = "Настройки -> Специальный доступ -> Доступ к данным об использовании -> SAPER.",
            isGranted = usageAccessGranted,
            requiresSystemSettings = true
        ),
        PermissionGuideItem(
            id = "internet",
            title = "Интернет",
            whyNeeded = "Синхронизирует данные с сервером Render и Neon PostgreSQL по защищённому HTTPS.",
            dependentFeatures = "Передача координат, статистики, SOS и медиасообщений.",
            dataSharedWithParent = "Статус подключения (в сети / нет сети).",
            howToDisable = "Отключение Wi-Fi или мобильной передачи данных на устройстве.",
            isGranted = internetAvailable,
            requiresSystemSettings = false
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Настройка разрешений", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Каждое разрешение запрашивается открыто через официальные API Android.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        items(items) { perm ->
            GuardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(perm.title, style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        label = if (perm.isGranted) "Разрешено" else "Не выдано",
                        color = if (perm.isGranted) StatusGreen else StatusAmber
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                DetailBlock("Зачем нужно:", perm.whyNeeded)
                DetailBlock("Зависимые функции:", perm.dependentFeatures)
                DetailBlock("Что передаётся родителю:", perm.dataSharedWithParent)
                DetailBlock("Как отключить:", perm.howToDisable)

                if (!perm.isGranted && perm.id != "internet") {
                    Spacer(modifier = Modifier.height(12.dp))
                    if (perm.requiresSystemSettings) {
                        GuardSecondaryButton(
                            text = "Открыть системные настройки",
                            icon = Icons.Rounded.OpenInNew,
                            onClick = {
                                val intent = when (perm.id) {
                                    "usage" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                    else -> Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                }
                                context.startActivity(intent)
                            }
                        )
                    } else {
                        GuardPrimaryButton(
                            text = "Запросить разрешение",
                            icon = Icons.Rounded.VerifiedUser,
                            onClick = {
                                when (perm.id) {
                                    "location" -> locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                    "bg_location" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                                    }
                                    "notifications" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailBlock(label: String, text: String) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

private fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

private fun isNetworkConnected(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
