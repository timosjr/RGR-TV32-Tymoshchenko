package com.example.pw1_tv_32_tymoshchenko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SurplusGreenText = Color(0xFF2E7D32)
private val SurplusLightBg = Color(0xFFE8F5E9)
private val DeficitLightBg = Color(0xFFFFEBEE)

@Composable
fun MicrogridHistoryScreen(
    navController: NavHostController,
    repository: MicrogridRepository,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val historyList by repository.allRecords.collectAsState(initial = emptyList())
    var filterMode by remember { mutableStateOf("ALL") }

    val filteredList = when (filterMode) {
        "SURPLUS" -> historyList.filter { it.energyBalance >= 0 }
        "DEFICIT" -> historyList.filter { it.energyBalance < 0 }
        else -> historyList
    }

    val dateFormat = remember { SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MicrogridTopBar(
            title = "Історія розрахунків",
            onBack = onBack
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { filterMode = "ALL" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (filterMode == "ALL") {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (filterMode == "ALL") {
                        MaterialTheme.colorScheme.onTertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            ) {
                Text("Усі", fontSize = 12.sp)
            }
            Button(
                onClick = { filterMode = "SURPLUS" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (filterMode == "SURPLUS") {
                        SurplusGreenText
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (filterMode == "SURPLUS") {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            ) {
                Text("Надлишок", fontSize = 12.sp)
            }
            Button(
                onClick = { filterMode = "DEFICIT" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (filterMode == "DEFICIT") {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (filterMode == "DEFICIT") {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            ) {
                Text("Дефіцит", fontSize = 12.sp)
            }
        }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Записів за цим фільтром немає", color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredList, key = { it.id }) { record ->
                    val isSurplus = record.energyBalance >= 0.0
                    val cardColor = if (isSurplus) SurplusLightBg else DeficitLightBg

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Об'єкт: ${record.stationName}",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = dateFormat.format(Date(record.timestamp)),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Потужність: ${record.nominalPower} | ККД: ${record.efficiency}%")
                            Text(
                                text = "Генерація: %.1f | Навантаження: %.1f".format(
                                    record.effectivePower,
                                    record.load
                                )
                            )
                            val balanceStr = if (isSurplus) {
                                "+%.1f (надлишок)".format(record.energyBalance)
                            } else {
                                "%.1f (дефіцит)".format(record.energyBalance)
                            }
                            Text(
                                text = "Баланс: $balanceStr",
                                color = if (isSurplus) {
                                    SurplusGreenText
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}