package com.example.domain.model

enum class AppTab {
    TRENCHES,
    DATABASE,
    CALLOUTS,
    ANALYZER,
    PORTFOLIO,
    PROFILE
}

enum class TrenchesCategory(val key: String, val label: String) {
    NEW_PAIRS("NEW_PAIRS", "New Pairs"),
    ALMOST_BONDED("ALMOST_BONDED", "Almost Bonded"),
    MIGRATED("MIGRATED", "Migrated")
}

enum class ChartTimeframe(val label: String, val seconds: Long, val pumpTimeframe: Int) {
    S1("1s", 1L, 1),
    S15("15s", 15L, 1),
    M1("1m", 60L, 1),
    M5("5m", 300L, 5),
    M15("15m", 900L, 15)
}

enum class ChartStyle {
    CANDLES,
    AREA
}

enum class ChartValueMode {
    MCAP_USD,
    PRICE_SOL
}

enum class DatabaseAgeFilter(val key: String, val label: String) {
    ALL("ALL", "All"),
    OG_10M("OG_10M", "10m+ OG"),
    VET_6M("VET_6M", "6m+"),
    MONTH_1M("MONTH_1M", "1m+"),
    FRESH_24H("FRESH_24H", "Fresh 24h")
}

enum class DatabaseStatusFilter(val key: String, val label: String) {
    ALL("ALL", "All"),
    BONDING("BONDING", "Curve"),
    MIGRATED("MIGRATED", "Migrated")
}

enum class DatabaseSortMode(val key: String, val label: String) {
    MCAP("MCAP", "MCap"),
    VOLUME("VOLUME", "Volume"),
    OLDEST("OLDEST", "Oldest"),
    NEWEST("NEWEST", "Newest"),
    ACTIVE("ACTIVE", "Active")
}

enum class ClipTier(val key: String, val headline: String, val subtitle: String) {
    MOONSHOT("MOONSHOT", "MOONSHOT", "LEGENDARNY STRZAL"),
    PROFIT("PROFIT", "PROFIT LOCKED", "SOLIDNY ZYSK"),
    BREAK_EVEN("BREAK_EVEN", "BREAK-EVEN", "WYJSCIE NA ZERO"),
    REKT("REKT", "REKT", "LEKCJA RYNKU");

    companion object {
        fun fromRoi(roiPercent: Double): ClipTier = when {
            roiPercent >= 100.0 -> MOONSHOT
            roiPercent > 2.0 -> PROFIT
            roiPercent >= -2.0 -> BREAK_EVEN
            else -> REKT
        }

        fun fromKey(key: String): ClipTier = entries.firstOrNull { it.key == key } ?: BREAK_EVEN
    }
}

enum class WsConnectionState {
    CONNECTING,
    CONNECTED,
    PAUSED,
    RECONNECTING,
    DISCONNECTED
}

data class LiveMarketTrade(
    val signature: String,
    val mint: String,
    val traderPublicKey: String,
    val isBuy: Boolean,
    val tokenAmount: Double,
    val solAmount: Double,
    val marketCapSol: Double,
    val vSolInBondingCurve: Double,
    val vTokensInBondingCurve: Double,
    val priceSol: Double,
    val timestampMillis: Long
)

data class OhlcvCandle(
    val timestampSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volumeSol: Double
)

data class CategoryFilterState(
    val searchQuery: String = "",
    val minMcapUsd: Double? = null,
    val maxMcapUsd: Double? = null,
    val minVolumeSol: Double? = null
)

data class RiskMomentumMetrics(
    val buyVolume1mSol: Double = 0.0,
    val sellVolume1mSol: Double = 0.0,
    val buyCount1m: Int = 0,
    val sellCount1m: Int = 0,
    val buyVolume5mSol: Double = 0.0,
    val sellVolume5mSol: Double = 0.0,
    val buyCount5m: Int = 0,
    val sellCount5m: Int = 0,
    val devWalletActivity: String = "Brak ruchu Deva w ostatnich transakcjach",
    val devSoldDetected: Boolean = false,
    val sniperCount15s: Int = 0,
    val sniperSol15s: Double = 0.0
)

data class TradeQuote(
    val isBuy: Boolean,
    val solInputOrOutput: Double,
    val tokenOutputOrInput: Double,
    val protocolFeeSol: Double,
    val priorityFeeSol: Double,
    val totalFeeSol: Double,
    val executionPriceSol: Double,
    val spotPriceSol: Double,
    val priceImpactPercent: Double,
    val isHighImpactWarning: Boolean,
    val newVSol: Double,
    val newVTokens: Double
)
