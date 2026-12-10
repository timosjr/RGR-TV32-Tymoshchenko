package com.example.pw1_tv_32_tymoshchenko.auth

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDao
import com.example.pw1_tv_32_tymoshchenko.data.local.UserAccountEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val usernameInput: String = "",
    val displayNameInput: String = "",
    val passwordInput: String = "",
    val token: String? = null,
    val decodedToken: DecodedToken? = null,
    val isTokenExpired: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class MicrogridAuthViewModel(
    private val tokenStorage: TokenStorage,
    private val microgridDao: MicrogridDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        restoreSessionFromStorage()
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(usernameInput = value, errorMessage = null) }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayNameInput = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(passwordInput = value, errorMessage = null) }
    }

    fun restoreSessionFromStorage() {
        val savedToken = tokenStorage.getToken()
        if (savedToken.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    token = null,
                    decodedToken = null,
                    isTokenExpired = false
                )
            }
            return
        }

        MockJwtCodec.decodeAndValidate(savedToken)
            .onSuccess { claims ->
                _uiState.update {
                    it.copy(
                        token = savedToken,
                        decodedToken = claims,
                        isTokenExpired = false,
                        errorMessage = null
                    )
                }
            }
            .onFailure { throwable ->
                val expired = throwable is TokenExpiredException
                _uiState.update {
                    it.copy(
                        token = savedToken,
                        decodedToken = null,
                        isTokenExpired = expired,
                        errorMessage = throwable.message
                    )
                }
            }
    }

    fun register(confirmPassword: String, onRegisteredSuccess: () -> Unit) {
        val cleanUsername = _uiState.value.usernameInput.trim()
        val rawDisplayName = _uiState.value.displayNameInput.trim()
        val cleanDisplayName = rawDisplayName.ifBlank { cleanUsername }
        val password = _uiState.value.passwordInput

        if (cleanUsername.length < 3) {
            _uiState.update { it.copy(errorMessage = "Логін має містити щонайменше 3 символи.") }
            return
        }
        if (cleanUsername.contains(" ")) {
            _uiState.update { it.copy(errorMessage = "Логін не повинен містити пробілів.") }
            return
        }
        if (password.length < 4) {
            _uiState.update { it.copy(errorMessage = "Пароль має містити щонайменше 4 символи.") }
            return
        }
        if (password != confirmPassword) {
            _uiState.update { it.copy(errorMessage = "Паролі не збігаються.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            try {
                val existing = microgridDao.findUserByUsername(cleanUsername)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Користувач із логіном «$cleanUsername» уже існує."
                        )
                    }
                    return@launch
                }

                // Якщо база користувачів ще порожня — перший акаунт стає незмінним творцем-адміністратором
                val isFirstAccount = microgridDao.getUsersCount() == 0
                val assignedRole = if (isFirstAccount) MicrogridRole.ADMIN else MicrogridRole.USER

                val account = UserAccountEntity(
                    username = cleanUsername,
                    displayName = cleanDisplayName,
                    passwordHash = PasswordHasher.sha256(password),
                    roleName = assignedRole.name,
                    isCreator = isFirstAccount
                )
                microgridDao.insertUser(account)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        passwordInput = "",
                        displayNameInput = "",
                        statusMessage = "Акаунт «${formatCompactUserName(cleanDisplayName, 20)}» створено. Увійдіть у систему."
                    )
                }
                onRegisteredSuccess()
            } catch (_: SQLiteConstraintException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Користувач із таким логіном уже зареєстрований."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Помилка реєстрації: ${e.localizedMessage ?: "помилка БД"}"
                    )
                }
            }
        }
    }

    fun login(onSuccess: (AuthSession) -> Unit) {
        val cleanUsername = _uiState.value.usernameInput.trim()
        val password = _uiState.value.passwordInput

        if (cleanUsername.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Введіть логін і пароль.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            try {
                val user = microgridDao.findUserByUsername(cleanUsername)
                val expectedHash = PasswordHasher.sha256(password)

                if (user == null || user.passwordHash != expectedHash) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Невірний логін або пароль."
                        )
                    }
                    return@launch
                }

                val role = runCatching { MicrogridRole.valueOf(user.roleName) }
                    .getOrDefault(MicrogridRole.USER)
                // Гарантуємо, що перший адміністратор у системі має прапорець творця
                if (role == MicrogridRole.ADMIN && !user.isCreator && user.id == 1L) {
                    microgridDao.markAsCreator(user.id)
                }

                val displayName = user.displayName.ifBlank { user.username }
                val token = MockJwtCodec.generateToken(
                    username = user.username,
                    displayName = displayName,
                    role = role
                )
                tokenStorage.saveToken(token)
                val claims = MockJwtCodec.decodeAndValidate(token).getOrNull()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        token = token,
                        decodedToken = claims,
                        isTokenExpired = false,
                        passwordInput = "",
                        errorMessage = null
                    )
                }
                onSuccess(
                    AuthSession(
                        username = user.username,
                        displayName = displayName,
                        role = role
                    )
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Помилка під час входу: ${e.localizedMessage ?: "невідома помилка"}"
                    )
                }
            }
        }
    }
}

class MicrogridAuthViewModelFactory(
    private val tokenStorage: TokenStorage,
    private val microgridDao: MicrogridDao
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MicrogridAuthViewModel::class.java)) {
            return MicrogridAuthViewModel(tokenStorage, microgridDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}