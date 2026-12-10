package com.example.pw1_tv_32_tymoshchenko.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridSiteItem
import com.example.pw1_tv_32_tymoshchenko.ui.components.InfoRow
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

private enum class SitesViewMode(val label: String) {
    LIST("Список"),
    MAP("Карта")
}

private enum class SitesSortMode(val label: String) {
    POWER_DESC("Потужність ↓"),
    POWER_ASC("Потужність ↑"),
    NAME_ASC("Назва А–Я")
}

private data class CreateSiteFormDraft(
    val name: String = "",
    val type: String = "Сонячна + АКБ",
    val status: String = "Активний",
    val powerText: String = "",
    val operatingParam: String = "",
    val description: String = "",
    val addressText: String = "",
    val latitudeText: String = "",
    val longitudeText: String = ""
)

@SuppressLint("MissingPermission")
@Composable
fun MicrogridSitesAndMapScreen(
    navController: NavHostController,
    repository: MicrogridRepository,
    canManageSites: Boolean = false,
    onOpenSiteDetails: (MicrogridSiteItem) -> Unit = {},
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val coroutineScope = rememberCoroutineScope()

    val allSites by repository.allSites.collectAsState(initial = emptyList())

    var viewMode by rememberSaveable { mutableStateOf(SitesViewMode.LIST) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf("Усі типи") }
    var selectedStatus by rememberSaveable { mutableStateOf("Усі статуси") }
    var sortMode by rememberSaveable { mutableStateOf(SitesSortMode.POWER_DESC) }
    var selectedSiteId by rememberSaveable { mutableStateOf<Int?>(null) }
    var filterMenuExpanded by remember { mutableStateOf(false) }

    var isCreatingSite by rememberSaveable { mutableStateOf(false) }
    var isPickingPointOnMap by rememberSaveable { mutableStateOf(false) }
    var formDraft by remember { mutableStateOf(CreateSiteFormDraft()) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var isSavingSite by rememberSaveable { mutableStateOf(false) }
    var isGeocodingAddress by rememberSaveable { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var currentUserLatLng by remember { mutableStateOf<LatLng?>(null) }
    var locationStatus by remember {
        mutableStateOf(
            if (hasLocationPermission) "Визначення GPS..." else "GPS вимкнено (дозволи не надано)"
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                (permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        hasLocationPermission = granted
        locationStatus = if (granted) {
            currentUserLatLng?.let { "GPS: %.4f, %.4f".format(it.latitude, it.longitude) }
                ?: "Визначення GPS..."
        } else {
            "GPS вимкнено (дозволи не надано)"
        }
    }

    LaunchedEffect(Unit) {
        MapsInitializer.initialize(appContext)
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) {
            onDispose { }
        } else {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
                .setMinUpdateIntervalMillis(2_000L)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    val latLng = LatLng(loc.latitude, loc.longitude)
                    currentUserLatLng = latLng
                    locationStatus = "GPS: %.4f, %.4f".format(loc.latitude, loc.longitude)
                }
            }
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    currentUserLatLng = LatLng(loc.latitude, loc.longitude)
                    locationStatus = "GPS: %.4f, %.4f".format(loc.latitude, loc.longitude)
                }
            }
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            onDispose {
                fusedClient.removeLocationUpdates(callback)
            }
        }
    }

    val availableTypes = remember(allSites) {
        listOf("Усі типи") + allSites.map { it.type }.distinct()
    }
    val availableStatuses = remember(allSites) {
        listOf("Усі статуси") + allSites.map { it.status }.distinct()
    }

    val visibleSites = remember(allSites, searchQuery, selectedType, selectedStatus, sortMode) {
        val q = searchQuery.trim().lowercase()
        val filtered = allSites.filter { site ->
            val matchesQuery = q.isEmpty() ||
                    site.name.lowercase().contains(q) ||
                    site.type.lowercase().contains(q) ||
                    site.operatingParamLabel.lowercase().contains(q)
            val matchesType = selectedType == "Усі типи" || site.type == selectedType
            val matchesStatus = selectedStatus == "Усі статуси" || site.status == selectedStatus
            matchesQuery && matchesType && matchesStatus
        }
        when (sortMode) {
            SitesSortMode.POWER_DESC -> filtered.sortedByDescending { it.forecastPowerKw }
            SitesSortMode.POWER_ASC -> filtered.sortedBy { it.forecastPowerKw }
            SitesSortMode.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
        }
    }

    val selectedSite = remember(visibleSites, selectedSiteId) {
        visibleSites.firstOrNull { it.id == selectedSiteId }
    }

    val activeFiltersCount = (if (selectedType != "Усі типи") 1 else 0) +
            (if (selectedStatus != "Усі статуси") 1 else 0)

    // --- Режим вибору координат дотиком на мапі ---
    if (isPickingPointOnMap) {
        var pickedLatLng by remember {
            mutableStateOf(
                run {
                    val lat = formDraft.latitudeText.replace(',', '.').toDoubleOrNull()
                    val lng = formDraft.longitudeText.replace(',', '.').toDoubleOrNull()
                    if (lat != null && lng != null) LatLng(lat, lng)
                    else currentUserLatLng ?: LatLng(49.2331, 28.4682)
                }
            )
        }
        val pickerCameraState = rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(pickedLatLng, 8f)
        }
        val pickedMarkerState = remember {
            MarkerState(position = pickedLatLng)
        }

        LaunchedEffect(pickedLatLng) {
            pickedMarkerState.position = pickedLatLng
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MicrogridTopBar(
                title = "Вибір точки на мапі",
                onBack = { isPickingPointOnMap = false }
            )
            Text(
                text = "Натисніть на потрібне місце на мапі, щоб задати координати нового об'єкта.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Обрано: %.5f, %.5f".format(pickedLatLng.latitude, pickedLatLng.longitude),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = pickerCameraState,
                    onMapClick = { latLng -> pickedLatLng = latLng },
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = true,
                        myLocationButtonEnabled = hasLocationPermission
                    )
                ) {
                    Marker(
                        state = pickedMarkerState,
                        title = "Нова точка об'єкта",
                        snippet = "%.5f, %.5f".format(pickedLatLng.latitude, pickedLatLng.longitude),
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { isPickingPointOnMap = false },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Скасувати")
                }
                Button(
                    onClick = {
                        formDraft = formDraft.copy(
                            latitudeText = "%.6f".format(Locale.US, pickedLatLng.latitude),
                            longitudeText = "%.6f".format(Locale.US, pickedLatLng.longitude)
                        )
                        formError = null
                        isPickingPointOnMap = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Підтвердити точку")
                }
            }
        }
        return
    }

    // --- Режим створення нового об'єкта (лише для адміністратора) ---
    if (isCreatingSite && canManageSites) {
        val typeOptions = listOf(
            "Сонячна + АКБ",
            "Вітрова + Гібрид",
            "Гібрид (СЕС+ВЕС+АКБ)",
            "Сонячна станція",
            "Мікрогідро + АКБ"
        )
        val statusOptions = listOf("Активний", "На обслуговуванні")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MicrogridTopBar(
                title = "Новий об'єкт мікрогріду",
                onBack = {
                    isCreatingSite = false
                    formError = null
                }
            )

            OutlinedTextField(
                value = formDraft.name,
                onValueChange = { formDraft = formDraft.copy(name = it); formError = null },
                label = { Text("Назва станції / вузла") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "Тип установки:", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                typeOptions.take(2).forEach { opt ->
                    FilterChip(
                        selected = formDraft.type == opt,
                        onClick = { formDraft = formDraft.copy(type = opt) },
                        label = { Text(opt, fontSize = 11.sp) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                typeOptions.drop(2).forEach { opt ->
                    FilterChip(
                        selected = formDraft.type == opt,
                        onClick = { formDraft = formDraft.copy(type = opt) },
                        label = { Text(opt, fontSize = 11.sp) }
                    )
                }
            }

            Text(text = "Статус:", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusOptions.forEach { st ->
                    FilterChip(
                        selected = formDraft.status == st,
                        onClick = { formDraft = formDraft.copy(status = st) },
                        label = { Text(st, fontSize = 12.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = formDraft.powerText,
                onValueChange = { formDraft = formDraft.copy(powerText = it); formError = null },
                label = { Text("Прогнозована потужність (кВт)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = formDraft.operatingParam,
                onValueChange = { formDraft = formDraft.copy(operatingParam = it); formError = null },
                label = { Text("Робочий параметр (наприклад: SOC АКБ: 85%)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = formDraft.addressText,
                    onValueChange = { formDraft = formDraft.copy(addressText = it); formError = null },
                    label = { Text("Адреса для пошуку координат") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val queryAddress = formDraft.addressText.trim()
                        if (queryAddress.isEmpty()) {
                            formError = "Введіть адресу для визначення координат."
                            return@OutlinedButton
                        }
                        isGeocodingAddress = true
                        formError = null
                        coroutineScope.launch {
                            val foundCoords = geocodeAddress(context, queryAddress)
                            isGeocodingAddress = false
                            if (foundCoords != null) {
                                formDraft = formDraft.copy(
                                    latitudeText = "%.6f".format(Locale.US, foundCoords.latitude),
                                    longitudeText = "%.6f".format(Locale.US, foundCoords.longitude)
                                )
                            } else {
                                formError = "Не вдалося знайти координати за адресою. Спробуйте уточнити або вкажіть точку на мапі."
                            }
                        }
                    },
                    enabled = !isGeocodingAddress
                ) {
                    if (isGeocodingAddress) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Знайти", fontSize = 12.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formDraft.latitudeText,
                    onValueChange = { formDraft = formDraft.copy(latitudeText = it); formError = null },
                    label = { Text("Широта (lat)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = formDraft.longitudeText,
                    onValueChange = { formDraft = formDraft.copy(longitudeText = it); formError = null },
                    label = { Text("Довгота (lng)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = {
                    formError = null
                    isPickingPointOnMap = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Вказати точку на мапі", fontWeight = FontWeight.SemiBold)
            }

            OutlinedTextField(
                value = formDraft.description,
                onValueChange = { formDraft = formDraft.copy(description = it); formError = null },
                label = { Text("Короткий опис об'єкта") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            formError?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        isCreatingSite = false
                        formError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Скасувати")
                }

                Button(
                    onClick = {
                        val cleanName = formDraft.name.trim()
                        val power = formDraft.powerText.replace(',', '.').toDoubleOrNull()
                        val lat = formDraft.latitudeText.replace(',', '.').toDoubleOrNull()
                        val lng = formDraft.longitudeText.replace(',', '.').toDoubleOrNull()

                        if (cleanName.isBlank()) {
                            formError = "Вкажіть назву об'єкта."
                            return@Button
                        }
                        if (power == null || power <= 0.0) {
                            formError = "Вкажіть коректну потужність (> 0 кВт)."
                            return@Button
                        }
                        if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                            formError = "Вкажіть коректні координати (виберіть на мапі, за адресою або вручну)."
                            return@Button
                        }

                        val newSite = MicrogridSiteItem(
                            name = cleanName,
                            type = formDraft.type,
                            status = formDraft.status,
                            description = formDraft.description.trim().ifBlank {
                                "Об'єкт мікрогріду з відновлюваними джерелами."
                            },
                            forecastPowerKw = power,
                            operatingParamLabel = formDraft.operatingParam.trim().ifBlank {
                                "Номінальний режим"
                            },
                            latitude = lat,
                            longitude = lng
                        )

                        isSavingSite = true
                        coroutineScope.launch {
                            val result = repository.addSite(newSite)
                            isSavingSite = false
                            result.onSuccess {
                                formDraft = CreateSiteFormDraft()
                                formError = null
                                isCreatingSite = false
                            }.onFailure { err ->
                                formError = "Помилка збереження: ${err.localizedMessage ?: "невідома помилка"}"
                            }
                        }
                    },
                    enabled = !isSavingSite,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(if (isSavingSite) "Збереження..." else "Зберегти у БД")
                }
            }
        }
        return
    }

    // --- Основний екран: Список / Карта ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MicrogridTopBar(
            title = "Об'єкти мікрогріду та карта",
            onBack = onBack
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SitesViewMode.entries.forEach { mode ->
                FilterChip(
                    selected = viewMode == mode,
                    onClick = { viewMode = mode },
                    label = { Text(mode.label, fontSize = 12.sp) }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (canManageSites) {
                Button(
                    onClick = {
                        formDraft = CreateSiteFormDraft()
                        formError = null
                        isCreatingSite = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("+ Новий об'єкт", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Пошук станції або параметра") }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                OutlinedButton(onClick = { filterMenuExpanded = true }) {
                    val badge = if (activeFiltersCount > 0) " ($activeFiltersCount)" else ""
                    Text("Фільтри$badge", fontSize = 12.sp)
                }

                DropdownMenu(
                    expanded = filterMenuExpanded,
                    onDismissRequest = { filterMenuExpanded = false }
                ) {
                    Text(
                        text = "Тип установки",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    availableTypes.forEach { typeOption ->
                        val isChosen = selectedType == typeOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isChosen) "✓ $typeOption" else typeOption,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                selectedType = typeOption
                                filterMenuExpanded = false
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "Статус роботи",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    availableStatuses.forEach { statusOption ->
                        val isChosen = selectedStatus == statusOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isChosen) "✓ $statusOption" else statusOption,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                selectedStatus = statusOption
                                filterMenuExpanded = false
                            }
                        )
                    }

                    if (activeFiltersCount > 0 || searchQuery.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Скинути всі фільтри",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                searchQuery = ""
                                selectedType = "Усі типи"
                                selectedStatus = "Усі статуси"
                                selectedSiteId = null
                                filterMenuExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    sortMode = when (sortMode) {
                        SitesSortMode.POWER_DESC -> SitesSortMode.POWER_ASC
                        SitesSortMode.POWER_ASC -> SitesSortMode.NAME_ASC
                        SitesSortMode.NAME_ASC -> SitesSortMode.POWER_DESC
                    }
                }
            ) {
                Text(sortMode.label, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Об'єктів: ${visibleSites.size}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }

        if (viewMode == SitesViewMode.MAP) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (hasLocationPermission) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = locationStatus,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!hasLocationPermission) {
                        TextButton(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        ) {
                            Text("GPS", fontSize = 11.sp)
                        }
                    }
                }
            }

            val focusLatLng = selectedSite?.let { LatLng(it.latitude, it.longitude) }
                ?: currentUserLatLng
                ?: visibleSites.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
                ?: LatLng(49.2331, 28.4682)

            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(focusLatLng, 6.2f)
            }

            LaunchedEffect(selectedSite?.id) {
                val active = selectedSite ?: return@LaunchedEffect
                MapsInitializer.initialize(appContext)
                runCatching {
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newCameraPosition(
                            CameraPosition.fromLatLngZoom(LatLng(active.latitude, active.longitude), 10.5f)
                        ),
                        durationMs = 650
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = true,
                        myLocationButtonEnabled = hasLocationPermission
                    )
                ) {
                    currentUserLatLng?.let { userPos ->
                        val userMarkerState = remember(userPos.latitude, userPos.longitude) {
                            MarkerState(position = userPos)
                        }
                        Marker(
                            state = userMarkerState,
                            title = "Ви тут",
                            snippet = "Поточна позиція пристрою",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }

                    visibleSites.forEach { site ->
                        val isSelected = selectedSiteId == site.id
                        val siteMarkerState = remember(site.id, site.latitude, site.longitude) {
                            MarkerState(position = LatLng(site.latitude, site.longitude))
                        }
                        Marker(
                            state = siteMarkerState,
                            title = site.name,
                            snippet = "${site.type} • ${site.status} | ${site.forecastPowerKw.toInt()} кВт",
                            icon = BitmapDescriptorFactory.defaultMarker(
                                if (isSelected) BitmapDescriptorFactory.HUE_GREEN
                                else BitmapDescriptorFactory.HUE_RED
                            ),
                            onClick = {
                                selectedSiteId = site.id
                                false
                            }
                        )
                    }
                }
            }
        } else {
            if (visibleSites.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Об'єктів за поточними параметрами не знайдено.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleSites, key = { it.id }) { site ->
                        val isSelected = selectedSiteId == site.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSiteId = if (isSelected) null else site.id
                                },
                            border = if (isSelected) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = site.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${site.forecastPowerKw.toInt()} кВт",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${site.type} • ${site.status}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = site.operatingParamLabel,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = site.description,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedSite != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            selectedSite?.let { activeSite ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeSite.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { selectedSiteId = null }) {
                                Text("Згорнути", fontSize = 12.sp)
                            }
                        }
                        Text(
                            text = "${activeSite.type} | ${activeSite.status} | ${activeSite.forecastPowerKw} кВт",
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Координати: %.4f, %.4f".format(activeSite.latitude, activeSite.longitude),
                            fontSize = 12.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canManageSites) {
                                OutlinedButton(
                                    onClick = {
                                        selectedSiteId = null
                                        coroutineScope.launch {
                                            repository.deleteSite(activeSite.id)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Text("Видалити", fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = { onOpenSiteDetails(activeSite) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Детальніше", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MicrogridSiteDetailsScreen(
    site: MicrogridSiteItem,
    onBack: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MicrogridTopBar(
                title = "Деталі об'єкта",
                onBack = onBack
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoRow(label = "Назва", value = site.name)
                    InfoRow(label = "Тип установки", value = site.type)
                    InfoRow(label = "Статус", value = site.status)
                    InfoRow(label = "Прогнозована потужність", value = "${site.forecastPowerKw} кВт")
                    InfoRow(label = "Параметр режиму", value = site.operatingParamLabel)
                    InfoRow(
                        label = "Координати",
                        value = "%.4f, %.4f".format(site.latitude, site.longitude)
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )

                    Text(
                        text = "Опис",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = site.description,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private suspend fun geocodeAddress(context: Context, addressQuery: String): LatLng? =
    withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(addressQuery, 1) { addresses ->
                        val first = addresses.firstOrNull()
                        if (cont.isActive) {
                            cont.resume(first?.let { LatLng(it.latitude, it.longitude) })
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocationName(addressQuery, 1)
                results?.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            }
        } catch (_: Exception) {
            null
        }
    }