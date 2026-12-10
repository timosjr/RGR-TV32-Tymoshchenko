package com.example.pw1_tv_32_tymoshchenko

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.pw1_tv_32_tymoshchenko.auth.AuthSession
import com.example.pw1_tv_32_tymoshchenko.auth.MicrogridRole
import com.example.pw1_tv_32_tymoshchenko.auth.TokenStorage
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDatabase
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.model.defaultMicrogridSites
import com.example.pw1_tv_32_tymoshchenko.ui.navigation.AdvancedNavHostController
import com.example.pw1_tv_32_tymoshchenko.ui.screens.AuthScreen
import com.example.pw1_tv_32_tymoshchenko.ui.theme.PW1_TV32_TymoshchenkoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PW1_TV32_TymoshchenkoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val appContext = applicationContext
                    val tokenStorage = remember(appContext) {
                        TokenStorage(appContext)
                    }
                    val roomRepository = remember(appContext) {
                        MicrogridRepository(MicrogridDatabase.getDatabase(appContext).microgridDao())
                    }

                    LaunchedEffect(roomRepository) {
                        roomRepository.seedInitialSitesIfEmpty(defaultMicrogridSites())
                    }

                    var isAuthenticated by rememberSaveable { mutableStateOf(false) }
                    var activeUsername by rememberSaveable { mutableStateOf<String?>(null) }
                    var activeDisplayName by rememberSaveable { mutableStateOf<String?>(null) }
                    var activeRoleName by rememberSaveable { mutableStateOf<String?>(null) }

                    val navController = rememberNavController()

                    val handleLogout: () -> Unit = {
                        tokenStorage.clearToken()
                        activeUsername = null
                        activeDisplayName = null
                        activeRoleName = null
                        isAuthenticated = false
                    }

                    if (!isAuthenticated) {
                        AuthScreen(
                            onAuthSuccess = { session: AuthSession ->
                                activeUsername = session.username
                                activeDisplayName = session.displayName
                                activeRoleName = session.role.name
                                isAuthenticated = true
                            }
                        )
                    } else {
                        val currentRole = runCatching {
                            activeRoleName?.let { MicrogridRole.valueOf(it) }
                        }.getOrNull() ?: MicrogridRole.USER

                        val currentSession = AuthSession(
                            username = activeUsername ?: "operator",
                            displayName = activeDisplayName ?: activeUsername ?: "Оператор",
                            role = currentRole
                        )

                        AdvancedNavHostController(
                            navController = navController,
                            repository = roomRepository,
                            session = currentSession,
                            onUpdateDisplayName = { newName -> activeDisplayName = newName },
                            onLogout = handleLogout
                        )
                    }
                }
            }
        }
    }
}