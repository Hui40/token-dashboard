package com.codex.llmdashboard.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SiteDao {
    @Query("SELECT * FROM sites ORDER BY sortOrder ASC, createdAt ASC")
    fun observeSites(): Flow<List<SiteEntity>>

    @Query("SELECT * FROM site_results")
    fun observeResults(): Flow<List<SiteResultEntity>>

    @Query("SELECT * FROM account_usage")
    fun observeAccountUsage(): Flow<List<AccountUsageEntity>>

    @Query("SELECT * FROM sites ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getSites(): List<SiteEntity>

    @Query("SELECT * FROM sites WHERE id = :siteId LIMIT 1")
    suspend fun getSite(siteId: String): SiteEntity?

    @Query("SELECT * FROM site_results WHERE siteId = :siteId LIMIT 1")
    suspend fun getResult(siteId: String): SiteResultEntity?

    @Query("SELECT * FROM account_usage WHERE siteId = :siteId LIMIT 1")
    suspend fun getAccountUsage(siteId: String): AccountUsageEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM sites")
    suspend fun nextSortOrder(): Int

    @Upsert
    suspend fun upsertSite(site: SiteEntity)

    @Upsert
    suspend fun upsertResult(result: SiteResultEntity)

    @Upsert
    suspend fun upsertAccountUsage(accountUsage: AccountUsageEntity)

    @Delete
    suspend fun deleteSite(site: SiteEntity)

    @Query("DELETE FROM site_results WHERE siteId = :siteId")
    suspend fun deleteResult(siteId: String)

    @Query("DELETE FROM account_usage WHERE siteId = :siteId")
    suspend fun deleteAccountUsage(siteId: String)

    @Query("UPDATE sites SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :siteId")
    suspend fun updateSortOrder(siteId: String, sortOrder: Int, updatedAt: Long)

    @Query("UPDATE sites SET rechargeRate = :rechargeRate, updatedAt = :updatedAt WHERE id = :siteId")
    suspend fun updateRechargeRate(siteId: String, rechargeRate: Double, updatedAt: Long)

    @Query("UPDATE sites SET accountProvider = :provider, loginTokenFetchedAt = :fetchedAt, loginInvalid = :invalid, updatedAt = :updatedAt WHERE id = :siteId")
    suspend fun updateLoginStatus(
        siteId: String,
        provider: AccountProvider,
        fetchedAt: Long,
        invalid: Boolean,
        updatedAt: Long,
    )

    @Query("UPDATE sites SET loginInvalid = :invalid, updatedAt = :updatedAt WHERE id = :siteId")
    suspend fun updateLoginInvalid(siteId: String, invalid: Boolean, updatedAt: Long)
}
