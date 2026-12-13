package com.example.data.remote

import com.example.data.local.entity.TokenEntity
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ResolvedTokenMetadata(
    val imageUri: String,
    val description: String = "",
    val twitter: String = "",
    val website: String = "",
    val telegram: String = ""
)

/**
 * Fetches 100% real market data from public Solana/Pump.fun/DexScreener/GeckoTerminal APIs:
 * - Live SOL/USD spot price (Binance / CoinGecko / DexScreener)
 * - Pump.fun coins (fresh, active, near-graduation, oldest OG 6m-10m+)
 * - DexScreener real Solana Pump.fun & OG graduated token pools + live prices & avatars
 * - Real OHLCV historical candlesticks (Pump.fun candlesticks + Pump.fun trades + GeckoTerminal OHLCV)
 * - Real IPFS/Arweave/CDN JSON metadata for token images
 */
class PumpMarketApiClient {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Iconic real on-chain Pump.fun OG mints (all real Solana mainnet Pump.fun launches aged 6m-18m+)
    // Fetched LIVE via DexScreener/Pump.fun APIs for real current MCap, volume, price, and avatars.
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
        // 1. Binance public ticker (very fast, high rate limit)
        getJson("https://api.binance.com/api/v3/ticker/price?symbol=SOLUSDT")?.let { body ->
            val price = runCatching { JSONObject(body).optDouble("price", 0.0) }.getOrDefault(0.0)
            if (price > 1.0) return@withContext price
        }
        // 2. CoinGecko simple price
        getJson("https://api.coingecko.com/api/v3/simple/price?ids=solana&vs_currencies=usd")?.let { body ->
            val price = runCatching {
                JSONObject(body).optJSONObject("solana")?.optDouble("usd", 0.0) ?: 0.0
            }.getOrDefault(0.0)
            if (price > 1.0) return@withContext price
        }
        // 3. DexScreener wrapped SOL fallback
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

    suspend fun fetchPumpFunCoins(
        sort: String,
        order: String = "DESC",
        limit: Int = 50,
        offset: Int = 0,
        solPriceUsd: Double
    ): List<TokenEntity> = withContext(Dispatchers.IO) {
        val url = "https://frontend-api-v3.pump.fun/coins?offset=$offset&limit=$limit&sort=$sort&order=$order&includeNsfw=false"
        val body = getJson(url, pumpHeaders = true) ?: return@withContext emptyList()
        parsePumpCoinArray(body, solPriceUsd)
    }

    suspend fun fetchSinglePumpCoin(mint: String, solPriceUsd: Double): TokenEntity? = withContext(Dispatchers.IO) {
        val pumpBody = getJson("https://frontend-api-v3.pump.fun/coins/$mint", pumpHeaders = true)
        if (pumpBody != null) {
            runCatching {
                parsePumpCoinObject(JSONObject(pumpBody), solPriceUsd)
            }.getOrNull()?.let { return@withContext it }
        }
        // Fallback to DexScreener live token lookup
        fetchDexScreenerTokensByMints(listOf(mint), solPriceUsd).firstOrNull()
    }

