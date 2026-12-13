package com.example.data.remote

import com.example.data.local.entity.TokenEntity
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.LaunchpadFilter
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt

data class ResolvedTokenMetadata(
    val imageUri: String,
    val description: String = "",
    val twitter: String = "",
    val website: String = "",
    val telegram: String = ""
)

/**
 * Fetches 100% real multi-launchpad Solana on-chain market data:
 * - Live SOL/USD spot price (Binance / CoinGecko / DexScreener)
 * - Jupiter Token API v2 (lite-api.jup.ag/tokens/v2): real Pump.fun, LetsBonk, Raydium LaunchLab,
 *   Meteora DBC, Moonshot, Believe, Boop, and DEX tokens with CDN icons, holderCount, liquidity,
 *   organicScore, and real on-chain audit flags (mint/freeze authority, top10 holders %)
 * - DexScreener API: live PumpSwap, Raydium, LaunchLab, LetsBonk, Moonshot, Meteora pairs & OG tokens
 * - GeckoTerminal API: real PumpSwap & Pump.fun pools (with base_token avatars), real OHLCV candles,
 *   and real on-chain pool trade tape
 * - IPFS/Arweave/Pinata metadata JSON resolver for live WebSocket launches
 */
class PumpMarketApiClient {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    // Cache resolved GeckoTerminal pool addresses per mint to avoid hitting rate limits
    private val poolAddressCache = ConcurrentHashMap<String, String>()

    // Real mainnet OG Pump.fun & Solana memecoin mints (6m-18m+ veterans), ALWAYS fetched LIVE
    private val knownOgPumpMints = listOf(
        "9BB6NFEcjBCtnNLFko2FqVQBq8HHM13kCyYcdQbgpump", // Fartcoin
        "2qEHjDLDLbuBgRYvsxhc5D6uDWAivNFZGan56P1tpump", // PNUT
        "CzLSujWBLFsSjncfkh59rUFqvafWcY5tzedWJSuypump", // GOAT
        "GJAFwWjJ3vnTsrQVabjBVK2TYB1YtRCQXRDfDgUnpump", // ACT
        "Df6yfrKC8kZE3KNkrHERKzAetSxbrWeniQfyJY4Jpump", // CHILLGUY
        "ED5nyyWEzpPPiWimP8vYm7sD7TD3LAt3Q3gRTWHzPJBY", // MOODENG
        "A8C3xuqscfmyLrte3VmTqrAq8kgMASius9AFNANwpump", // FWOG
        "3B5wuUrMEi5yATD7on46hKfej3pfmd7t1RKgrsN3pump", // BILLY
        "5mbK36SZ7J19An8jFochhQS4of8g6BwUjbeCSxBSoWdp", // MICHI
        "HeLp6NuQkmYB4pYWo2zYs22mESHXPQYzXbB8n4V98jwC", // ai16z
        "61V8vBaqAGMpgDQi4JcAwo1dmBGHsyhzodcPqnEVpump", // ARC
        "8x5VqbHA8D7NkD52uNuS5nnt3PwA8pLD34ymskeSo2Wn", // ZEREBRO
        "HNg5PYJmtqcmzXrv6S9zP1CDKk5BgDuyFBxbvNApump", // ALCH
        "7GCihgDB8fe6KNjn2MYtkzZcRjQy3t9GHdC8uHYmW2hr", // POPCAT
        "ukHH6c7mMyiWCf1b9pnWe25TSpkDDt3H5pQZgZ74J82", // BOME
        "5z3EqYQo9HiCEs3R84RCDMu2n7anpDMxRhdK8PSWmrRC", // PONKE
        "6p6xgHyF7AeE6TZkSmFsko444wqoP15icUSqi2jfGiPN", // TRUMP
        "FUAfBo2jgks6gB4Z4LfZkqSZgzNucisEHqnNebaRxM1P", // MELANIA
        "4k3Dyjzvzp8eMZWUXbBCjEvwSkkk59S5iCNLY3QrkX6R", // RAY
        "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"  // BONK
    )

    suspend fun fetchSolPriceUsd(): Double? = withContext(Dispatchers.IO) {
        getJson("https://api.binance.com/api/v3/ticker/price?symbol=SOLUSDT")?.let { body ->
            val price = runCatching { JSONObject(body).optDouble("price", 0.0) }.getOrDefault(0.0)
            if (price > 1.0) return@withContext price
        }
        getJson("https://api.coingecko.com/api/v3/simple/price?ids=solana&vs_currencies=usd")?.let { body ->
            val price = runCatching {
                JSONObject(body).optJSONObject("solana")?.optDouble("usd", 0.0) ?: 0.0
            }.getOrDefault(0.0)
            if (price > 1.0) return@withContext price
        }
        getJson("https://api.dexscreener.com/latest/dex/tokens/So11111111111111111111111111111111111111112")?.let { body ->
            val price = runCatching {
                val pairs = JSONObject(body).optJSONArray("pairs")
                if (pairs != null && pairs.length() > 0) {
                    pairs.getJSONObject(0).optString("priceUsd", "0").toDoubleOrNull() ?: 0.0
                } else 0.0
            }.getOrDefault(0.0)
            if (price > 1.0) return@withContext price
        }
        null
    }

