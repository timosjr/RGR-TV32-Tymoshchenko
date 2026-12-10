package com.example.pw1_tv_32_tymoshchenko.model

data class MicrogridSiteItem(
    val id: Int = 0,
    val name: String,
    val type: String,
    val status: String,
    val description: String,
    val forecastPowerKw: Double,
    val operatingParamLabel: String,
    val latitude: Double,
    val longitude: Double
)

fun defaultMicrogridSites(): List<MicrogridSiteItem> = listOf(
    MicrogridSiteItem(
        id = 1,
        name = "Подільський СЕС-вузол №1",
        type = "Сонячна + АКБ",
        status = "Активний",
        description = "Сонячний масив з літій-залізо-фосфатним накопичувачем для згладжування піків.",
        forecastPowerKw = 1450.0,
        operatingParamLabel = "SOC АКБ: 84%",
        latitude = 49.2331,
        longitude = 28.4682
    ),
    MicrogridSiteItem(
        id = 2,
        name = "Карпатський ВЕС-кластер №2",
        type = "Вітрова + Гібрид",
        status = "Активний",
        description = "Вітрогенераторний кластер із резервним інверторним контуром.",
        forecastPowerKw = 2300.0,
        operatingParamLabel = "Швидкість вітру: 8.4 м/с",
        latitude = 48.3161,
        longitude = 24.5004
    ),
    MicrogridSiteItem(
        id = 3,
        name = "Дніпровський мікрогрід №3",
        type = "Гібрид (СЕС+ВЕС+АКБ)",
        status = "Активний",
        description = "Балансувальний вузол із прогнозуванням генерації та автоматичним перемиканням режимів.",
        forecastPowerKw = 1920.0,
        operatingParamLabel = "Резерв: 610 кВт",
        latitude = 48.4647,
        longitude = 35.0462
    ),
    MicrogridSiteItem(
        id = 4,
        name = "Буковинський СЕС-модуль №4",
        type = "Сонячна станція",
        status = "На обслуговуванні",
        description = "Планова перевірка стринг-інверторів та калібрування датчиків освітленості.",
        forecastPowerKw = 1100.0,
        operatingParamLabel = "Інсоляція: 520 Вт/м²",
        latitude = 48.2917,
        longitude = 25.9352
    ),
    MicrogridSiteItem(
        id = 5,
        name = "Поліський гібридний вузол №5",
        type = "Мікрогідро + АКБ",
        status = "Активний",
        description = "Автономний вузол стабільної базової генерації з акумуляторним буфером.",
        forecastPowerKw = 2750.0,
        operatingParamLabel = "Рівень буфера: 91%",
        latitude = 51.4982,
        longitude = 27.6001
    )
)