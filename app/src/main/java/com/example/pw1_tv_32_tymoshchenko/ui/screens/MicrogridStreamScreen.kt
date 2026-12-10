package com.example.pw1_tv_32_tymoshchenko.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun MicrogridStreamScreen(
    navController: NavHostController,
    repository: MicrogridRepository,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val sites by repository.allSites.collectAsState(initial = emptyList())
    var selectedSiteId by rememberSaveable { mutableStateOf<Int?>(null) }

    val activeSite = remember(sites, selectedSiteId) {
        sites.firstOrNull { it.id == selectedSiteId } ?: sites.firstOrNull()
    }

    var isSensorDisconnected by rememberSaveable { mutableStateOf(false) }
    var retryCount by rememberSaveable { mutableIntStateOf(0) }
    var tick by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(isSensorDisconnected) {
        while (true) {
            delay(2000L)
            if (!isSensorDisconnected) {
                tick += 1
            }
        }
    }

    val basePowerKw = activeSite?.forecastPowerKw ?: 1000.0
    val maintenanceFactor = if (activeSite?.status?.contains("обслуговуван", ignoreCase = true) == true) 0.55 else 0.86
    val waveFactor = 1.0 + 0.06 * sin(tick * 0.7)
    val calibratedGenerationKw = basePowerKw * maintenanceFactor * waveFactor
    val loadKw = basePowerKw * (0.74 + 0.04 * sin(tick * 0.45 + 1.1))
    val netBalanceKw = calibratedGenerationKw - loadKw
    val batteryForecastKw = netBalanceKw * 0.65

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MicrogridTopBar(
            title = "Потокова телеметрія ВДЕ",
            onBack = onBack
        )

        if (sites.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "Немає об'єктів мікрогріду для телеметрії. Додайте станцію у розділі «Об'єкти та карта».",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Оберіть об'єкт мікрогріду:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sites.forEach { site ->
                        val isSelected = activeSite?.id == site.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSiteId = site.id },
                            label = {
                                Text(
                                    text = "${site.name} (${site.forecastPowerKw.toInt()} кВт)",
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSensorDisconnected) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isSensorDisconnected) {
                            "Стан потоку: Втрачено зв'язок із датчиком телеметрії"
                        } else {
                            "Стан потоку: Активний потік (${activeSite?.name ?: ""})"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = if (isSensorDisconnected) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    Text(
                        text = "Номінал об'єкта: ${basePowerKw.toInt()} кВт | Статус: ${activeSite?.status ?: "—"} | Спроб відновлення: $retryCount",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (isSensorDisconnected) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryMetricRow(
                        label = "Генерація ВДЕ (адаптована)",
                        value = if (isSensorDisconnected) "Немає сигналу" else "%.1f кВт".format(calibratedGenerationKw),
                        isHighlightWarning = isSensorDisconnected
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    TelemetryMetricRow(
                        label = "Поточне навантаження",
                        value = if (isSensorDisconnected) "—" else "%.1f кВт".format(loadKw)
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    TelemetryMetricRow(
                        label = "Прогноз накопичувача (АКБ)",
                        value = if (isSensorDisconnected) "—" else "%+.1f кВт".format(batteryForecastKw)
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    val balanceMode = if (netBalanceKw >= 0.0) "Надлишок" else "Дефіцит"
                    TelemetryMetricRow(
                        label = "Сумарний баланс ($balanceMode)",
                        value = if (isSensorDisconnected) "—" else "%+.1f кВт".format(netBalanceKw),
                        isBoldValue = true
                    )
                }
            }

            if (isSensorDisconnected) {
                Button(
                    onClick = {
                        retryCount += 1
                        isSensorDisconnected = false
                        tick += 1
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Повторне підключення", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = { isSensorDisconnected = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text("Перевірити збій датчика телеметрії", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricRow(
    label: String,
    value: String,
    isBoldValue: Boolean = false,
    isHighlightWarning: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isBoldValue || isHighlightWarning) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isHighlightWarning) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}