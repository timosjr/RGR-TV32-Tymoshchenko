package com.example.pw1_tv_32_tymoshchenko.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.model.ChartTimeRange
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridChartPoint
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridSiteItem
import com.example.pw1_tv_32_tymoshchenko.ui.components.MicrogridTopBar
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class AnalyticsTab(val label: String) {
    STREAM("Телеметрія"),
    CHARTS("Графіки ВДЕ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MicrogridAnalyticsScreen(
    navController: NavHostController,
    repository: MicrogridRepository,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val sites by repository.allSites.collectAsState(initial = emptyList())

    var selectedTab by rememberSaveable { mutableStateOf(AnalyticsTab.STREAM) }
    var selectedSiteId by rememberSaveable { mutableStateOf<Int?>(null) }

    val activeSite = remember(sites, selectedSiteId) {
        sites.firstOrNull { it.id == selectedSiteId } ?: sites.firstOrNull()
    }

    var stationSearchText by rememberSaveable(activeSite?.id) {
        mutableStateOf(
            activeSite?.let { "${it.name} (${it.forecastPowerKw.toInt()} кВт)" } ?: ""
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val matchingSites = remember(sites, stationSearchText) {
        val raw = stationSearchText.trim()
        val cleanQuery = raw.substringBefore(" (").trim().lowercase()
        if (cleanQuery.isEmpty()) {
            sites
        } else {
            val filtered = sites.filter { site ->
                site.name.lowercase().contains(cleanQuery) ||
                        site.type.lowercase().contains(cleanQuery) ||
                        site.forecastPowerKw.toInt().toString().contains(cleanQuery)
            }
            filtered.ifEmpty { sites }
        }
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
            title = "Аналітика мікрогріду",
            onBack = onBack
        )

        // Випадаючий список із пошуком по станціях
        if (sites.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "У базі ще немає об'єктів мікрогріду. Додайте станцію у розділі «Об'єкти та карта».",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = stationSearchText,
                    onValueChange = { text ->
                        stationSearchText = text
                        dropdownExpanded = true
                    },
                    label = { Text("Пошук та вибір станції") },
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Відкрити список станцій"
                        )
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    matchingSites.take(25).forEach { site ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${site.name} • ${site.forecastPowerKw.toInt()} кВт",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${site.type} • ${site.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                selectedSiteId = site.id
                                stationSearchText = "${site.name} (${site.forecastPowerKw.toInt()} кВт)"
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            activeSite?.let { site ->
                when (selectedTab) {
                    AnalyticsTab.STREAM -> AdaptiveStreamSection(site = site)
                    AnalyticsTab.CHARTS -> AdaptiveChartsSection(site = site)
                }
            }
        }
    }
}

@Composable
private fun AdaptiveStreamSection(site: MicrogridSiteItem) {
    var isSensorDisconnected by rememberSaveable(site.id) { mutableStateOf(false) }
    var retryCount by rememberSaveable(site.id) { mutableIntStateOf(0) }
    var tick by rememberSaveable(site.id) { mutableIntStateOf(0) }

    LaunchedEffect(site.id, isSensorDisconnected) {
        while (true) {
            delay(2000L)
            if (!isSensorDisconnected) {
                tick += 1
            }
        }
    }

    val basePowerKw = site.forecastPowerKw
    val statusFactor = if (site.status.contains("обслуговуван", ignoreCase = true)) 0.55 else 0.86
    val waveFactor = 1.0 + 0.06 * sin(tick * 0.7)
    val calibratedGenerationKw = basePowerKw * statusFactor * waveFactor
    val loadKw = basePowerKw * (0.74 + 0.04 * sin(tick * 0.45 + 1.1))
    val netBalanceKw = calibratedGenerationKw - loadKw
    val batteryForecastKw = netBalanceKw * 0.65

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isSensorDisconnected) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isSensorDisconnected) {
                        "Втрачено зв'язок із датчиком (${site.name})"
                    } else {
                        "Активний потік: ${site.name}"
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = if (isSensorDisconnected) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
                Text(
                    text = "Номінал: ${basePowerKw.toInt()} кВт | ${site.operatingParamLabel} | Відновлень: $retryCount",
                    fontSize = 12.sp,
                    color = if (isSensorDisconnected) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricRow(
                    label = "Генерація ВДЕ",
                    value = if (isSensorDisconnected) "Немає сигналу" else "%.1f кВт".format(Locale.US, calibratedGenerationKw),
                    isWarning = isSensorDisconnected
                )
                HorizontalDivider(thickness = 0.5.dp)
                MetricRow(
                    label = "Поточне навантаження",
                    value = if (isSensorDisconnected) "—" else "%.1f кВт".format(Locale.US, loadKw)
                )
                HorizontalDivider(thickness = 0.5.dp)
                MetricRow(
                    label = "Прогноз накопичувача (АКБ)",
                    value = if (isSensorDisconnected) "—" else "%+.1f кВт".format(Locale.US, batteryForecastKw)
                )
                HorizontalDivider(thickness = 0.5.dp)
                val balanceMode = if (netBalanceKw >= 0.0) "Надлишок" else "Дефіцит"
                MetricRow(
                    label = "Баланс ($balanceMode)",
                    value = if (isSensorDisconnected) "—" else "%+.1f кВт".format(Locale.US, netBalanceKw),
                    isBold = true
                )
            }
        }

        if (isSensorDisconnected) {
            Button(
                onClick = {
                    retryCount += 1
                    isSensorDisconnected = false
                    tick += 1
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Повторне підключення", fontWeight = FontWeight.SemiBold)
            }
        } else {
            Button(
                onClick = { isSensorDisconnected = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            ) {
                Text("Перевірити збій датчика телеметрії", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AdaptiveChartsSection(site: MicrogridSiteItem) {
    var timeRange by rememberSaveable(site.id) { mutableStateOf(ChartTimeRange.HOURS) }
    var refreshCounter by rememberSaveable(site.id) { mutableIntStateOf(0) }
    var selectedIndex by rememberSaveable(site.id) { mutableStateOf<Int?>(null) }
    var zoomScale by rememberSaveable(site.id) { mutableStateOf(1f) }

    val nominalKw = site.forecastPowerKw.toFloat().coerceAtLeast(1f)
    val statusMultiplier = if (site.status.contains("обслуговуван", ignoreCase = true)) 0.55f else 0.92f

    val points = remember(site.id, site.forecastPowerKw, site.status, timeRange, refreshCounter) {
        val baseSeed = site.id * 97 + timeRange.ordinal * 29 + refreshCounter * 11
        val localRng = kotlin.random.Random(baseSeed)
        when (timeRange) {
            ChartTimeRange.HOURS -> List(12) { idx ->
                val hour = idx * 2
                val curve = 0.52f + 0.48f * sin((idx / 11.0) * Math.PI).toFloat()
                val actual = (nominalKw * statusMultiplier * curve * (0.90f + localRng.nextFloat() * 0.16f))
                    .coerceIn(0.1f, nominalKw)
                    .round1()
                val forecast = (actual * (0.94f + localRng.nextFloat() * 0.14f))
                    .coerceIn(0.1f, nominalKw * 1.05f)
                    .round1()
                MicrogridChartPoint(idx, String.format(Locale.US, "%02d:00", hour), actual, forecast)
            }
            ChartTimeRange.DAYS -> (1..7).map { day ->
                val actual = (nominalKw * statusMultiplier * (0.68f + localRng.nextFloat() * 0.28f))
                    .coerceIn(0.1f, nominalKw)
                    .round1()
                val forecast = (actual * (0.92f + localRng.nextFloat() * 0.15f))
                    .coerceIn(0.1f, nominalKw * 1.05f)
                    .round1()
                MicrogridChartPoint(day - 1, "День $day", actual, forecast)
            }
            ChartTimeRange.WEEKS -> (1..4).map { week ->
                val actual = (nominalKw * statusMultiplier * (0.72f + localRng.nextFloat() * 0.24f))
                    .coerceIn(0.1f, nominalKw)
                    .round1()
                val forecast = (actual * (0.94f + localRng.nextFloat() * 0.12f))
                    .coerceIn(0.1f, nominalKw * 1.05f)
                    .round1()
                MicrogridChartPoint(week - 1, "Тижд. $week", actual, forecast)
            }
            ChartTimeRange.NODES -> {
                val labels = listOf("Генерація", "Інвертор", "АКБ-буфер", "Власні потр.", "Навант.")
                val ratios = listOf(0.92f, 0.88f, 0.45f, 0.12f, 0.76f)
                labels.mapIndexed { idx, label ->
                    val actual = (nominalKw * statusMultiplier * ratios[idx] * (0.92f + localRng.nextFloat() * 0.14f))
                        .coerceAtLeast(0.1f)
                        .round1()
                    val forecast = (actual * (0.95f + localRng.nextFloat() * 0.10f))
                        .coerceAtLeast(0.1f)
                        .round1()
                    MicrogridChartPoint(idx, label, actual, forecast)
                }
            }
        }
    }

    val values = points.map { it.actualPowerKw }
    val avgKw = if (values.isNotEmpty()) values.average().toFloat().round1() else 0f
    val peakKw = values.maxOrNull()?.round1() ?: 0f
    val minKw = values.minOrNull()?.round1() ?: 0f
    val selectedPoint = selectedIndex?.let { idx -> points.getOrNull(idx) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChartTimeRange.entries.forEach { range ->
                FilterChip(
                    selected = timeRange == range,
                    onClick = {
                        timeRange = range
                        selectedIndex = null
                    },
                    label = { Text(range.label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryBox(title = "Середнє", value = "$avgKw кВт", modifier = Modifier.weight(1f))
            SummaryBox(title = "Пікове", value = "$peakKw кВт", modifier = Modifier.weight(1f))
            SummaryBox(title = "Мінімум", value = "$minKw кВт", modifier = Modifier.weight(1f))
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (selectedPoint != null) {
                    Text(
                        text = "${site.name} • ${selectedPoint.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Потужність: ${selectedPoint.actualPowerKw} кВт | Прогноз: ${selectedPoint.forecastPowerKw} кВт",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Натисніть на стовпчик або точку графіка для перегляду значень станції",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Масштаб графіка", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = String.format(Locale.US, "%.1fx", zoomScale),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = zoomScale,
                    onValueChange = { zoomScale = it.coerceIn(1f, 2.5f) },
                    valueRange = 1f..2.5f
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                PowerBarLineCanvas(
                    points = points,
                    averageKw = avgKw,
                    peakKw = peakKw,
                    selectedIndex = selectedIndex,
                    zoomScale = zoomScale,
                    onSelectIndex = { selectedIndex = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "■ Потужність (кВт)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "— Прогноз (кВт)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "-- Сер. / Пік",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(
            onClick = {
                refreshCounter += 1
                selectedIndex = null
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Оновити графік")
        }
    }
}

@Composable
private fun SummaryBox(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PowerBarLineCanvas(
    points: List<MicrogridChartPoint>,
    averageKw: Float,
    peakKw: Float,
    selectedIndex: Int?,
    zoomScale: Float,
    onSelectIndex: (Int?) -> Unit
) {
    if (points.isEmpty()) return

    val maxVal = ((maxOf(peakKw, points.maxOf { maxOf(it.actualPowerKw, it.forecastPowerKw) })) * 1.15f)
        .coerceAtLeast(10f)
    val baseWidthDp = (340f * zoomScale).dp
    val chartHeightDp = 225.dp
    val horizontalScroll = rememberScrollState()

    val primaryColor = MaterialTheme.colorScheme.primary
    val selectedBarColor = MaterialTheme.colorScheme.secondary
    val lineColor = MaterialTheme.colorScheme.tertiary
    val avgLineColor = MaterialTheme.colorScheme.secondary
    val peakLineColor = MaterialTheme.colorScheme.error

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScroll)
        ) {
            Canvas(
                modifier = Modifier
                    .width(baseWidthDp)
                    .height(chartHeightDp)
                    .pointerInput(points, zoomScale) {
                        detectTapGestures { offset ->
                            val count = points.size
                            if (count == 0) return@detectTapGestures
                            val stepX = size.width / count.toFloat()
                            val hitIdx = (offset.x / stepX).toInt().coerceIn(0, count - 1)
                            onSelectIndex(if (selectedIndex == hitIdx) null else hitIdx)
                        }
                    }
            ) {
                val count = points.size
                val stepX = size.width / count.toFloat()
                val barWidth = (stepX * 0.52f).coerceAtLeast(6f)
                val bottomPadding = 24.dp.toPx()
                val topPadding = 12.dp.toPx()
                val usableHeight = (size.height - bottomPadding - topPadding).coerceAtLeast(1f)

                fun yForValue(v: Float): Float {
                    val ratio = (v / maxVal).coerceIn(0f, 1f)
                    return topPadding + usableHeight * (1f - ratio)
                }

                points.forEachIndexed { idx, point ->
                    val centerX = stepX * (idx + 0.5f)
                    val topY = yForValue(point.actualPowerKw)
                    val barHeight = (size.height - bottomPadding - topY).coerceAtLeast(2f)
                    drawRect(
                        color = if (idx == selectedIndex) selectedBarColor else primaryColor,
                        topLeft = Offset(centerX - barWidth / 2f, topY),
                        size = Size(barWidth, barHeight)
                    )
                }

                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                drawLine(
                    color = avgLineColor,
                    start = Offset(0f, yForValue(averageKw)),
                    end = Offset(size.width, yForValue(averageKw)),
                    strokeWidth = 2f,
                    pathEffect = dash
                )
                drawLine(
                    color = peakLineColor,
                    start = Offset(0f, yForValue(peakKw)),
                    end = Offset(size.width, yForValue(peakKw)),
                    strokeWidth = 2f,
                    pathEffect = dash
                )

                if (points.size >= 2) {
                    val linePath = Path()
                    points.forEachIndexed { idx, point ->
                        val x = stepX * (idx + 0.5f)
                        val y = yForValue(point.forecastPowerKw)
                        if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }

                points.forEachIndexed { idx, point ->
                    val x = stepX * (idx + 0.5f)
                    val y = yForValue(point.forecastPowerKw)
                    drawCircle(
                        color = lineColor,
                        radius = if (idx == selectedIndex) 7f else 5f,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScroll),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (idx == selectedIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    isWarning: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isBold || isWarning) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun Float.round1(): Float = (this * 10f).roundToInt() / 10f