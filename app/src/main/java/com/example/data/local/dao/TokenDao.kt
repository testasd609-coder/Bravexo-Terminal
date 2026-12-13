package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.TokenEntity
import kotlinx.coroutines.flow.Flow

data class DatabaseStatsSnapshot(
    val totalCount: Int,
    val og10mCount: Int,
    val vet6mCount: Int,
    val fresh24hCount: Int,
    val migratedCount: Int,
    val bondingCount: Int
)

@Dao
interface TokenDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(token: TokenEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tokens: List<TokenEntity>)

    @Query("SELECT * FROM tokens WHERE mint = :mint LIMIT 1")
    suspend fun getByMint(mint: String): TokenEntity?

    @Query("SELECT * FROM tokens WHERE mint IN (:mints)")
    suspend fun getByMints(mints: List<String>): List<TokenEntity>

    @Query("SELECT * FROM tokens WHERE mint = :mint LIMIT 1")
    fun observeByMint(mint: String): Flow<TokenEntity?>

    @Query("SELECT * FROM tokens ORDER BY lastTradeAtMillis DESC LIMIT :limit")
    fun observeRecentTokens(limit: Int = 500): Flow<List<TokenEntity>>

    @Query("SELECT * FROM tokens WHERE isMigrated = 0 AND bondingCurveProgress < 65.0 AND name != '' AND symbol != '' ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeNewPairs(limit: Int = 220): Flow<List<TokenEntity>>

    @Query("SELECT * FROM tokens WHERE isMigrated = 0 AND bondingCurveProgress >= 65.0 AND name != '' AND symbol != '' ORDER BY bondingCurveProgress DESC, lastTradeAtMillis DESC LIMIT :limit")
    fun observeAlmostBonded(limit: Int = 220): Flow<List<TokenEntity>>

    @Query("SELECT * FROM tokens WHERE isMigrated = 1 AND name != '' AND symbol != '' ORDER BY marketCapUsd DESC, lastTradeAtMillis DESC LIMIT :limit")
    fun observeMigrated(limit: Int = 260): Flow<List<TokenEntity>>

    @Query(
        """
        SELECT COUNT(*) AS totalCount,
               SUM(CASE WHEN createdAtMillis <= :tenMonthsCutoff THEN 1 ELSE 0 END) AS og10mCount,
               SUM(CASE WHEN createdAtMillis <= :sixMonthsCutoff THEN 1 ELSE 0 END) AS vet6mCount,
               SUM(CASE WHEN createdAtMillis >= :fresh24hCutoff THEN 1 ELSE 0 END) AS fresh24hCount,
               SUM(CASE WHEN isMigrated = 1 THEN 1 ELSE 0 END) AS migratedCount,
               SUM(CASE WHEN isMigrated = 0 THEN 1 ELSE 0 END) AS bondingCount
        FROM tokens
        """
    )
    fun observeStats(
        tenMonthsCutoff: Long,
        sixMonthsCutoff: Long,
        fresh24hCutoff: Long
    ): Flow<DatabaseStatsSnapshot>

    @Query(
        """
        SELECT * FROM tokens
        WHERE (:query = '' OR LOWER(name) LIKE '%' || LOWER(:query) || '%' OR LOWER(symbol) LIKE '%' || LOWER(:query) || '%' OR LOWER(mint) LIKE '%' || LOWER(:query) || '%')
          AND (:statusFilter = 'ALL' OR (:statusFilter = 'MIGRATED' AND isMigrated = 1) OR (:statusFilter = 'BONDING' AND isMigrated = 0))
          AND (:launchpadFilter = 'ALL' OR launchpad = :launchpadFilter)
          AND (:maxCreatedAt IS NULL OR createdAtMillis <= :maxCreatedAt)
          AND (:minCreatedAt IS NULL OR createdAtMillis >= :minCreatedAt)
        ORDER BY
          CASE WHEN :sortMode = 'MCAP' THEN marketCapUsd END DESC,
          CASE WHEN :sortMode = 'VOLUME' THEN volumeSol END DESC,
          CASE WHEN :sortMode = 'OLDEST' THEN createdAtMillis END ASC,
          CASE WHEN :sortMode = 'NEWEST' THEN createdAtMillis END DESC,
          CASE WHEN :sortMode = 'ACTIVE' THEN lastTradeAtMillis END DESC,
          marketCapUsd DESC
        LIMIT :limit OFFSET :offset
        """
    )
    fun queryDatabasePage(
        query: String,
        statusFilter: String,
        launchpadFilter: String,
        maxCreatedAt: Long?,
        minCreatedAt: Long?,
        sortMode: String,
        limit: Int,
        offset: Int
    ): Flow<List<TokenEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM tokens
        WHERE (:query = '' OR LOWER(name) LIKE '%' || LOWER(:query) || '%' OR LOWER(symbol) LIKE '%' || LOWER(:query) || '%' OR LOWER(mint) LIKE '%' || LOWER(:query) || '%')
          AND (:statusFilter = 'ALL' OR (:statusFilter = 'MIGRATED' AND isMigrated = 1) OR (:statusFilter = 'BONDING' AND isMigrated = 0))
          AND (:launchpadFilter = 'ALL' OR launchpad = :launchpadFilter)
          AND (:maxCreatedAt IS NULL OR createdAtMillis <= :maxCreatedAt)
          AND (:minCreatedAt IS NULL OR createdAtMillis >= :minCreatedAt)
        """
    )
    fun countDatabaseMatches(
        query: String,
        statusFilter: String,
        launchpadFilter: String,
        maxCreatedAt: Long?,
        minCreatedAt: Long?
    ): Flow<Int>

    @Query(
        """
        UPDATE tokens SET
            marketCapSol = :marketCapSol,
            marketCapUsd = :marketCapUsd,
            priceSol = :priceSol,
            vSolInBondingCurve = :vSol,
            vTokensInBondingCurve = :vTokens,
            bondingCurveProgress = :progress,
            volumeSol = volumeSol + :tradeSol,
            volume24hUsd = volume24hUsd + :tradeUsd,
            buyCount = buyCount + :buyInc,
            sellCount = sellCount + :sellInc,
            lastTradeAtMillis = :timestamp,
            isMigrated = CASE WHEN :migrated = 1 THEN 1 ELSE isMigrated END
        WHERE mint = :mint
        """
    )
    suspend fun applyLiveTrade(
        mint: String,
        marketCapSol: Double,
        marketCapUsd: Double,
        priceSol: Double,
        vSol: Double,
        vTokens: Double,
        progress: Double,
        tradeSol: Double,
        tradeUsd: Double,
        buyInc: Int,
        sellInc: Int,
        timestamp: Long,
        migrated: Int
    )

    @Query("UPDATE tokens SET imageUri = :imageUri, description = CASE WHEN description = '' THEN :description ELSE description END, twitter = CASE WHEN twitter = '' THEN :twitter ELSE twitter END, website = CASE WHEN website = '' THEN :website ELSE website END, telegram = CASE WHEN telegram = '' THEN :telegram ELSE telegram END WHERE mint = :mint")
    suspend fun updateMetadata(
        mint: String,
        imageUri: String,
        description: String,
        twitter: String,
        website: String,
        telegram: String
    )

    @Query("UPDATE tokens SET isMigrated = 1, bondingCurveProgress = 100.0, poolAddress = :pool, lastTradeAtMillis = :timestamp WHERE mint = :mint")
    suspend fun markMigrated(mint: String, pool: String, timestamp: Long)

    @Query("SELECT * FROM tokens WHERE imageUri = '' AND metadataUri != '' ORDER BY lastTradeAtMillis DESC LIMIT :limit")
    suspend fun getTokensMissingImage(limit: Int = 20): List<TokenEntity>

    @Query("SELECT * FROM tokens WHERE imageUri = '' OR name = '' OR symbol = '' ORDER BY isMigrated DESC, lastTradeAtMillis DESC LIMIT :limit")
    suspend fun getTokensNeedingEnrichment(limit: Int = 25): List<TokenEntity>

    @Query("DELETE FROM tokens WHERE name = '' OR symbol = ''")
    suspend fun deleteNamelessTokens()

    @Update
    suspend fun update(token: TokenEntity)
}
