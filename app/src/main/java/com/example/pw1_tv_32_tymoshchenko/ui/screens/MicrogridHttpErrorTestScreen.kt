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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pw1_tv_32_tymoshchenko.error.MicrogridErrorHandler
import com.example.pw1_tv_32_tymoshchenko.ui.components.InfoRow
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
fun MicrogridHttpErrorTestScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val errorHandler = remember(appContext) { MicrogridErrorHandler(appContext) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var isRunning by rememberSaveable { mutableStateOf(false) }
    var operationStatus by rememberSaveable {
        mutableStateOf("Очікування перевірки HTTP-відповіді або повторних спроб.")
    }
    var isLastError by rememberSaveable { mutableStateOf(false) }
    var lastAttemptUsed by rememberSaveable { mutableIntStateOf(0) }
    var samplePowerKw by rememberSaveable { mutableStateOf(1450.0) }
    var sampleBalanceKw by rememberSaveable { mutableStateOf(210.0) }

    val errorLogs = remember { mutableStateListOf<String>() }

    fun reloadLogsFromFile() {
        errorLogs.clear()
        errorLogs.addAll(errorHandler.readPersistedLogLines())
    }

    LaunchedEffect(errorHandler) {
        reloadLogsFromFile()
    }

    fun triggerHandledError(
        throwable: Throwable? = null,
        simulatedHttpCode: Int? = null,
        attempts: Int = 1
    ) {
        val info = errorHandler.handle(
            throwable = throwable,
            contextTag = "MicrogridHttpErrorTest",
            simulatedHttpCode = simulatedHttpCode
        )
        isLastError = true
        lastAttemptUsed = attempts
        operationStatus = info.userMessage
        reloadLogsFromFile()
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(info.userMessage)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MicrogridTopBar(
                title = "Перевірка обробки помилок HTTP",
                onBack = onBack
            )

            // Індикатор стану останньої операції та повторних спроб
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isLastError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Статус операції",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isLastError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    Text(
                        text = operationStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isLastError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    if (lastAttemptUsed > 0) {
                        Text(
                            text = "Використано спроб: $lastAttemptUsed",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLastError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
            }

            // Перевірка запиту з повторною спробою (retry)
            Button(
                onClick = {
                    if (isRunning) return@Button
                    coroutineScope.launch {
                        isRunning = true
                        isLastError = false
                        operationStatus = "Спроба #1: запит до сервісу телеметрії..."
                        delay(400L)

                        // Фіксуємо тимчасову мережеву помилку на 1-й спробі та повторюємо запит
                        errorHandler.handle(
                            throwable = IOException("Тимчасовий розрив з'єднання під час опитування вузла"),
                            contextTag = "MicrogridHttpRetry"
                        )
                        operationStatus = "Тимчасовий збій. Повторна спроба #2..."
                        delay(400L)

                        lastAttemptUsed = 2
                        samplePowerKw += 25.0
                        sampleBalanceKw += 15.0
                        isLastError = false
                        operationStatus = "Дані телеметрії успішно оновлено зі спроби #2."
                        reloadLogsFromFile()
                        isRunning = false
                    }
                },
                enabled = !isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (isRunning) "Виконується запит..." else "Перевірити запит (з повторною спробою)",
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Кнопки імітації HTTP 404 та HTTP 500 через MicrogridErrorHandler.handle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isRunning) {
                            triggerHandledError(
                                simulatedHttpCode = 404,
                                attempts = 1
                            )
                        }
                    },
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Імітувати 404", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (!isRunning) {
                            coroutineScope.launch {
                                isRunning = true
                                operationStatus = "Перевірка HTTP 500: спроба #1..."
                                delay(300L)
                                operationStatus = "Повторна спроба #2 при HTTP 500..."
                                delay(300L)
                                isRunning = false
                                triggerHandledError(
                                    simulatedHttpCode = 500,
                                    attempts = 2
                                )
                            }
                        }
                    },
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text("Імітувати 500", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Картка кешованих/поточних показників (зберігається навіть після помилки)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Актуальні показники вузла (кеш)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    InfoRow(label = "Генерація ВДЕ", value = "%.1f кВт".format(samplePowerKw))
                    InfoRow(label = "Поточний баланс", value = "%+.1f кВт".format(sampleBalanceKw))
                }
            }

            // Журнал помилок із файлу microgrid_errors.log
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Журнал помилок",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                errorHandler.clearPersistedLog()
                                errorLogs.clear()
                                operationStatus = "Журнал помилок очищено."
                                isLastError = false
                            }
                        ) {
                            Text("Очистити", fontSize = 12.sp)
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp)

                    if (errorLogs.isEmpty()) {
                        Text(
                            text = "Записів про помилки поки немає.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        errorLogs.asReversed().take(15).forEach { logEntry ->
                            Text(
                                text = logEntry,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}