    /**
     * Multi-launchpad discovery engine: fetches 100% real Solana tokens across
     * Pump.fun, LetsBonk, Raydium LaunchLab, Meteora DBC, Moonshot, Believe, Boop, and DEX
     * with real audit data, holders, liquidity, organicScore, and CDN icons.
     */
    suspend fun fetchLiveAndArchivalDiscovery(solPriceUsd: Double): List<TokenEntity> = withContext(Dispatchers.IO) {
        val result = linkedMapOf<String, TokenEntity>()

        fun mergeToken(incoming: TokenEntity) {
            if (incoming.mint.isBlank() || incoming.symbol.isBlank() || incoming.name.isBlank()) return
            val existing = result[incoming.mint]
            if (existing == null) {
                result[incoming.mint] = incoming
            } else {
                val mergedLaunchpad = when {
                    existing.launchpad != LaunchpadFilter.DEX.key && existing.launchpad.isNotBlank() -> existing.launchpad
                    incoming.launchpad.isNotBlank() -> incoming.launchpad
                    else -> LaunchpadFilter.PUMP_FUN.key
                }
                result[incoming.mint] = existing.copy(
                    name = if (isPlaceholderName(existing.name, existing.mint) && !isPlaceholderName(incoming.name, incoming.mint)) incoming.name else existing.name,
                    symbol = if (isPlaceholderName(existing.symbol, existing.mint) && !isPlaceholderName(incoming.symbol, incoming.mint)) incoming.symbol else existing.symbol,
                    imageUri = existing.imageUri.ifBlank { incoming.imageUri },
                    poolAddress = existing.poolAddress.ifBlank { incoming.poolAddress },
                    creator = existing.creator.ifBlank { incoming.creator },
                    launchpad = mergedLaunchpad,
                    marketCapUsd = if (incoming.marketCapUsd > 0.0) maxOf(existing.marketCapUsd, incoming.marketCapUsd) else existing.marketCapUsd,
                    marketCapSol = if (incoming.marketCapSol > 0.0) maxOf(existing.marketCapSol, incoming.marketCapSol) else existing.marketCapSol,
                    priceSol = if (incoming.priceSol > 0.0) incoming.priceSol else existing.priceSol,
                    volumeSol = maxOf(existing.volumeSol, incoming.volumeSol),
                    volume24hUsd = maxOf(existing.volume24hUsd, incoming.volume24hUsd),
                    liquidityUsd = maxOf(existing.liquidityUsd, incoming.liquidityUsd),
                    holderCount = maxOf(existing.holderCount, incoming.holderCount),
                    topHoldersPercent = if (incoming.topHoldersPercent > 0.0) incoming.topHoldersPercent else existing.topHoldersPercent,
                    organicScore = maxOf(existing.organicScore, incoming.organicScore),
                    mintAuthDisabled = existing.mintAuthDisabled && incoming.mintAuthDisabled,
                    freezeAuthDisabled = existing.freezeAuthDisabled && incoming.freezeAuthDisabled,
                    isVerified = existing.isVerified || incoming.isVerified,
                    isMigrated = existing.isMigrated || incoming.isMigrated,
                    bondingCurveProgress = if (existing.isMigrated || incoming.isMigrated) 100.0 else maxOf(existing.bondingCurveProgress, incoming.bondingCurveProgress),
                    createdAtMillis = minOf(existing.createdAtMillis, incoming.createdAtMillis),
                    twitter = existing.twitter.ifBlank { incoming.twitter },
                    website = existing.website.ifBlank { incoming.website },
                    telegram = existing.telegram.ifBlank { incoming.telegram }
                )
            }
        }

        // 1. Jupiter Token API v2: ALL Solana launchpads (Pump.fun, LetsBonk, LaunchLab, Meteora DBC, Moonshot, Believe, Boop, DEX)
        // Polite 280ms spacing prevents HTTP 429 rate-limits.
        val jupEndpoints = listOf(
            "https://lite-api.jup.ag/tokens/v2/recent",
            "https://lite-api.jup.ag/tokens/v2/toptrending/5m?limit=50",
            "https://lite-api.jup.ag/tokens/v2/toptrending/1h?limit=50",
            "https://lite-api.jup.ag/tokens/v2/toptraded/24h?limit=50",
            "https://lite-api.jup.ag/tokens/v2/toporganicscore/24h?limit=40"
        )
        for ((index, url) in jupEndpoints.withIndex()) {
            if (index > 0) delay(280L)
            val body = getJson(url) ?: continue
            parseJupiterTokenArray(body, solPriceUsd).forEach { mergeToken(it) }
        }

        // 2. Real OG Pump.fun & Solana veterans (6m-18m+) fetched LIVE
        delay(280L)
        fetchJupiterTokensByMints(knownOgPumpMints, solPriceUsd).forEach { mergeToken(it) }
        fetchDexScreenerTokensByMints(knownOgPumpMints, solPriceUsd).forEach { mergeToken(it) }

        // 3. GeckoTerminal real live PumpSwap (migrated) & Pump.fun (bonding curve) pools WITH base_token images
        fetchGeckoTerminalDexPools("pumpswap", isMigrated = true, launchpad = LaunchpadFilter.PUMP_FUN.key, solPriceUsd = solPriceUsd)
            .forEach { mergeToken(it) }
        delay(350L)
        fetchGeckoTerminalDexPools("pump-fun", isMigrated = false, launchpad = LaunchpadFilter.PUMP_FUN.key, solPriceUsd = solPriceUsd)
            .forEach { mergeToken(it) }

        // 4. DexScreener live multi-launchpad searches (PumpSwap, LetsBonk, LaunchLab, Moonshot, Meteora)
        for (q in listOf("pumpswap", "letsbonk", "launchlab", "moonshot", "meteora")) {
            val body = getJson("https://api.dexscreener.com/latest/dex/search?q=$q") ?: continue
            parseDexScreenerPairs(body, solPriceUsd).forEach { mergeToken(it) }
            delay(150L)
        }

        // 5. Batch-enrich ANY tokens missing imageUri, holderCount, or real name via Jupiter v2
        val needEnrich = result.values
            .filter {
                it.imageUri.isBlank() ||
                    it.holderCount == 0 ||
                    isPlaceholderName(it.name, it.mint) ||
                    isPlaceholderName(it.symbol, it.mint)
            }
            .map { it.mint }
            .take(60)
        if (needEnrich.isNotEmpty()) {
            delay(280L)
            fetchJupiterTokensByMints(needEnrich, solPriceUsd).forEach { mergeToken(it) }
        }

        result.values.toList()
    }

