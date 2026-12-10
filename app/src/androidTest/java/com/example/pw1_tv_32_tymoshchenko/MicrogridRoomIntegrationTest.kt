package com.example.pw1_tv_32_tymoshchenko

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDao
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridDatabase
import com.example.pw1_tv_32_tymoshchenko.data.local.MicrogridEntity
import com.example.pw1_tv_32_tymoshchenko.data.local.UserAccountEntity
import com.example.pw1_tv_32_tymoshchenko.data.repository.MicrogridRepository
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridSiteItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MicrogridRoomIntegrationTest {

    private lateinit var database: MicrogridDatabase
    private lateinit var dao: MicrogridDao
    private lateinit var repository: MicrogridRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, MicrogridDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.microgridDao()
        repository = MicrogridRepository(dao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun creatorAccount_cannotBeDeletedOrDemoted() = runBlocking {
        val creatorId = dao.insertUser(
            UserAccountEntity(
                username = "creator",
                displayName = "Головний Адмін",
                passwordHash = "hash_creator",
                roleName = "ADMIN",
                isCreator = true
            )
        )

        val updatedRows = dao.updateUserRole(creatorId, "USER")
        val deletedRows = dao.deleteNonCreatorUser(creatorId)
        val storedCreator = dao.findUserByUsername("creator")

        assertEquals(0, updatedRows)
        assertEquals(0, deletedRows)
        assertNotNull(storedCreator)
        assertEquals("ADMIN", storedCreator?.roleName)
    }

    @Test
    fun repository_addAndDeleteSite_updatesSitesFlow() = runBlocking {
        val newSite = MicrogridSiteItem(
            name = "Тестова СЕС-1",
            type = "Сонячна + АКБ",
            status = "Активний",
            description = "Тестовий вузол",
            forecastPowerKw = 500.0,
            operatingParamLabel = "SOC: 90%",
            latitude = 50.45,
            longitude = 30.52
        )

        val insertResult = repository.addSite(newSite)
        assertTrue(insertResult.isSuccess)

        val sitesAfterAdd = repository.allSites.first()
        assertEquals(1, sitesAfterAdd.size)
        assertEquals("Тестова СЕС-1", sitesAfterAdd.first().name)

        val deleteResult = repository.deleteSite(sitesAfterAdd.first().id)
        assertTrue(deleteResult.isSuccess)
        assertTrue(repository.allSites.first().isEmpty())
    }

    @Test
    fun repository_insertHistoryRecord_persistsInRoom() = runBlocking {
        val record = MicrogridEntity(
            stationName = "Сонячна станція Лубни",
            nominalPower = 50.0,
            efficiency = 90.0,
            load = 35.0,
            effectivePower = 45.0,
            energyBalance = 10.0
        )

        repository.insert(record)
        val records = repository.allRecords.first()

        assertEquals(1, records.size)
        assertEquals(10.0, records.first().energyBalance, 0.01)
    }
}