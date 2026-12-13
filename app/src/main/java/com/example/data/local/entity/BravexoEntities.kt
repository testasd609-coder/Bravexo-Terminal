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
        Index(value = ["isMigrated"])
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
    val indexedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_state")
data class WalletStateEntity(
    @PrimaryKey val id: Int = 1,
    val solBalance: Double = 10.0,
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
    val createdAtMillis: Long = System.currentTimeMillis()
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
    val bio: String = "Paper trading memecoinow z danymi live z Pump.fun.",
    val avatarUri: String = "",
    val xp: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
