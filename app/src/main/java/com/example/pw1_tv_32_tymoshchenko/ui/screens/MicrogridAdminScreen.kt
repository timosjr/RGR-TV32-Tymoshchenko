package com.example.pw1_tv_32_tymoshchenko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pw1_tv_32_tymoshchenko.auth.AuthSession
import com.example.pw1_tv_32_tymoshchenko.auth.MicrogridRole
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDao
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import kotlinx.coroutines.launch

@Composable
fun MicrogridAdminScreen(
    currentSession: AuthSession,
    microgridDao: MicrogridDao,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val allUsers by microgridDao.getAllUsers().collectAsState(initial = emptyList())

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var actionFeedback by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredUsers = remember(allUsers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            allUsers
        } else {
            allUsers.filter { user ->
                user.username.lowercase().contains(q) ||
                        user.displayName.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MicrogridTopBar(
            title = "Панель адміністратора",
            onBack = onBack
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                actionFeedback = null
            },
            label = { Text("Пошук користувача за логіном") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Знайдено облікових записів: ${filteredUsers.size}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        actionFeedback?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredUsers, key = { it.id }) { user ->
                val userRole = runCatching { MicrogridRole.valueOf(user.roleName) }
                    .getOrDefault(MicrogridRole.USER)
                val isSelf = user.username.equals(currentSession.username, ignoreCase = true)
                val isProtectedCreator = user.isCreator

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isProtectedCreator) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Логін: ${user.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (userRole == MicrogridRole.ADMIN) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = if (isProtectedCreator) "Творець • Адмін" else userRole.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (userRole == MicrogridRole.ADMIN) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (isProtectedCreator) {
                            Text(
                                text = "Системний акаунт-творець: захищений від видалення та зміни ролі.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val nextRole = if (userRole == MicrogridRole.ADMIN) {
                                    MicrogridRole.USER
                                } else {
                                    MicrogridRole.ADMIN
                                }
                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            val updated = microgridDao.updateUserRole(user.id, nextRole.name)
                                            actionFeedback = if (updated > 0) {
                                                "Для «${user.username}» встановлено роль: ${nextRole.title}."
                                            } else {
                                                "Не вдалося змінити роль цього акаунта."
                                            }
                                        }
                                    },
                                    enabled = !isSelf,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (userRole == MicrogridRole.ADMIN) {
                                            "Зняти права адміна"
                                        } else {
                                            "Надати права адміна"
                                        },
                                        fontSize = 12.sp
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val deleted = microgridDao.deleteNonCreatorUser(user.id)
                                            actionFeedback = if (deleted > 0) {
                                                "Акаунт «${user.username}» видалено."
                                            } else {
                                                "Цей акаунт захищений від видалення."
                                            }
                                        }
                                    },
                                    enabled = !isSelf,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Text("Видалити", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.padding(bottom = 2.dp))
    }
}