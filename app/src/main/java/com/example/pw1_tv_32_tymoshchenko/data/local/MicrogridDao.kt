package com.example.pw1_tv_32_tymoshchenko.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MicrogridDao {

    // --- Історія розрахунків ---
    @Query("SELECT * FROM microgrid_history ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<MicrogridEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: MicrogridEntity)

    @Query("DELETE FROM microgrid_history")
    suspend fun clearHistory()

    // --- Акаунти користувачів ---
    @Query("SELECT * FROM user_accounts WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findUserByUsername(username: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts ORDER BY isCreator DESC, id ASC")
    fun getAllUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun getUsersCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserAccountEntity): Long

    @Query("UPDATE user_accounts SET roleName = :newRoleName WHERE id = :userId AND isCreator = 0")
    suspend fun updateUserRole(userId: Long, newRoleName: String): Int

    @Query("UPDATE user_accounts SET isCreator = 1 WHERE id = :userId")
    suspend fun markAsCreator(userId: Long)

    @Query("DELETE FROM user_accounts WHERE id = :userId AND isCreator = 0")
    suspend fun deleteNonCreatorUser(userId: Long): Int

    // --- Об'єкти мікрогріду ---
    @Query("SELECT * FROM microgrid_sites ORDER BY id ASC")
    fun getAllSites(): Flow<List<MicrogridSiteEntity>>

    @Query("SELECT COUNT(*) FROM microgrid_sites")
    suspend fun getSitesCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSite(site: MicrogridSiteEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSitesIgnoreConflict(sites: List<MicrogridSiteEntity>)

    @Query("DELETE FROM microgrid_sites WHERE id = :siteId")
    suspend fun deleteSiteById(siteId: Int)
}