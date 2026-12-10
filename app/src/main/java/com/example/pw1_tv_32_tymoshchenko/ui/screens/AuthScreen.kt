package com.example.pw1_tv_32_tymoshchenko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw1_tv_32_tymoshchenko.auth.AuthSession
import com.example.pw1_tv_32_tymoshchenko.auth.MicrogridAuthViewModel
import com.example.pw1_tv_32_tymoshchenko.auth.MicrogridAuthViewModelFactory
import com.example.pw1_tv_32_tymoshchenko.auth.TokenStorage
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDatabase

@Composable
fun AuthScreen(
    onAuthSuccess: (AuthSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val tokenStorage = remember(appContext) { TokenStorage(appContext) }
    val microgridDao = remember(appContext) {
        MicrogridDatabase.getDatabase(appContext).microgridDao()
    }
    val authViewModel: MicrogridAuthViewModel = viewModel(
        factory = remember(tokenStorage, microgridDao) {
            MicrogridAuthViewModelFactory(tokenStorage, microgridDao)
        }
    )

    val uiState by authViewModel.uiState.collectAsState()

    var isLoginMode by rememberSaveable { mutableStateOf(true) }
    var confirmPasswordInput by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isLoginMode) "Вхід до системи мікрогріду" else "Реєстрація нового акаунта",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = uiState.usernameInput,
                onValueChange = authViewModel::onUsernameChange,
                label = { Text("Унікальний логін") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isLoginMode) {
                OutlinedTextField(
                    value = uiState.displayNameInput,
                    onValueChange = authViewModel::onDisplayNameChange,
                    label = { Text("Ім'я користувача / оператора") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = uiState.passwordInput,
                onValueChange = authViewModel::onPasswordChange,
                label = { Text("Пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            if (!isLoginMode) {
                OutlinedTextField(
                    value = confirmPasswordInput,
                    onValueChange = { confirmPasswordInput = it },
                    label = { Text("Підтвердіть пароль") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    if (isLoginMode) {
                        authViewModel.login(onSuccess = onAuthSuccess)
                    } else {
                        authViewModel.register(
                            confirmPassword = confirmPasswordInput,
                            onRegisteredSuccess = {
                                confirmPasswordInput = ""
                                isLoginMode = true
                            }
                        )
                    }
                },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isLoginMode) "Увійти" else "Зареєструватися")
            }

            TextButton(
                onClick = {
                    isLoginMode = !isLoginMode
                    confirmPasswordInput = ""
                }
            ) {
                Text(
                    if (isLoginMode) "Немає акаунта? Зареєструватися"
                    else "Вже маєте акаунт? Увійти"
                )
            }

            uiState.errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (uiState.errorMessage == null && uiState.statusMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.statusMessage!!,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}