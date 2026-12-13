package com.example.domain.model

enum class AppTab {
    TRENCHES,
    DATABASE,
    CALLOUTS,
    ANALYZER,
    LEADERBOARDS,
    PORTFOLIO,
    PROFILE,
    ADMIN
}

enum class TradingSimulatorMode(
    val key: String,
    val title: String,
    val subtitle: String,
    val isAvailable: Boolean
) {
    MEMECOIN_PUMPFUN(
        key = "MEMECOIN_PUMPFUN",
        title = "Memecoin Trading",
        subtitle = "pumpfun based",
        isAvailable = true
    ),
    NORMAL_TRADING(
        key = "NORMAL_TRADING",
        title = "Normal Trading",
        subtitle = "Spot / Futures / Classic Markets",
        isAvailable = false
    )
}

enum class DisplayCurrency(val key: String, val label: String, val shortBadge: String) {
    SOL("SOL", "SOL", "SOL"),
    USD("USD", "USD ($)", "$");

    companion object {
        fun fromKey(key: String?): DisplayCurrency =
            if (key.equals("USD", ignoreCase = true)) USD else SOL
    }
}

enum class AccountRole(val key: String, val label: String) {
    ADMIN("ADMIN", "Administrator"),
    USER("USER", "Trader");

    companion object {
        fun fromKey(key: String?): AccountRole =
            if (key.equals("ADMIN", ignoreCase = true)) ADMIN else USER
    }
}

enum class SwapAssetKind {
    SOL,
    USDC,
    TOKEN
}

data class SwapAssetOption(
    val id: String, // "SOL", "USDC", or token mint
    val symbol: String,
    val name: String,
    val kind: SwapAssetKind,
    val balance: Double,
    val priceUsd: Double,
    val imageUri: String = ""
)

data class SwapQuotePreview(
    val inputAmount: Double,
    val outputAmount: Double,
    val rateLabel: String,
    val feeUsd: Double,
    val inputValueUsd: Double,
    val outputValueUsd: Double
)

enum class TrenchesCategory(val key: String, val label: String) {
    NEW_PAIRS("NEW_PAIRS", "New Pairs"),
    ALMOST_BONDED("ALMOST_BONDED", "Final Stretch"),
    MIGRATED("MIGRATED", "Migrated")
}

enum class LaunchpadFilter(
    val key: String,
    val label: String,
    val shortTag: String
) {
    ALL("ALL", "All Launchpads", "ALL"),
    PUMP_FUN("pump.fun", "Pump.fun", "PUMP"),
    LETSBONK("letsbonk", "LetsBonk", "BONK"),
    LAUNCHLAB("launchlab", "LaunchLab", "LAB"),
    METEORA_DBC("meteora_dbc", "Meteora DBC", "DBC"),
    MOONSHOT("moonshot", "Moonshot", "MOON"),
    BELIEVE("believe", "Believe", "BLV"),
    BOOP("boop", "Boop / Other", "BOOP"),
    DEX("dex", "Raydium / DEX", "DEX");

    companion object {
        fun fromKey(key: String): LaunchpadFilter {
            val normalized = key.lowercase().trim()
            return entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) } ?: DEX
        }

        fun normalizeRaw(rawLaunchpad: String, mint: String = "", dexId: String = ""): String {
            val lp = rawLaunchpad.lowercase().trim()
            val dex = dexId.lowercase().trim()
            return when {
                lp.contains("pump") || dex.contains("pump") -> PUMP_FUN.key
                lp.contains("bonk") || mint.endsWith("bonk", ignoreCase = true) -> LETSBONK.key
                lp.contains("launchlab") || dex.contains("launchlab") -> LAUNCHLAB.key
                lp.contains("met-dbc") || lp.contains("dbc") || lp.contains("meteora") || dex.contains("meteora") -> METEORA_DBC.key
                lp.contains("moonshot") || lp.contains("moonit") || dex.contains("moonshot") -> MOONSHOT.key
                lp.contains("believe") -> BELIEVE.key
                lp.contains("boop") || lp.contains("stonk") || lp.contains("metadao") || lp.contains("ember") || lp.contains("jup-studio") -> BOOP.key
                mint.endsWith("pump") -> PUMP_FUN.key
                else -> DEX.key
            }
        }
    }
}

enum class TrenchesSortMode(val key: String, val label: String) {
    DEFAULT("DEFAULT", "Default"),
    NEWEST("NEWEST", "Newest"),
    MCAP("MCAP", "Market Cap"),
    VOLUME("VOLUME", "Volume"),
    CURVE("CURVE", "Curve %"),
    HOLDERS("HOLDERS", "Holders"),
    ACTIVE("ACTIVE", "Most Active"),
    ORGANIC("ORGANIC", "Organic")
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
    val selectedLaunchpads: Set<String> = emptySet(), // empty = ALL launchpads
    val searchQuery: String = "",
    val excludeKeywords: String = "",
    val minMcapUsd: Double? = null,
    val maxMcapUsd: Double? = null,
    val minVolumeSol: Double? = null,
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
    val sortMode: TrenchesSortMode = TrenchesSortMode.DEFAULT
) {
    fun activeFilterCount(): Int {
        var count = 0
        if (selectedLaunchpads.isNotEmpty()) count++
        if (searchQuery.isNotBlank()) count++
        if (excludeKeywords.isNotBlank()) count++
        if (minMcapUsd != null || maxMcapUsd != null) count++
        if (minVolumeSol != null || maxVolumeSol != null) count++
        if (minLiquidityUsd != null) count++
        if (minHolders != null) count++
        if (maxTopHoldersPct != null) count++
        if (minCurvePct != null || maxCurvePct != null) count++
        if (maxAgeMinutes != null) count++
        if (minTxns != null) count++
        if (requireTwitter) count++
        if (requireWebsite) count++
        if (requireTelegram) count++
        if (requireAnySocial) count++
        if (requireSafeAudit) count++
        if (sortMode != TrenchesSortMode.DEFAULT) count++
        return count
    }
}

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
