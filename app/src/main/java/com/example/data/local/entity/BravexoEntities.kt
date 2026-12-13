package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tokens",
    indices = [
        Index(value = ["createdAtMillis"]),
        Index(value = ["marketCapUsd"]),
        Index(value = ["lastTradeAtMillis"]),
        Index(value = ["isMigrated"]),
        Index(value = ["launchpad"])
    ]
)
data class TokenEntity(
    @PrimaryKey val mint: String,
    val name: String,
    val symbol: String,
    val description: String = "",
    val imageUri: String = "",
    val metadataUri: String = "",
    val creator: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastTradeAtMillis: Long = System.currentTimeMillis(),
    val marketCapSol: Double = 28.0,
    val marketCapUsd: Double = 0.0,
    val priceSol: Double = 0.000000028,
    val volumeSol: Double = 0.0,
    val volume24hUsd: Double = 0.0,
    val bondingCurveProgress: Double = 0.0,
    val vSolInBondingCurve: Double = 30.0,
    val vTokensInBondingCurve: Double = 1_073_000_000.0,
    val totalSupply: Double = 1_000_000_000.0,
    val isMigrated: Boolean = false,
    val poolAddress: String = "",
    val buyCount: Int = 0,
    val sellCount: Int = 0,
    val twitter: String = "",
    val website: String = "",
    val telegram: String = "",
    val source: String = "pumpportal",
    val indexedAtMillis: Long = System.currentTimeMillis(),
    // Multi-launchpad & Pro On-Chain Audit Telemetry (v2)
    val launchpad: String = "pump.fun",
    val liquidityUsd: Double = 0.0,
    val holderCount: Int = 0,
    val topHoldersPercent: Double = 0.0,
    val organicScore: Double = 0.0,
    val mintAuthDisabled: Boolean = true,
    val freezeAuthDisabled: Boolean = true,
    val isVerified: Boolean = false
)

@Entity(tableName = "wallet_state")
data class WalletStateEntity(
    @PrimaryKey val id: Int = 1,
    val solBalance: Double = 10.0,
    val usdcBalance: Double = 0.0,
    val displayCurrency: String = "SOL",
    val initialSolBalance: Double = 10.0,
    val totalTopUpsSol: Double = 0.0,
    val realizedPnlSol: Double = 0.0,
    val quickBuySol: Double = 0.5,
    val priorityFeeSol: Double = 0.001,
    val autoPlayClips: Boolean = true,
    val clipSfxEnabled: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "positions")
data class PositionEntity(
    @PrimaryKey val mint: String,
    val symbol: String,
    val name: String,
    val imageUri: String = "",
    val tokenAmount: Double,
    val avgEntryPriceSol: Double,
    val avgEntryMcapUsd: Double,
    val totalCostSol: Double,
    val realizedPnlSol: Double = 0.0,
    val openedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trade_fills",
    indices = [Index(value = ["mint"]), Index(value = ["timestampMillis"])]
)
data class TradeFillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mint: String,
    val symbol: String,
    val name: String,
    val imageUri: String = "",
    val side: String, // "BUY" or "SELL"
    val solAmount: Double,
    val tokenAmount: Double,
    val feeSol: Double,
    val priceSol: Double,
    val priceUsd: Double,
    val marketCapUsd: Double,
    val entryMcapUsd: Double = 0.0,
    val realizedPnlSol: Double = 0.0,
    val realizedPnlUsd: Double = 0.0,
    val roiPercent: Double = 0.0,
    val priceImpactPercent: Double = 0.0,
    val isClosingTrade: Boolean = false,
    val clipTier: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "callouts",
    indices = [Index(value = ["mint"]), Index(value = ["createdAtMillis"])]
)
data class CalloutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mint: String,
    val symbol: String,
    val name: String,
    val imageUri: String = "",
    val category: String, // GRADUATION, BREAKOUT, FRESH_RUNNER, MIGRATED, MANUAL
    val isManual: Boolean = false,
    val note: String = "",
    val callMcapUsd: Double,
    val liveMcapUsd: Double,
    val peakMcapUsd: Double,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "filter_presets")
data class FilterPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // NEW_PAIRS, ALMOST_BONDED, MIGRATED
    val searchQuery: String = "",
    val minMcapUsd: Double? = null,
    val maxMcapUsd: Double? = null,
    val minVolumeSol: Double? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    // Extended Pro Filter Preset fields (v2)
    val launchpadsCsv: String = "",
    val excludeKeywords: String = "",
    val maxVolumeSol: Double? = null,
    val minLiquidityUsd: Double? = null,
    val minHolders: Int? = null,
    val maxTopHoldersPct: Double? = null,
    val minCurvePct: Double? = null,
    val maxCurvePct: Double? = null,
    val maxAgeMinutes: Int? = null,
    val minTxns: Int? = null,
    val requireTwitter: Boolean = false,
    val requireWebsite: Boolean = false,
    val requireTelegram: Boolean = false,
    val requireAnySocial: Boolean = false,
    val requireSafeAudit: Boolean = false,
    val sortMode: String = "DEFAULT"
)

@Entity(
    tableName = "action_logs",
    indices = [Index(value = ["timestampMillis"])]
)
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String,
    val title: String,
    val details: String,
    val mint: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Bravexo Trader",
    val handle: String = "@bravexo_trader",
    val bio: String = "",
    val avatarUri: String = "",
    val xp: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val lastHandleChangeMillis: Long = 0L,
    val boundUsername: String = ""
) {
    fun remainingHandleCooldownMs(nowMillis: Long = System.currentTimeMillis()): Long {
        if (lastHandleChangeMillis <= 0L) return 0L
        val elapsed = nowMillis - lastHandleChangeMillis
        return (HANDLE_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
    }

    companion object {
        const val HANDLE_COOLDOWN_MS: Long = 7L * 24L * 60L * 60L * 1000L
    }
}

@Entity(
    tableName = "auth_accounts",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["email"], unique = true)
    ]
)
data class AuthAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val email: String,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val role: String = "USER", // "ADMIN" or "USER"
    val isActive: Boolean = true,
    val isSessionActive: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
    val hasPasswordConfigured: Boolean get() = passwordHash.isNotBlank() && passwordSalt.isNotBlank()
}

@Entity(
    tableName = "access_requests",
    indices = [Index(value = ["createdAtMillis"])]
)
data class AccessRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val requestedUsername: String,
    val email: String,
    val note: String = "",
    val deliveryStatus: String = "SENT_AUTO", // SENT_AUTO, QUEUED_LOCAL, APPROVED, REJECTED
    val createdAtMillis: Long = System.currentTimeMillis()
)