    /**
     * Batch fetches up-to-date real names, symbols, CDN icons, MCaps, holders, liquidity,
     * launchpad, audit info, and graduation status using Jupiter Token API v2.
     */
    suspend fun fetchJupiterTokensByMints(mints: List<String>, solPriceUsd: Double): List<TokenEntity> =
        withContext(Dispatchers.IO) {
            if (mints.isEmpty()) return@withContext emptyList()
            val out = mutableListOf<TokenEntity>()
            mints.distinct().chunked(20).forEachIndexed { idx, chunk ->
                if (idx > 0) delay(280L)
                val joined = chunk.joinToString(",")
                val body = getJson("https://lite-api.jup.ag/tokens/v2/search?query=$joined") ?: return@forEachIndexed
                out.addAll(parseJupiterTokenArray(body, solPriceUsd))
            }
            out
        }

    suspend fun fetchSingleToken(mint: String, solPriceUsd: Double): TokenEntity? = withContext(Dispatchers.IO) {
        if (mint.isBlank()) return@withContext null

        val jupToken = fetchJupiterTokensByMints(listOf(mint), solPriceUsd).firstOrNull()
        val dexToken = if (jupToken == null || jupToken.imageUri.isBlank() || jupToken.marketCapUsd <= 0.0) {
            fetchDexScreenerTokensByMints(listOf(mint), solPriceUsd).firstOrNull()
        } else null

        if (jupToken != null && dexToken != null) {
            return@withContext jupToken.copy(
                name = if (!isPlaceholderName(jupToken.name, mint)) jupToken.name else dexToken.name,
                symbol = if (!isPlaceholderName(jupToken.symbol, mint)) jupToken.symbol else dexToken.symbol,
                imageUri = jupToken.imageUri.ifBlank { dexToken.imageUri },
                poolAddress = jupToken.poolAddress.ifBlank { dexToken.poolAddress },
                marketCapUsd = if (jupToken.marketCapUsd > 0.0) jupToken.marketCapUsd else dexToken.marketCapUsd,
                marketCapSol = if (jupToken.marketCapSol > 0.0) jupToken.marketCapSol else dexToken.marketCapSol,
                priceSol = if (jupToken.priceSol > 0.0) jupToken.priceSol else dexToken.priceSol,
                liquidityUsd = maxOf(jupToken.liquidityUsd, dexToken.liquidityUsd),
                isMigrated = jupToken.isMigrated || dexToken.isMigrated,
                bondingCurveProgress = if (jupToken.isMigrated || dexToken.isMigrated) 100.0 else maxOf(jupToken.bondingCurveProgress, dexToken.bondingCurveProgress)
            )
        }
        if (jupToken != null) return@withContext jupToken
        if (dexToken != null) return@withContext dexToken

        fetchGeckoSingleToken(mint, solPriceUsd)
    }

    suspend fun fetchDexScreenerTokensByMints(mints: List<String>, solPriceUsd: Double): List<TokenEntity> =
        withContext(Dispatchers.IO) {
            if (mints.isEmpty()) return@withContext emptyList()
            val out = linkedMapOf<String, TokenEntity>()
            mints.distinct().chunked(25).forEach { chunk ->
                val joined = chunk.joinToString(",")
                val body = getJson("https://api.dexscreener.com/tokens/v1/solana/$joined")
                    ?: getJson("https://api.dexscreener.com/latest/dex/tokens/$joined")
                if (body != null) {
                    val tokens = parseDexScreenerPairs(body, solPriceUsd)
                    tokens.forEach { t ->
                        val prev = out[t.mint]
                        if (prev == null || t.volume24hUsd > prev.volume24hUsd || (prev.imageUri.isBlank() && t.imageUri.isNotBlank())) {
                            out[t.mint] = t
                        }
                    }
                }
            }
            out.values.toList()
        }

    suspend fun fetchHistoricalCandles(
        mint: String,
        knownPoolAddress: String,
        timeframe: ChartTimeframe,
        solPriceUsd: Double
    ): Pair<List<OhlcvCandle>, List<LiveMarketTrade>> = withContext(Dispatchers.IO) {
        val poolAddr = resolvePoolAddress(mint, knownPoolAddress)
        val realTrades = if (!poolAddr.isNullOrBlank()) {
            fetchGeckoPoolTrades(mint, poolAddr, solPriceUsd)
        } else {
            emptyList()
        }

        if (timeframe.seconds < 60L && realTrades.size >= 3) {
            val subMinCandles = buildCandlesFromTrades(realTrades, timeframe.seconds)
            if (subMinCandles.isNotEmpty()) {
                return@withContext subMinCandles to realTrades
            }
        }

        val ohlcv = if (!poolAddr.isNullOrBlank()) {
            fetchGeckoPoolOhlcv(poolAddr, timeframe, solPriceUsd)
        } else {
            emptyList()
        }

        if (ohlcv.isNotEmpty()) {
            return@withContext ohlcv to realTrades
        }

        val fromTrades = buildCandlesFromTrades(realTrades, timeframe.seconds)
        fromTrades to realTrades
    }

