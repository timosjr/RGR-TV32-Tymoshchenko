package com.example.pw1_tv_32_tymoshchenko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.ui.components.InfoRow
import com.example.pw1_tv_32_tymoshchenko.ui.components.MenuButton
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import com.example.pw1_tv_32_tymoshchenko.ui.navigation.Screen
import com.example.pw1_tv_32_tymoshchenko.viewmodel.MicrogridViewModel

@Composable
fun MicrogridForecastScreen(
    navController: NavHostController,
    operatorName: String,
    viewModel: MicrogridViewModel,
    repository: MicrogridRepository,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val state by viewModel.uiState.collectAsState()

    var stationError by rememberSaveable { mutableStateOf(false) }
    var powerError by rememberSaveable { mutableStateOf(false) }
    var efficiencyError by rememberSaveable { mutableStateOf(false) }
    var loadError by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MicrogridTopBar(
            title = "Прогноз та баланс ВДЕ",
            onBack = onBack
        )

        Text(
            text = "Оператор: $operatorName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Start)
        )

        OutlinedTextField(
            value = state.stationName,
            onValueChange = {
                viewModel.updateStationName(it)
                stationError = false
            },
            label = { Text("Назва станції / об'єкта") },
            isError = stationError,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (stationError) {
            Text(
                "Поле не може бути порожнім",
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        OutlinedTextField(
            value = state.powerInput,
            onValueChange = {
                viewModel.updatePowerInput(it)
                powerError = false
            },
            label = { Text("Номінальна потужність ВДЕ (кВт)") },
            isError = powerError,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (powerError) {
            Text(
                "Введіть додатне число",
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        OutlinedTextField(
            value = state.efficiencyInput,
            onValueChange = {
                viewModel.updateEfficiencyInput(it)
                efficiencyError = false
            },
            label = { Text("Ефективність інвертора (%)") },
            isError = efficiencyError,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (efficiencyError) {
            Text(
                "Значення має бути від 1 до 100",
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        OutlinedTextField(
            value = state.loadInput,
            onValueChange = {
                viewModel.updateLoadInput(it)
                loadError = false
            },
            label = { Text("Навантаження споживачів (кВт)") },
            isError = loadError,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (loadError) {
            Text(
                "Введіть коректне невід'ємне число",
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        if (state.isLoading) {
            CircularProgressIndicator()
        }

        Spacer(modifier = Modifier.height(4.dp))

        MenuButton("Розрахувати енергобаланс") {
            val powerVal = state.powerInput.replace(',', '.').toDoubleOrNull()
            val effVal = state.efficiencyInput.replace(',', '.').toDoubleOrNull()
            val loadVal = state.loadInput.replace(',', '.').toDoubleOrNull()

            stationError = state.stationName.isBlank()
            powerError = powerVal == null || powerVal <= 0.0
            efficiencyError = effVal == null || effVal !in 1.0..100.0
            loadError = loadVal == null || loadVal < 0.0

            if (!stationError && !powerError && !efficiencyError && !loadError) {
                viewModel.performCalculation()
            }
        }

        if (state.isCalculationComplete) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InfoRow(
                        label = "Ефективна генерація",
                        value = "%.1f кВт".format(state.effectivePower)
                    )
                    val balanceLabel = if (state.energyBalance >= 0) "Надлишок" else "Дефіцит"
                    InfoRow(
                        label = "Баланс ($balanceLabel)",
                        value = "%+.1f кВт".format(state.energyBalance)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveCurrentRecord(repository)
                                navController.navigate(Screen.AdvancedScreen.History.route)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Зберегти в історію", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { navController.navigate(Screen.AdvancedScreen.History.route) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Відкрити історію", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}