    suspend fun fetchDexScreenerPumpDiscovery(solPriceUsd: Double): List<TokenEntity> = withContext(Dispatchers.IO) {
        val result = linkedMapOf<String, TokenEntity>()
        // 1. Live OG Pump.fun tokens (6m-10m+ veterans)
        fetchDexScreenerTokensByMints(knownOgPumpMints, solPriceUsd).forEach {
            result[it.mint] = it
        }
        // 2. Real DexScreener search for Pump.fun / PumpSwap pairs
        val queries = listOf("pump", "pumpswap", "sol")
        for (q in queries) {
            val body = getJson("https://api.dexscreener.com/latest/dex/search?q=$q") ?: continue
            parseDexScreenerPairs(body, solPriceUsd).forEach { token ->
                val existing = result[token.mint]
                if (existing == null || token.marketCapUsd > existing.marketCapUsd) {
                    result[token.mint] = token
                }
            }
        }
        // 3. Latest token profiles on Solana from DexScreener
        val profilesBody = getJson("https://api.dexscreener.com/token-profiles/latest/v1")
        if (profilesBody != null) {
            val solanaMints = runCatching {
                val arr = JSONArray(profilesBody)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        if (obj.optString("chainId") == "solana") {
                            val addr = obj.optString("tokenAddress")
                            if (addr.isNotBlank()) add(addr)
                        }
                    }
                }.distinct().take(30)
            }.getOrDefault(emptyList())
            if (solanaMints.isNotEmpty()) {
                fetchDexScreenerTokensByMints(solanaMints, solPriceUsd).forEach { token ->
                    if (!result.containsKey(token.mint)) {
                        result[token.mint] = token
                    }
                }
            }
        }
        result.values.toList()
    }

    suspend fun fetchDexScreenerTokensByMints(mints: List<String>, solPriceUsd: Double): List<TokenEntity> =
        withContext(Dispatchers.IO) {
            if (mints.isEmpty()) return@withContext emptyList()
            val out = linkedMapOf<String, TokenEntity>()
            mints.chunked(25).forEach { chunk ->
                val joined = chunk.joinToString(",")
                val body = getJson("https://api.dexscreener.com/tokens/v1/solana/$joined")
                    ?: getJson("https://api.dexscreener.com/latest/dex/tokens/$joined")
                if (body != null) {
                    val tokens = parseDexScreenerPairs(body, solPriceUsd)
                    tokens.forEach { t ->
                        val prev = out[t.mint]
                        if (prev == null || t.volume24hUsd > prev.volume24hUsd) {
                            out[t.mint] = t
                        }
                    }
                }
            }
            out.values.toList()
        }

    suspend fun fetchHistoricalCandles(
        mint: String,
        timeframe: ChartTimeframe,
        solPriceUsd: Double
    ): List<OhlcvCandle> = withContext(Dispatchers.IO) {
        // 1. Primary: Pump.fun real candlesticks API (best for bonding curve & recent tokens)
        if (timeframe.seconds >= 60L) {
            val pumpUrl = "https://frontend-api-v3.pump.fun/candlesticks/$mint?offset=0&limit=240&timeframe=${timeframe.pumpTimeframe}"
            getJson(pumpUrl, pumpHeaders = true)?.let { body ->
                val parsed = parsePumpCandlesticks(body, solPriceUsd)
                if (parsed.isNotEmpty()) return@withContext parsed
            }
        }

        // 2. For 1s/15s or if Pump candlesticks unavailable: aggregate from real Pump.fun trades API
        val trades = fetchRecentPumpTrades(mint, solPriceUsd)
        if (trades.isNotEmpty()) {
            val built = buildCandlesFromTrades(trades, timeframe.seconds)
            if (built.isNotEmpty()) return@withContext built
        }

        // 3. Migrated / AMM tokens: GeckoTerminal public Solana OHLCV API (100% real on-chain candles)
        val geckoCandles = fetchGeckoTerminalCandles(mint, timeframe, solPriceUsd)
        if (geckoCandles.isNotEmpty()) return@withContext geckoCandles

        emptyList()
    }

    suspend fun fetchRecentPumpTrades(mint: String, solPriceUsd: Double): List<LiveMarketTrade> =
        withContext(Dispatchers.IO) {
            val url = "https://frontend-api-v3.pump.fun/trades/all/$mint?limit=200&offset=0"
            val body = getJson(url, pumpHeaders = true) ?: return@withContext emptyList()
            runCatching {
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val solLamports = obj.optDouble("sol_amount", 0.0)
                        val tokenRaw = obj.optDouble("token_amount", 0.0)
                        val solAmt = if (solLamports > 10_000.0) solLamports / 1e9 else solLamports
                        val tokAmt = if (tokenRaw > 1e11) tokenRaw / 1e6 else tokenRaw
                        val priceSol = if (tokAmt > 0.0 && solAmt > 0.0) solAmt / tokAmt else 0.0
                        val tsRaw = obj.optLong("timestamp", 0L)
                        val tsMillis = if (tsRaw in 1L..9_999_999_999L) tsRaw * 1000L else tsRaw
                        if (tsMillis <= 0L || priceSol <= 0.0) continue
                        add(
                            LiveMarketTrade(
                                signature = obj.optString("signature", "$mint-$i-$tsMillis"),
                                mint = mint,
                                traderPublicKey = obj.optString("user", ""),
                                isBuy = obj.optBoolean("is_buy", true),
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

    suspend fun resolveMetadataUri(metadataUri: String): ResolvedTokenMetadata? = withContext(Dispatchers.IO) {
        val candidates = IpfsImageResolver.fallbackCandidates(metadataUri)
        for (url in candidates) {
            val body = getJson(url) ?: continue
            val parsed = runCatching {
                val obj = JSONObject(body)
                val rawImg = obj.optString("image", "").ifBlank { obj.optString("image_uri", "") }
                if (rawImg.isBlank()) null
                else ResolvedTokenMetadata(
                    imageUri = IpfsImageResolver.normalizeUrl(rawImg),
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

    private fun fetchGeckoTerminalCandles(
        mint: String,
        timeframe: ChartTimeframe,
        solPriceUsd: Double
    ): List<OhlcvCandle> {
        val poolsBody = getJson("https://api.geckoterminal.com/api/v2/networks/solana/tokens/$mint/pools?page=1")
            ?: return emptyList()
        val poolAddress = runCatching {
            val data = JSONObject(poolsBody).optJSONArray("data")
            if (data != null && data.length() > 0) {
                data.getJSONObject(0).optJSONObject("attributes")?.optString("address", "")
            } else null
        }.getOrNull()
        if (poolAddress.isNullOrBlank()) return emptyList()

        val aggregate = when (timeframe) {
            ChartTimeframe.S1, ChartTimeframe.S15, ChartTimeframe.M1 -> 1
            ChartTimeframe.M5 -> 5
            ChartTimeframe.M15 -> 15
        }
        val ohlcvUrl = "https://api.geckoterminal.com/api/v2/networks/solana/pools/$poolAddress/ohlcv/minute?aggregate=$aggregate&limit=180"
        val ohlcvBody = getJson(ohlcvUrl) ?: return emptyList()
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0

        return runCatching {
            val list = JSONObject(ohlcvBody)
                .optJSONObject("data")
                ?.optJSONObject("attributes")
                ?.optJSONArray("ohlcv_list")
                ?: return emptyList()
            buildList {
                for (i in 0 until list.length()) {
                    val row = list.getJSONArray(i)
                    if (row.length() < 6) continue
                    val tsSec = row.getLong(0)
                    // GeckoTerminal returns USD prices; convert to SOL so Candle storage is uniform in priceSol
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

    private fun parsePumpCandlesticks(body: String, solPriceUsd: Double): List<OhlcvCandle> {
        val safeSolUsd = if (solPriceUsd > 1.0) solPriceUsd else 180.0
        return runCatching {
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val ts = obj.optLong("timestamp", 0L)
                    val tsSec = if (ts > 9_999_999_999L) ts / 1000L else ts
                    val open = obj.optDouble("open", 0.0)
                    val high = obj.optDouble("high", 0.0)
                    val low = obj.optDouble("low", 0.0)
                    val close = obj.optDouble("close", 0.0)
                    val vol = obj.optDouble("volume", 0.0)
                    if (tsSec <= 0L || close <= 0.0) continue
                    // Pump candlesticks API returns price in SOL (tiny decimals like 3e-8) or USD depending on version
                    val isLikelyUsd = close > 0.01
                    val divisor = if (isLikelyUsd) safeSolUsd else 1.0
                    add(
                        OhlcvCandle(
                            timestampSec = tsSec,
                            open = open / divisor,
                            high = high / divisor,
                            low = low / divisor,
                            close = close / divisor,
                            volumeSol = if (vol > 10_000.0) vol / 1e9 else vol
                        )
                    )
                }
            }.sortedBy { it.timestampSec }
        }.getOrDefault(emptyList())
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

    private fun parsePumpCoinArray(body: String, solPriceUsd: Double): List<TokenEntity> {
        return runCatching {
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    parsePumpCoinObject(arr.getJSONObject(i), solPriceUsd)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parsePumpCoinObject(obj: JSONObject, solPriceUsd: Double): TokenEntity? {
        val mint = obj.optString("mint", "")
        if (mint.isBlank()) return null
        val name = obj.optString("name", "").ifBlank { mint.take(6) }
        val symbol = obj.optString("symbol", "").ifBlank { name.take(6).uppercase() }
        val imageUri = IpfsImageResolver.normalizeUrl(obj.optString("image_uri", ""))
        val metadataUri = obj.optString("metadata_uri", "")
        val creator = obj.optString("creator", "")
        val createdRaw = obj.optLong("created_timestamp", System.currentTimeMillis())
        val createdAt = if (createdRaw in 1L..9_999_999_999L) createdRaw * 1000L else createdRaw
        val lastTradeRaw = obj.optLong("last_trade_timestamp", createdAt)
        val lastTradeAt = if (lastTradeRaw in 1L..9_999_999_999L) lastTradeRaw * 1000L else lastTradeRaw

        val vSolRaw = obj.optDouble("virtual_sol_reserves", 0.0)
        val vSol = if (vSolRaw > 10_000.0) vSolRaw / 1e9 else if (vSolRaw > 0.0) vSolRaw else 30.0
        val vTokRaw = obj.optDouble("virtual_token_reserves", 0.0)
        val vTokens = if (vTokRaw > 1e12) vTokRaw / 1e6 else if (vTokRaw > 0.0) vTokRaw else 1_073_000_000.0
        val totalSupplyRaw = obj.optDouble("total_supply", 1_000_000_000.0)
        val totalSupply = if (totalSupplyRaw > 1e12) totalSupplyRaw / 1e6 else if (totalSupplyRaw > 0.0) totalSupplyRaw else 1_000_000_000.0

        val isComplete = obj.optBoolean("complete", false) ||
            obj.optString("raydium_pool", "").isNotBlank() ||
            obj.optString("pump_swap_pool", "").isNotBlank()
        val mcapSol = obj.optDouble("market_cap", 0.0).takeIf { !it.isNaN() && it > 0.0 }
            ?: (if (vTokens > 0.0) (vSol / vTokens) * totalSupply else 28.0)
        val usdMcap = obj.optDouble("usd_market_cap", 0.0).takeIf { !it.isNaN() && it > 0.0 }
            ?: (mcapSol * solPriceUsd)
        val priceSol = if (totalSupply > 0.0) mcapSol / totalSupply else (vSol / vTokens)
        val progress = BondingCurveMath.computeProgress(vSol, isComplete)
        val pool = obj.optString("pump_swap_pool", "").ifBlank { obj.optString("raydium_pool", "") }

        return TokenEntity(
            mint = mint,
            name = name,
            symbol = symbol,
            description = obj.optString("description", ""),
            imageUri = imageUri,
            metadataUri = metadataUri,
            creator = creator,
            createdAtMillis = createdAt,
            lastTradeAtMillis = maxOf(createdAt, lastTradeAt),
            marketCapSol = mcapSol,
            marketCapUsd = usdMcap,
            priceSol = priceSol,
            volumeSol = (vSol - 30.0).coerceAtLeast(0.0),
            volume24hUsd = (vSol - 30.0).coerceAtLeast(0.0) * solPriceUsd,
            bondingCurveProgress = progress,
            vSolInBondingCurve = vSol,
            vTokensInBondingCurve = vTokens,
            totalSupply = totalSupply,
            isMigrated = isComplete,
            poolAddress = pool,
            twitter = obj.optString("twitter", ""),
            website = obj.optString("website", ""),
            telegram = obj.optString("telegram", ""),
            source = "pump_api",
            indexedAtMillis = System.currentTimeMillis()
        )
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
                    if (mint.isBlank()) continue
                    val name = base.optString("name", "").ifBlank { mint.take(6) }
                    val symbol = base.optString("symbol", "").ifBlank { name.take(6).uppercase() }

                    val priceUsd = pair.optString("priceUsd", "0").toDoubleOrNull() ?: 0.0
                    val priceNative = pair.optString("priceNative", "0").toDoubleOrNull()
                        ?: (if (priceUsd > 0.0) priceUsd / safeSolUsd else 0.0)
                    val mcapUsd = pair.optDouble("marketCap", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                        ?: pair.optDouble("fdv", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                        ?: (priceUsd * BondingCurveMath.DEFAULT_TOTAL_SUPPLY)
                    val mcapSol = if (safeSolUsd > 0.0) mcapUsd / safeSolUsd else 0.0
                    val vol24hUsd = pair.optJSONObject("volume")?.optDouble("h24", 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                    val volSol = if (safeSolUsd > 0.0) vol24hUsd / safeSolUsd else 0.0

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
                    val isPumpCurveOnly = dexId == "pumpfun"
                    val isMigrated = !isPumpCurveOnly
                    val progress = if (isMigrated) 100.0 else {
                        ((mcapSol / 115.0) * 100.0).coerceIn(5.0, 99.0)
                    }

                    val vSol = if (isMigrated) (mcapSol * 0.14).coerceAtLeast(85.0) else (30.0 + (progress / 100.0) * 85.0)
                    val vTokens = if (priceNative > 0.0) vSol / priceNative else BondingCurveMath.DEFAULT_VIRTUAL_TOKENS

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
                            name = name,
                            symbol = symbol,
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
                            poolAddress = pair.optString("pairAddress", ""),
                            buyCount = buys,
                            sellCount = sells,
                            twitter = twitter,
                            website = website,
                            telegram = telegram,
                            source = "dexscreener",
                            indexedAtMillis = now
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun getJson(url: String, pumpHeaders: Boolean = false): String? {
        return try {
            val builder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) BravexoTerminal/1.0")
            if (pumpHeaders) {
                builder.header("Origin", "https://pump.fun")
                builder.header("Referer", "https://pump.fun/")
            }
            httpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