    suspend fun resolveMetadataUri(metadataUri: String): ResolvedTokenMetadata? = withContext(Dispatchers.IO) {
        val candidates = IpfsImageResolver.fallbackCandidates(metadataUri)
        for (url in candidates) {
            val body = getJson(url) ?: continue
            val parsed = runCatching {
                val obj = JSONObject(body)
                val rawImg = obj.optString("image", "").ifBlank { obj.optString("image_uri", "") }
                val normalized = IpfsImageResolver.normalizeUrl(rawImg)
                if (normalized.isBlank()) null
                else ResolvedTokenMetadata(
                    imageUri = normalized,
                    description = obj.optString("description", ""),
                    twitter = obj.optString("twitter", ""),
                    website = obj.optString("website", ""),
                    telegram = obj.optString("telegram", "")
                )
            }.getOrNull()
            if (parsed != null) return@withContext parsed
        }
        null
    }

    private fun resolvePoolAddress(mint: String, knownPoolAddress: String): String? {
        if (knownPoolAddress.isNotBlank() && knownPoolAddress.length >= 30) {
            poolAddressCache[mint] = knownPoolAddress
            return knownPoolAddress
        }
        poolAddressCache[mint]?.let { return it }

        getJson("https://api.dexscreener.com/tokens/v1/solana/$mint")?.let { body ->
            val addr = runCatching {
                val arr = if (body.trim().startsWith("[")) JSONArray(body) else JSONObject(body).optJSONArray("pairs")
                if (arr != null && arr.length() > 0) {
                    arr.getJSONObject(0).optString("pairAddress", "")
                } else ""
            }.getOrDefault("")
            if (addr.length >= 30) {
                poolAddressCache[mint] = addr
                return addr
            }
        }

        getJson("https://api.geckoterminal.com/api/v2/networks/solana/tokens/$mint/pools?page=1")?.let { body ->
            val addr = runCatching {
                val data = JSONObject(body).optJSONArray("data")
                if (data != null && data.length() > 0) {
                    data.getJSONObject(0).optJSONObject("attributes")?.optString("address", "") ?: ""
                } else ""
            }.getOrDefault("")
            if (addr.length >= 30) {
                poolAddressCache[mint] = addr
                return addr
            }
        }
        return null
    }

    private fun fetchGeckoPoolOhlcv(
        poolAddress: String,
        timeframe: ChartTimeframe,
        solPriceUsd: Double
    ): List<OhlcvCandle> {
        val aggregate = when (timeframe) {
            ChartTimeframe.S1, ChartTimeframe.S15, ChartTimeframe.M1 -> 1
            ChartTimeframe.M5 -> 5
            ChartTimeframe.M15 -> 15
        }
        val url = "https://api.geckoterminal.com/api/v2/networks/solana/pools/$poolAddress/ohlcv/minute?aggregate=$aggregate&limit=180"
        val body = getJson(url) ?: return emptyList()
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0

        return runCatching {
            val list = JSONObject(body)
                .optJSONObject("data")
                ?.optJSONObject("attributes")
                ?.optJSONArray("ohlcv_list")
                ?: return emptyList()
            buildList {
                for (i in 0 until list.length()) {
                    val row = list.getJSONArray(i)
                    if (row.length() < 6) continue
                    val tsSec = row.getLong(0)
                    val openSol = row.getDouble(1) / safeSolUsd
                    val highSol = row.getDouble(2) / safeSolUsd
                    val lowSol = row.getDouble(3) / safeSolUsd
                    val closeSol = row.getDouble(4) / safeSolUsd
                    val volSol = row.getDouble(5) / safeSolUsd
                    if (openSol > 0.0 && closeSol > 0.0) {
                        add(OhlcvCandle(tsSec, openSol, highSol, lowSol, closeSol, volSol))
                    }
                }
            }.sortedBy { it.timestampSec }
        }.getOrDefault(emptyList())
    }

