package com.example.pw1_tv_32_tymoshchenko.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.pw1_tv_32_tymoshchenko.auth.AuthSession
import com.example.pw1_tv_32_tymoshchenko.auth.MicrogridRole
import com.example.pw1_tv_32_tymoshchenko.auth.TokenStorage
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDatabase
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridSiteItem
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridAdminScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridAnalyticsScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridForecastScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridHistoryScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridHttpErrorTestScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridMainMenuScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridSensorMonitorScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridSettingsScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridSiteDetailsScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridSitesAndMapScreen
import com.example.pw1_tv_32_tymoshchenko.ui.screens.MicrogridTurbineGaugeScreen
import com.example.pw1_tv_32_tymoshchenko.viewmodel.MicrogridViewModel

@Composable
fun AdvancedNavHostController(
    navController: NavHostController,
    repository: MicrogridRepository? = null,
    session: AuthSession = AuthSession(
        username = "operator",
        displayName = "Оператор",
        role = MicrogridRole.USER
    ),
    onUpdateDisplayName: (String) -> Unit = {},
    startDestination: String = Screen.AdvancedScreen.MainScreen.route,
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val tokenStorage = remember(appContext) { TokenStorage(appContext) }
    val dbDao = remember(appContext) { MicrogridDatabase.getDatabase(appContext).microgridDao() }
    val effectiveRepository = remember(repository, dbDao) {
        repository ?: MicrogridRepository(dbDao)
    }
    val sharedViewModel: MicrogridViewModel = viewModel()

    LaunchedEffect(appContext) {
        sharedViewModel.attachContext(appContext)
    }

    val handleLogout: () -> Unit = {
        tokenStorage.clearToken()
        onLogout()
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.AdvancedScreen.MainScreen.route) {
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showHttpErrorTest by rememberSaveable { mutableStateOf(false) }

            when {
                showHttpErrorTest -> {
                    MicrogridHttpErrorTestScreen(
                        onBack = { showHttpErrorTest = false }
                    )
                }
                showSettings -> {
                    MicrogridSettingsScreen(
                        session = session,
                        onUpdateDisplayName = onUpdateDisplayName,
                        onLogout = handleLogout,
                        onBack = { showSettings = false },
                        onOpenHttpErrorTest = { showHttpErrorTest = true }
                    )
                }
                else -> {
                    MicrogridMainMenuScreen(
                        navController = navController,
                        session = session,
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }

        composable(
            route = "${Screen.AdvancedScreen.SolarForecast.route}/{operatorName}",
            arguments = listOf(
                navArgument("operatorName") {
                    type = NavType.StringType
                    defaultValue = "Оператор"
                }
            )
        ) { backStackEntry ->
            val operatorName = backStackEntry.arguments?.getString("operatorName") ?: "Оператор"
            MicrogridForecastScreen(
                navController = navController,
                operatorName = operatorName,
                viewModel = sharedViewModel,
                repository = effectiveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AdvancedScreen.History.route) {
            MicrogridHistoryScreen(
                navController = navController,
                repository = effectiveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AdvancedScreen.Analytics.route) {
            MicrogridAnalyticsScreen(
                navController = navController,
                repository = effectiveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AdvancedScreen.SitesAndMap.route) {
            var detailSite by remember { mutableStateOf<MicrogridSiteItem?>(null) }
            val currentDetail = detailSite
            if (currentDetail != null) {
                MicrogridSiteDetailsScreen(
                    site = currentDetail,
                    onBack = { detailSite = null }
                )
            } else {
                MicrogridSitesAndMapScreen(
                    navController = navController,
                    repository = effectiveRepository,
                    canManageSites = session.role == MicrogridRole.ADMIN,
                    onOpenSiteDetails = { site -> detailSite = site },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Screen.AdvancedScreen.SensorMonitor.route) {
            MicrogridSensorMonitorScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AdvancedScreen.TurbineGauge.route) {
            MicrogridTurbineGaugeScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AdvancedScreen.AdminPanel.route) {
            if (session.role == MicrogridRole.ADMIN) {
                MicrogridAdminScreen(
                    currentSession = session,
                    microgridDao = dbDao,
                    onBack = { navController.popBackStack() }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.popBackStack()
                }
            }
        }
    }
}