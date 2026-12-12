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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pw1_tv_32_tymoshchenko.auth.AuthSession
import com.example.pw1_tv_32_tymoshchenko.auth.formatCompactUserName
import com.example.pw1_tv_32_tymoshchenko.notifications.MicrogridAlertCategory
import com.example.pw1_tv_32_tymoshchenko.notifications.MicrogridNotificationHelper
import com.example.pw1_tv_32_tymoshchenko.notifications.MicrogridNotificationStore
import com.example.pw1_tv_32_tymoshchenko.ui.components.InfoRow
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AlertLogEntry(
    val time: String,
    val title: String,
    val detail: String
)

@Composable
fun MicrogridSettingsScreen(
    session: AuthSession,
    onUpdateDisplayName: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onOpenHttpErrorTest: () -> Unit = {}
) {
    val context = LocalContext.current

    var displayNameDraft by rememberSaveable(session.displayName) {
        mutableStateOf(session.displayName)
    }
    var profileSavedNote by rememberSaveable { mutableStateOf<String?>(null) }

    var thresholdAlertsEnabled by rememberSaveable { mutableStateOf(true) }
    var balanceAlertsEnabled by rememberSaveable { mutableStateOf(true) }
    var maintenanceRemindersEnabled by rememberSaveable { mutableStateOf(false) }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val alertLogs = remember {
        mutableStateListOf(
            AlertLogEntry(
                time = "09:15",
                title = "Баланс генерації ВДЕ",
                detail = "Надлишок потужності спрямовано на заряд накопичувачів (АКБ)."
            ),
            AlertLogEntry(
                time = "12:40",
                title = "Контроль параметрів інвертора",
                detail = "Температура силового блоку та ККД у межах норми."
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MicrogridTopBar(
            title = "Налаштування",
            onBack = onBack
        )

        // 1. Налаштування акаунта / профілю
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Профіль користувача",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                InfoRow(label = "Логін", value = session.username)
                InfoRow(label = "Роль", value = session.role.title)
                InfoRow(
                    label = "Коротке ім'я",
                    value = formatCompactUserName(session.displayName, maxChars = 12)
                )

                OutlinedTextField(
                    value = displayNameDraft,
                    onValueChange = {
                        displayNameDraft = it
                        profileSavedNote = null
                    },
                    label = { Text("Відображуване ім'я") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val clean = displayNameDraft.trim()
                        if (clean.isNotEmpty()) {
                            onUpdateDisplayName(clean)
                            profileSavedNote = "Ім'я оновлено."
                        } else {
                            profileSavedNote = "Ім'я не може бути порожнім."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Зберегти профіль")
                }

                profileSavedNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider()

                Button(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB3261E),
                        contentColor = Color.White
                    )
                ) {
                    Text("Вийти з акаунта", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 2. Перехід до перевірки обробки помилок HTTP (між профілем і сповіщеннями)
        OutlinedButton(
            onClick = onOpenHttpErrorTest,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "Перевірити обробку помилок HTTP",
                fontWeight = FontWeight.SemiBold
            )
        }

        // 3. Налаштування сповіщень та журнал повідомлень
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Центр сповіщень мікрогріду",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Порогові відхилення сенсорів", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Сповіщення при перевищенні порога датчиків",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = thresholdAlertsEnabled,
                        onCheckedChange = { thresholdAlertsEnabled = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Дефіцит / надлишок балансу", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Оповіщення про зміну режиму генерації та АКБ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = balanceAlertsEnabled,
                        onCheckedChange = { balanceAlertsEnabled = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Регламентні нагадування", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Перевірка вузлів та інверторного обладнання",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = maintenanceRemindersEnabled,
                        onCheckedChange = { maintenanceRemindersEnabled = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val notificationId = MicrogridNotificationStore.nextNotificationId()
                            val detailText =
                                "Канал оповіщень активний (пороги: ${if (thresholdAlertsEnabled) "Увімк." else "Вимк."})."

                            MicrogridNotificationHelper.showInteractiveNotification(
                                context = context,
                                notificationId = notificationId,
                                title = "Тестове сповіщення мікрогріду (#$notificationId)",
                                message = detailText,
                                category = MicrogridAlertCategory.THRESHOLD_ALERT
                            )

                            alertLogs.add(
                                0,
                                AlertLogEntry(
                                    time = timeFormatter.format(Date()),
                                    title = "Тестове сповіщення мікрогріду (#$notificationId)",
                                    detail = detailText
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Надіслати тест", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { alertLogs.clear() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Очистити журнал", fontSize = 12.sp)
                    }
                }

                if (alertLogs.isEmpty()) {
                    Text(
                        text = "Журнал сповіщень порожній.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    alertLogs.take(5).forEach { entry ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = entry.time,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = entry.detail,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}