package com.example.pw1_tv_32_tymoshchenko.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridSiteItem

@Entity(tableName = "microgrid_history")
data class MicrogridEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val stationName: String,
    val nominalPower: Double,
    val efficiency: Double,
    val load: Double,
    val effectivePower: Double,
    val energyBalance: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val roleName: String,
    val isCreator: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "microgrid_sites")
data class MicrogridSiteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val type: String,
    val status: String,
    val description: String,
    val forecastPowerKw: Double,
    val operatingParamLabel: String,
    val latitude: Double,
    val longitude: Double
) {
    fun toDomainItem(): MicrogridSiteItem = MicrogridSiteItem(
        id = id,
        name = name,
        type = type,
        status = status,
        description = description,
        forecastPowerKw = forecastPowerKw,
        operatingParamLabel = operatingParamLabel,
        latitude = latitude,
        longitude = longitude
    )
}

fun MicrogridSiteItem.toEntity(autoGenerateId: Boolean = false): MicrogridSiteEntity =
    MicrogridSiteEntity(
        id = if (autoGenerateId) 0 else id,
        name = name,
        type = type,
        status = status,
        description = description,
        forecastPowerKw = forecastPowerKw,
        operatingParamLabel = operatingParamLabel,
        latitude = latitude,
        longitude = longitude
    )