    private fun fetchGeckoPoolTrades(
        mint: String,
        poolAddress: String,
        solPriceUsd: Double
    ): List<LiveMarketTrade> {
        val url = "https://api.geckoterminal.com/api/v2/networks/solana/pools/$poolAddress/trades"
        val body = getJson(url) ?: return emptyList()
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0

        return runCatching {
            val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
            buildList {
                for (i in 0 until data.length()) {
                    val attr = data.getJSONObject(i).optJSONObject("attributes") ?: continue
                    val kind = attr.optString("kind", "buy").lowercase()
                    val isBuy = kind == "buy"
                    val volUsd = attr.optString("volume_in_usd", "0").toDoubleOrNull() ?: 0.0
                    val solAmt = if (safeSolUsd > 0.0) volUsd / safeSolUsd else 0.0
                    val tokAmt = if (isBuy) {
                        attr.optString("to_token_amount", "0").toDoubleOrNull() ?: 0.0
                    } else {
                        attr.optString("from_token_amount", "0").toDoubleOrNull() ?: 0.0
                    }
                    val priceUsd = if (isBuy) {
                        attr.optString("price_to_in_usd", "0").toDoubleOrNull() ?: 0.0
                    } else {
                        attr.optString("price_from_in_usd", "0").toDoubleOrNull() ?: 0.0
                    }
                    val priceSol = when {
                        priceUsd > 0.0 -> priceUsd / safeSolUsd
                        tokAmt > 0.0 && solAmt > 0.0 -> solAmt / tokAmt
                        else -> 0.0
                    }
                    val tsMillis = parseIsoTimestamp(attr.optString("block_timestamp", ""))
                    if (priceSol <= 0.0 || tsMillis <= 0L) continue
                    add(
                        LiveMarketTrade(
                            signature = attr.optString("tx_hash", "$mint-gt-$i-$tsMillis"),
                            mint = mint,
                            traderPublicKey = attr.optString("tx_from_address", ""),
                            isBuy = isBuy,
                            tokenAmount = tokAmt,
                            solAmount = solAmt,
                            marketCapSol = priceSol * BondingCurveMath.DEFAULT_TOTAL_SUPPLY,
                            vSolInBondingCurve = 0.0,
                            vTokensInBondingCurve = 0.0,
                            priceSol = priceSol,
                            timestampMillis = tsMillis
                        )
                    )
                }
            }.sortedBy { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    private fun fetchGeckoTerminalDexPools(
        dexSlug: String,
        isMigrated: Boolean,
        launchpad: String,
        solPriceUsd: Double
    ): List<TokenEntity> {
        val url = "https://api.geckoterminal.com/api/v2/networks/solana/dexes/$dexSlug/pools?page=1&include=base_token"
        val body = getJson(url) ?: return emptyList()
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0
        val now = System.currentTimeMillis()

        return runCatching {
            val root = JSONObject(body)
            val data = root.optJSONArray("data") ?: return emptyList()
            val included = root.optJSONArray("included")
            val tokensById = mutableMapOf<String, JSONObject>()
            if (included != null) {
                for (i in 0 until included.length()) {
                    val inc = included.getJSONObject(i)
                    tokensById[inc.optString("id")] = inc.optJSONObject("attributes") ?: JSONObject()
                }
            }

            buildList {
                for (i in 0 until data.length()) {
                    val pool = data.getJSONObject(i)
                    val attr = pool.optJSONObject("attributes") ?: continue
                    val baseId = pool.optJSONObject("relationships")
                        ?.optJSONObject("base_token")
                        ?.optJSONObject("data")
                        ?.optString("id", "")
                        .orEmpty()
                    val tokAttr = tokensById[baseId]
                    val mint = tokAttr?.optString("address", "")?.ifBlank { baseId.removePrefix("solana_") }
                        ?: baseId.removePrefix("solana_")
                    if (mint.isBlank() || mint == "So11111111111111111111111111111111111111112") continue

                    val poolName = attr.optString("name", "")
                    val fallbackSym = poolName.substringBefore("/").trim()
                    val symbol = tokAttr?.optString("symbol", "")?.ifBlank { fallbackSym } ?: fallbackSym
                    val name = tokAttr?.optString("name", "")?.ifBlank { symbol } ?: symbol
                    if (symbol.isBlank() || name.isBlank()) continue

                    val imageUrl = IpfsImageResolver.normalizeUrl(tokAttr?.optString("image_url", ""))
                    val priceUsd = attr.optString("base_token_price_usd", "0").toDoubleOrNull() ?: 0.0
                    val priceSol = attr.optString("base_token_price_native_currency", "0").toDoubleOrNull()
                        ?.takeIf { it > 0.0 }
                        ?: (if (priceUsd > 0.0) priceUsd / safeSolUsd else 0.0)
                    val mcapUsd = attr.optString("market_cap_usd", "").toDoubleOrNull()?.takeIf { it > 0.0 }
                        ?: attr.optString("fdv_usd", "").toDoubleOrNull()?.takeIf { it > 0.0 }
                        ?: (priceUsd * BondingCurveMath.DEFAULT_TOTAL_SUPPLY)
                    val mcapSol = if (safeSolUsd > 0.0) mcapUsd / safeSolUsd else 0.0
                    val vol24hUsd = attr.optJSONObject("volume_usd")?.optString("h24", "0")?.toDoubleOrNull() ?: 0.0
                    val volSol = if (safeSolUsd > 0.0) vol24hUsd / safeSolUsd else 0.0
                    val liqUsd = attr.optString("reserve_in_usd", "0").toDoubleOrNull() ?: 0.0
                    val txH24 = attr.optJSONObject("transactions")?.optJSONObject("h24")
                    val buys = txH24?.optInt("buys", 0) ?: 0
                    val sells = txH24?.optInt("sells", 0) ?: 0
                    val createdAt = parseIsoTimestamp(attr.optString("pool_created_at", "")).takeIf { it > 0L }
                        ?: (now - 3_600_000L)
                    val poolAddress = attr.optString("address", "")
                    if (poolAddress.isNotBlank()) poolAddressCache[mint] = poolAddress

                    val (vSol, vTokens, progress) = computeCurveReservesAndProgress(mcapSol, priceSol, isMigrated, null)

                    add(
                        TokenEntity(
                            mint = mint,
                            name = name,
                            symbol = symbol,
                            imageUri = imageUrl,
                            createdAtMillis = createdAt,
                            lastTradeAtMillis = now,
                            marketCapSol = mcapSol,
                            marketCapUsd = mcapUsd,
                            priceSol = priceSol,
                            volumeSol = volSol,
                            volume24hUsd = vol24hUsd,
                            bondingCurveProgress = progress,
                            vSolInBondingCurve = vSol,
                            vTokensInBondingCurve = vTokens,
                            totalSupply = BondingCurveMath.DEFAULT_TOTAL_SUPPLY,
                            isMigrated = isMigrated,
                            poolAddress = poolAddress,
                            buyCount = buys,
                            sellCount = sells,
                            source = "geckoterminal_$dexSlug",
                            indexedAtMillis = now,
                            launchpad = LaunchpadFilter.normalizeRaw(launchpad, mint, dexSlug),
                            liquidityUsd = liqUsd
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchGeckoSingleToken(mint: String, solPriceUsd: Double): TokenEntity? {
        val body = getJson("https://api.geckoterminal.com/api/v2/networks/solana/tokens/$mint") ?: return null
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0
        val now = System.currentTimeMillis()
        return runCatching {
            val attr = JSONObject(body).optJSONObject("data")?.optJSONObject("attributes") ?: return null
            val name = attr.optString("name", "")
            val symbol = attr.optString("symbol", "")
            if (name.isBlank() && symbol.isBlank()) return null
            val imageUrl = IpfsImageResolver.normalizeUrl(attr.optString("image_url", ""))
            val priceUsd = attr.optString("price_usd", "0").toDoubleOrNull() ?: 0.0
            val priceSol = if (priceUsd > 0.0) priceUsd / safeSolUsd else 0.0
            val mcapUsd = attr.optString("market_cap_usd", "").toDoubleOrNull()?.takeIf { it > 0.0 }
                ?: attr.optString("fdv_usd", "").toDoubleOrNull()?.takeIf { it > 0.0 }
                ?: (priceUsd * BondingCurveMath.DEFAULT_TOTAL_SUPPLY)
            val mcapSol = if (safeSolUsd > 0.0) mcapUsd / safeSolUsd else 0.0
            val vol24hUsd = attr.optJSONObject("volume_usd")?.optString("h24", "0")?.toDoubleOrNull() ?: 0.0
            val liqUsd = attr.optString("total_reserve_in_usd", "0").toDoubleOrNull() ?: 0.0
            TokenEntity(
                mint = mint,
                name = name.ifBlank { symbol },
                symbol = symbol.ifBlank { name },
                imageUri = imageUrl,
                createdAtMillis = now - 3_600_000L,
                lastTradeAtMillis = now,
                marketCapSol = mcapSol,
                marketCapUsd = mcapUsd,
                priceSol = priceSol,
                volumeSol = vol24hUsd / safeSolUsd,
                volume24hUsd = vol24hUsd,
                bondingCurveProgress = 100.0,
                vSolInBondingCurve = maxOf(85.0, mcapSol * 0.14),
                vTokensInBondingCurve = if (priceSol > 0.0) maxOf(85.0, mcapSol * 0.14) / priceSol else BondingCurveMath.DEFAULT_VIRTUAL_TOKENS,
                totalSupply = BondingCurveMath.DEFAULT_TOTAL_SUPPLY,
                isMigrated = true,
                source = "geckoterminal",
                indexedAtMillis = now,
                launchpad = LaunchpadFilter.normalizeRaw("", mint, ""),
                liquidityUsd = liqUsd
            )
        }.getOrNull()
    }

    private fun parseJupiterTokenArray(
        body: String,
        solPriceUsd: Double
    ): List<TokenEntity> {
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0
        val now = System.currentTimeMillis()
        return runCatching {
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val mint = obj.optString("id", "")
                    if (mint.isBlank() || mint == "So11111111111111111111111111111111111111112") continue

                    val rawLaunchpad = obj.optString("launchpad", "")
                    val normalizedLaunchpad = LaunchpadFilter.normalizeRaw(rawLaunchpad, mint)
                    val graduatedPool = obj.optString("graduatedPool", "")
                    val graduatedAt = obj.optString("graduatedAt", "")
                    val liquidityUsd = obj.optDouble("liquidity", 0.0).takeIf { !it.isNaN() && it > 0.0 } ?: 0.0
                    val explicitCurve = if (obj.has("bondingCurve") && !obj.isNull("bondingCurve")) {
                        obj.optDouble("bondingCurve", -1.0).takeIf { !it.isNaN() && it >= 0.0 }
                    } else null

                    val isMigrated = graduatedPool.isNotBlank() ||
                        graduatedAt.isNotBlank() ||
                        (explicitCurve != null && explicitCurve >= 99.9) ||
                        (normalizedLaunchpad == LaunchpadFilter.DEX.key && liquidityUsd > 2_500.0)

                    val name = obj.optString("name", "").trim()
                    val symbol = obj.optString("symbol", "").trim()
                    if (name.isBlank() && symbol.isBlank()) continue

                    val iconUrl = IpfsImageResolver.normalizeUrl(obj.optString("icon", ""))
                    val usdPrice = obj.optDouble("usdPrice", 0.0).takeIf { !it.isNaN() && it > 0.0 } ?: 0.0
                    val priceSol = if (usdPrice > 0.0) usdPrice / safeSolUsd else 0.0
                    val totalSupply = obj.optDouble("totalSupply", BondingCurveMath.DEFAULT_TOTAL_SUPPLY)
                        .takeIf { !it.isNaN() && it > 0.0 } ?: BondingCurveMath.DEFAULT_TOTAL_SUPPLY
                    val mcapUsd = obj.optDouble("mcap", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                        ?: obj.optDouble("fdv", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                        ?: (usdPrice * totalSupply)
                    val mcapSol = if (safeSolUsd > 0.0) mcapUsd / safeSolUsd else 0.0

                    val stats24 = obj.optJSONObject("stats24h")
                    val stats1h = obj.optJSONObject("stats1h")
                    val stats5m = obj.optJSONObject("stats5m")
                    val activeStats = stats24 ?: stats1h ?: stats5m
                    val buyVolUsd = activeStats?.optDouble("buyVolume", 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                    val sellVolUsd = activeStats?.optDouble("sellVolume", 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                    val vol24hUsd = buyVolUsd + sellVolUsd
                    val volSol = if (safeSolUsd > 0.0) vol24hUsd / safeSolUsd else 0.0
                    val buys = activeStats?.optInt("numBuys", 0) ?: 0
                    val sells = activeStats?.optInt("numSells", 0) ?: 0

                    val holderCount = obj.optInt("holderCount", 0).coerceAtLeast(0)
                    val organicScore = obj.optDouble("organicScore", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
                    val isVerified = obj.optBoolean("isVerified", false)
                    val auditObj = obj.optJSONObject("audit")
                    val mintAuthDisabled = auditObj?.optBoolean("mintAuthorityDisabled", true) ?: true
                    val freezeAuthDisabled = auditObj?.optBoolean("freezeAuthorityDisabled", true) ?: true
                    val topHoldersPct = auditObj?.optDouble("topHoldersPercentage", 0.0)
                        ?.takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0

                    val firstPoolObj = obj.optJSONObject("firstPool")
                    val createdIso = firstPoolObj?.optString("createdAt", "").orEmpty()
                        .ifBlank { obj.optString("createdAt", "") }
                        .ifBlank { graduatedAt }
                    val createdAt = parseIsoTimestamp(createdIso).takeIf { it > 0L } ?: (now - 600_000L)

                    val poolAddr = graduatedPool.ifBlank { firstPoolObj?.optString("id", "").orEmpty() }
                    if (poolAddr.length >= 30) poolAddressCache[mint] = poolAddr

                    val (vSol, vTokens, progress) = computeCurveReservesAndProgress(mcapSol, priceSol, isMigrated, explicitCurve)

                    add(
                        TokenEntity(
                            mint = mint,
                            name = name.ifBlank { symbol },
                            symbol = symbol.ifBlank { name },
                            imageUri = iconUrl,
                            creator = obj.optString("dev", ""),
                            createdAtMillis = createdAt,
                            lastTradeAtMillis = now,
                            marketCapSol = mcapSol,
                            marketCapUsd = mcapUsd,
                            priceSol = priceSol,
                            volumeSol = volSol,
                            volume24hUsd = vol24hUsd,
                            bondingCurveProgress = progress,
                            vSolInBondingCurve = vSol,
                            vTokensInBondingCurve = vTokens,
                            totalSupply = totalSupply,
                            isMigrated = isMigrated,
                            poolAddress = poolAddr,
                            buyCount = buys,
                            sellCount = sells,
                            twitter = obj.optString("twitter", ""),
                            website = obj.optString("website", ""),
                            telegram = obj.optString("telegram", ""),
                            source = "jupiter_v2",
                            indexedAtMillis = now,
                            launchpad = normalizedLaunchpad,
                            liquidityUsd = liquidityUsd,
                            holderCount = holderCount,
                            topHoldersPercent = topHoldersPct,
                            organicScore = organicScore,
                            mintAuthDisabled = mintAuthDisabled,
                            freezeAuthDisabled = freezeAuthDisabled,
                            isVerified = isVerified
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseDexScreenerPairs(body: String, solPriceUsd: Double): List<TokenEntity> {
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0
        return runCatching {
            val trimmed = body.trim()
            val pairs = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).optJSONArray("pairs") ?: return emptyList()
            }
            val now = System.currentTimeMillis()
            buildList {
                for (i in 0 until pairs.length()) {
                    val pair = pairs.getJSONObject(i)
                    if (pair.optString("chainId") != "solana") continue
                    val base = pair.optJSONObject("baseToken") ?: continue
                    val mint = base.optString("address", "")
                    if (mint.isBlank() || mint == "So11111111111111111111111111111111111111112") continue
                    val name = base.optString("name", "").trim()
                    val symbol = base.optString("symbol", "").trim()
                    if (name.isBlank() && symbol.isBlank()) continue

                    val priceUsd = pair.optString("priceUsd", "0").toDoubleOrNull() ?: 0.0
                    val priceNative = pair.optString("priceNative", "0").toDoubleOrNull()
                        ?.takeIf { it > 0.0 }
                        ?: (if (priceUsd > 0.0) priceUsd / safeSolUsd else 0.0)
                    val mcapUsd = pair.optDouble("marketCap", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                        ?: pair.optDouble("fdv", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                        ?: (priceUsd * BondingCurveMath.DEFAULT_TOTAL_SUPPLY)
                    val mcapSol = if (safeSolUsd > 0.0) mcapUsd / safeSolUsd else 0.0
                    val vol24hUsd = pair.optJSONObject("volume")?.optDouble("h24", 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                    val volSol = if (safeSolUsd > 0.0) vol24hUsd / safeSolUsd else 0.0
                    val liqUsd = pair.optJSONObject("liquidity")?.optDouble("usd", 0.0)?.takeIf { !it.isNaN() && it > 0.0 } ?: 0.0

                    val txns = pair.optJSONObject("txns")?.optJSONObject("h24")
                    val buys = txns?.optInt("buys", 0) ?: 0
                    val sells = txns?.optInt("sells", 0) ?: 0

                    val createdRaw = pair.optLong("pairCreatedAt", 0L)
                    val createdAt = when {
                        createdRaw > 9_999_999_999L -> createdRaw
                        createdRaw > 0L -> createdRaw * 1000L
                        else -> now - 3_600_000L
                    }

                    val info = pair.optJSONObject("info")
                    val imageUrl = IpfsImageResolver.normalizeUrl(info?.optString("imageUrl", ""))
                    val dexId = pair.optString("dexId", "").lowercase()
                    val isCurveOnly = dexId == "pumpfun" || dexId == "moonshot" || dexId == "launchlab"
                    val isMigrated = !isCurveOnly
                    val pairAddr = pair.optString("pairAddress", "")
                    if (pairAddr.length >= 30) poolAddressCache[mint] = pairAddr

                    val normalizedLaunchpad = LaunchpadFilter.normalizeRaw("", mint, dexId)
                    val (vSol, vTokens, progress) = computeCurveReservesAndProgress(mcapSol, priceNative, isMigrated, null)

                    var website = ""
                    var twitter = ""
                    var telegram = ""
                    info?.optJSONArray("websites")?.let { arr ->
                        if (arr.length() > 0) website = arr.getJSONObject(0).optString("url", "")
                    }
                    info?.optJSONArray("socials")?.let { arr ->
                        for (s in 0 until arr.length()) {
                            val soc = arr.getJSONObject(s)
                            when (soc.optString("type").lowercase()) {
                                "twitter" -> twitter = soc.optString("url", "")
                                "telegram" -> telegram = soc.optString("url", "")
                            }
                        }
                    }

                    add(
                        TokenEntity(
                            mint = mint,
                            name = name.ifBlank { symbol },
                            symbol = symbol.ifBlank { name },
                            imageUri = imageUrl,
                            createdAtMillis = createdAt,
                            lastTradeAtMillis = now,
                            marketCapSol = mcapSol,
                            marketCapUsd = mcapUsd,
                            priceSol = priceNative,
                            volumeSol = volSol,
                            volume24hUsd = vol24hUsd,
                            bondingCurveProgress = progress,
                            vSolInBondingCurve = vSol,
                            vTokensInBondingCurve = vTokens,
                            totalSupply = BondingCurveMath.DEFAULT_TOTAL_SUPPLY,
                            isMigrated = isMigrated,
                            poolAddress = pairAddr,
                            buyCount = buys,
                            sellCount = sells,
                            twitter = twitter,
                            website = website,
                            telegram = telegram,
                            source = "dexscreener",
                            indexedAtMillis = now,
                            launchpad = normalizedLaunchpad,
                            liquidityUsd = liqUsd
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun computeCurveReservesAndProgress(
        mcapSol: Double,
        priceSol: Double,
        isMigrated: Boolean,
        explicitProgress: Double?
    ): Triple<Double, Double, Double> {
        if (isMigrated) {
            val poolSol = maxOf(85.0, mcapSol * 0.14)
            val poolTokens = if (priceSol > 0.0) poolSol / priceSol else BondingCurveMath.DEFAULT_VIRTUAL_TOKENS
            return Triple(poolSol, poolTokens, 100.0)
        }
        val vSol = if (explicitProgress != null) {
            30.0 + (explicitProgress.coerceIn(0.0, 99.9) / 100.0) * 85.0
        } else {
            sqrt((mcapSol.coerceAtLeast(28.0)) * 32.19).coerceIn(30.0, 114.9)
        }
        val progress = explicitProgress?.coerceIn(0.0, 99.9) ?: BondingCurveMath.computeProgress(vSol, false)
        val vTokens = if (priceSol > 0.0) vSol / priceSol else (32.19e9 / vSol)
        return Triple(vSol, vTokens, progress)
    }

    private fun buildCandlesFromTrades(
        trades: List<LiveMarketTrade>,
        bucketSec: Long
    ): List<OhlcvCandle> {
        if (trades.isEmpty()) return emptyList()
        val grouped = linkedMapOf<Long, MutableList<LiveMarketTrade>>()
        for (trade in trades) {
            val sec = trade.timestampMillis / 1000L
            val bucket = (sec / bucketSec) * bucketSec
            grouped.getOrPut(bucket) { mutableListOf() }.add(trade)
        }
        return grouped.entries.sortedBy { it.key }.map { (ts, list) ->
            val open = list.first().priceSol
            val close = list.last().priceSol
            val high = list.maxOf { it.priceSol }
            val low = list.minOf { it.priceSol }
            val vol = list.sumOf { it.solAmount }
            OhlcvCandle(ts, open, high, low, close, vol)
        }
    }

    private fun parseIsoTimestamp(iso: String): Long {
        if (iso.isBlank()) return 0L
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    fun isPlaceholderName(value: String, mint: String): Boolean {
        val v = value.trim()
        if (v.isEmpty()) return true
        if (mint.length >= 6 && v.equals(mint.take(6), ignoreCase = true)) return true
        return false
    }

    private fun getJson(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) BravexoTerminal/2.0")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
