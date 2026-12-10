package com.example.pw1_tv_32_tymoshchenko.data.repository

import android.util.Log
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDao
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridEntity
import com.example.pw1_tv_32_tymoshchenko.data.local.toEntity
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridSiteItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class MicrogridRepository(private val microgridDao: MicrogridDao) {

    private val _cachedRecords = MutableStateFlow<List<MicrogridEntity>>(emptyList())
    val cachedRecords = _cachedRecords.asStateFlow()

    val allRecords: Flow<List<MicrogridEntity>> = microgridDao.getAllRecords()

    val allSites: Flow<List<MicrogridSiteItem>> = microgridDao.getAllSites()
        .map { entities -> entities.map { it.toDomainItem() } }

    suspend fun insert(record: MicrogridEntity) {
        try {
            microgridDao.insertRecord(record)
            _cachedRecords.update { currentList -> listOf(record) + currentList }
        } catch (e: Exception) {
            Log.e("MicrogridRepository", "Помилка збереження розрахунку в Room: ${e.localizedMessage}")
        }
    }

    suspend fun clear() {
        try {
            microgridDao.clearHistory()
            _cachedRecords.value = emptyList()
        } catch (e: Exception) {
            Log.e("MicrogridRepository", "Помилка очищення історії в Room: ${e.localizedMessage}")
        }
    }

    suspend fun seedInitialSitesIfEmpty(initialSites: List<MicrogridSiteItem>) {
        try {
            if (microgridDao.getSitesCount() == 0 && initialSites.isNotEmpty()) {
                microgridDao.insertSitesIgnoreConflict(
                    initialSites.map { it.toEntity(autoGenerateId = true) }
                )
            }
        } catch (e: Exception) {
            Log.e("MicrogridRepository", "Помилка початкового засіву об'єктів: ${e.localizedMessage}")
        }
    }

    suspend fun addSite(site: MicrogridSiteItem): Result<Long> {
        return try {
            val insertedId = microgridDao.insertSite(site.toEntity(autoGenerateId = true))
            Result.success(insertedId)
        } catch (e: Exception) {
            Log.e("MicrogridRepository", "Помилка додавання об'єкта мікрогріду: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun deleteSite(siteId: Int): Result<Unit> {
        return try {
            microgridDao.deleteSiteById(siteId)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("MicrogridRepository", "Помилка видалення об'єкта мікрогріду: ${e.localizedMessage}")
            Result.failure(e)
        }
    }
}