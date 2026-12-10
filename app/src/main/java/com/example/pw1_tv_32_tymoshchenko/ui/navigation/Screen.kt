package com.example.pw1_tv_32_tymoshchenko.ui.navigation

sealed class Screen(val route: String) {
    sealed class AdvancedScreen(val title: String) : Screen(title) {
        object MainScreen : AdvancedScreen("microgrid_main_menu")
        object SolarForecast : AdvancedScreen("microgrid_solar_forecast")
        object History : AdvancedScreen("microgrid_history")
        object Analytics : AdvancedScreen("microgrid_analytics")
        object SitesAndMap : AdvancedScreen("microgrid_sites_and_map")
        object SensorMonitor : AdvancedScreen("microgrid_sensor_monitor")
        object TurbineGauge : AdvancedScreen("microgrid_turbine_gauge")
        object AdminPanel : AdvancedScreen("microgrid_admin_panel")
    }
}