package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AccessRequestEntity
import com.example.data.local.entity.ActionLogEntity
import com.example.data.local.entity.AuthAccountEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet_state WHERE id = 1")
    fun observeWallet(): Flow<WalletStateEntity?>

    @Query("SELECT * FROM wallet_state WHERE id = 1")
    suspend fun getWallet(): WalletStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WalletStateEntity)
}

@Dao
interface PositionDao {
    @Query("SELECT * FROM positions WHERE tokenAmount > 0.0 ORDER BY updatedAtMillis DESC")
    fun observePositions(): Flow<List<PositionEntity>>

    @Query("SELECT * FROM positions WHERE mint = :mint LIMIT 1")
    fun observePosition(mint: String): Flow<PositionEntity?>

    @Query("SELECT * FROM positions WHERE mint = :mint LIMIT 1")
    suspend fun getPosition(mint: String): PositionEntity?

    @Query("SELECT mint FROM positions WHERE tokenAmount > 0.0")
    suspend fun getOpenPositionMints(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosition(position: PositionEntity)

    @Query("DELETE FROM positions WHERE mint = :mint")
    suspend fun deletePosition(mint: String)

    @Query("DELETE FROM positions")
    suspend fun clearAllPositions()
}

@Dao
interface TradeFillDao {
    @Query("SELECT * FROM trade_fills ORDER BY timestampMillis DESC")
    fun observeAllFills(): Flow<List<TradeFillEntity>>

    @Query("SELECT * FROM trade_fills WHERE mint = :mint ORDER BY timestampMillis ASC")
    fun observeFillsForMint(mint: String): Flow<List<TradeFillEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFill(fill: TradeFillEntity): Long

    @Query("DELETE FROM trade_fills")
    suspend fun clearAllFills()
}

@Dao
interface CalloutDao {
    @Query("SELECT * FROM callouts ORDER BY createdAtMillis DESC")
    fun observeAllCallouts(): Flow<List<CalloutEntity>>

    @Query("SELECT * FROM callouts WHERE mint = :mint AND isManual = 0 LIMIT 1")
    suspend fun findAutoCallout(mint: String): CalloutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallout(callout: CalloutEntity): Long

    @Query(
        """
        UPDATE callouts
        SET liveMcapUsd = :liveMcapUsd,
            peakMcapUsd = CASE WHEN :liveMcapUsd > peakMcapUsd THEN :liveMcapUsd ELSE peakMcapUsd END,
            imageUri = CASE WHEN imageUri = '' AND :imageUri != '' THEN :imageUri ELSE imageUri END,
            updatedAtMillis = :timestamp
        WHERE mint = :mint
        """
    )
    suspend fun updateLiveMcapForMint(mint: String, liveMcapUsd: Double, imageUri: String, timestamp: Long)

    @Query("DELETE FROM callouts WHERE id = :id")
    suspend fun deleteCallout(id: Long)
}

@Dao
interface FilterPresetDao {
    @Query("SELECT * FROM filter_presets ORDER BY createdAtMillis DESC")
    fun observeAllPresets(): Flow<List<FilterPresetEntity>>

    @Query("SELECT * FROM filter_presets WHERE category = :category ORDER BY createdAtMillis DESC")
    fun observePresetsForCategory(category: String): Flow<List<FilterPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: FilterPresetEntity): Long

    @Query("DELETE FROM filter_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)
}

@Dao
interface ActionLogDao {
    @Query("SELECT * FROM action_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeLogs(limit: Int = 300): Flow<List<ActionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ActionLogEntity): Long

    @Query("DELETE FROM action_logs")
    suspend fun clearLogs()
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfile(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)
}

@Dao
interface AuthAccountDao {
    @Query("SELECT * FROM auth_accounts WHERE isSessionActive = 1 AND isActive = 1 LIMIT 1")
    fun observeActiveAccount(): Flow<AuthAccountEntity?>

    @Query("SELECT * FROM auth_accounts ORDER BY CASE WHEN role = 'ADMIN' THEN 0 ELSE 1 END, createdAtMillis ASC")
    fun observeAllAccounts(): Flow<List<AuthAccountEntity>>

    @Query("SELECT * FROM auth_accounts WHERE LOWER(username) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): AuthAccountEntity?

    @Query("SELECT * FROM auth_accounts WHERE role = 'ADMIN' ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryAdmin(): AuthAccountEntity?

    @Query("SELECT COUNT(*) FROM auth_accounts WHERE role = 'ADMIN' AND passwordHash != ''")
    fun observeConfiguredAdminCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM auth_accounts WHERE role = 'ADMIN' AND passwordHash != ''")
    suspend fun countConfiguredAdmins(): Int

    @Query("SELECT COUNT(*) FROM auth_accounts WHERE isSessionActive = 1 AND isActive = 1 AND role = 'ADMIN'")
    suspend fun countActiveAdminSessions(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: AuthAccountEntity): Long

    @Update
    suspend fun updateAccount(account: AuthAccountEntity)

    @Query("UPDATE auth_accounts SET isSessionActive = 0")
    suspend fun clearAllActiveSessions()

    @Query("UPDATE auth_accounts SET isSessionActive = 1 WHERE id = :accountId")
    suspend fun activateSession(accountId: Long)
}

@Dao
interface AccessRequestDao {
    @Query("SELECT * FROM access_requests ORDER BY createdAtMillis DESC")
    fun observeAllRequests(): Flow<List<AccessRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: AccessRequestEntity): Long

    @Query("UPDATE access_requests SET deliveryStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)
}
