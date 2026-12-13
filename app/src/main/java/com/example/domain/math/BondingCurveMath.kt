package com.example.domain.math

import com.example.data.local.entity.TokenEntity
import com.example.domain.model.TradeQuote
import kotlin.math.max
import kotlin.math.min

/**
 * Exact Pump.fun bonding curve constant product (x * y = k) math with 1% protocol fee
 * and configurable priority fee. Never blocks buys within balance or sells of any size (including dust/100%).
 */
object BondingCurveMath {
    const val PROTOCOL_FEE_RATE = 0.01 // 1% Pump.fun fee
    const val INITIAL_VIRTUAL_SOL = 30.0
    const val GRADUATION_DELTA_SOL = 85.0
    const val DEFAULT_VIRTUAL_TOKENS = 1_073_000_000.0
    const val DEFAULT_TOTAL_SUPPLY = 1_000_000_000.0
    const val HIGH_IMPACT_WARNING_THRESHOLD = 10.0

    fun computeProgress(vSolInCurve: Double, isMigrated: Boolean): Double {
        if (isMigrated) return 100.0
        if (vSolInCurve <= INITIAL_VIRTUAL_SOL) return 0.0
        return (((vSolInCurve - INITIAL_VIRTUAL_SOL) / GRADUATION_DELTA_SOL) * 100.0)
            .coerceIn(0.0, 99.9)
    }

    fun effectiveReserves(token: TokenEntity, solPriceUsd: Double): Pair<Double, Double> {
        if (!token.isMigrated && token.vSolInBondingCurve > 0.0 && token.vTokensInBondingCurve > 0.0) {
            return token.vSolInBondingCurve to token.vTokensInBondingCurve
        }
        // For migrated PumpSwap / Raydium pools or tokens with missing virtual reserves,
        // derive consistent constant-product AMM reserves from live price & market cap.
        val supply = if (token.totalSupply > 0.0) token.totalSupply else DEFAULT_TOTAL_SUPPLY
        val mcapSol = when {
            token.marketCapSol > 0.0 -> token.marketCapSol
            token.marketCapUsd > 0.0 && solPriceUsd > 0.0 -> token.marketCapUsd / solPriceUsd
            else -> 30.0
        }
        val spotPrice = when {
            token.priceSol > 0.0 -> token.priceSol
            else -> mcapSol / supply
        }
        val poolSolDepth = if (token.isMigrated) {
            max(85.0, mcapSol * 0.14)
        } else {
            max(INITIAL_VIRTUAL_SOL, mcapSol)
        }
        val poolTokens = if (spotPrice > 0.0) poolSolDepth / spotPrice else DEFAULT_VIRTUAL_TOKENS
        return poolSolDepth to poolTokens
    }

    fun quoteBuy(
        token: TokenEntity,
        solAmount: Double,
        priorityFeeSol: Double,
        solPriceUsd: Double
    ): TradeQuote {
        val safeSol = solAmount.coerceAtLeast(0.0)
        val (vSol, vTokens) = effectiveReserves(token, solPriceUsd)
        val spotPrice = if (vTokens > 0.0) vSol / vTokens else 0.0

        if (safeSol <= 0.0 || vSol <= 0.0 || vTokens <= 0.0) {
            return TradeQuote(
                isBuy = true,
                solInputOrOutput = 0.0,
                tokenOutputOrInput = 0.0,
                protocolFeeSol = 0.0,
                priorityFeeSol = 0.0,
                totalFeeSol = 0.0,
                executionPriceSol = spotPrice,
                spotPriceSol = spotPrice,
                priceImpactPercent = 0.0,
                isHighImpactWarning = false,
                newVSol = vSol,
                newVTokens = vTokens
            )
        }

        val protocolFee = safeSol * PROTOCOL_FEE_RATE
        val netSolIn = (safeSol - protocolFee).coerceAtLeast(0.0)
        val k = vSol * vTokens
        val newVSol = vSol + netSolIn
        val newVTokens = k / newVSol
        val tokensOut = (vTokens - newVTokens).coerceAtLeast(0.0)
        val execPrice = if (tokensOut > 0.0) netSolIn / tokensOut else spotPrice
        val impact = if (spotPrice > 0.0) {
            ((execPrice - spotPrice) / spotPrice * 100.0).coerceAtLeast(0.0)
        } else {
            0.0
        }

        return TradeQuote(
            isBuy = true,
            solInputOrOutput = safeSol,
            tokenOutputOrInput = tokensOut,
            protocolFeeSol = protocolFee,
            priorityFeeSol = priorityFeeSol.coerceAtLeast(0.0),
            totalFeeSol = protocolFee + priorityFeeSol.coerceAtLeast(0.0),
            executionPriceSol = execPrice,
            spotPriceSol = spotPrice,
            priceImpactPercent = impact,
            isHighImpactWarning = impact >= HIGH_IMPACT_WARNING_THRESHOLD,
            newVSol = newVSol,
            newVTokens = newVTokens
        )
    }

    fun quoteSell(
        token: TokenEntity,
        tokenAmount: Double,
        priorityFeeSol: Double,
        solPriceUsd: Double
    ): TradeQuote {
        val safeTokens = tokenAmount.coerceAtLeast(0.0)
        val (vSol, vTokens) = effectiveReserves(token, solPriceUsd)
        val spotPrice = if (vTokens > 0.0) vSol / vTokens else 0.0

        if (safeTokens <= 0.0 || vSol <= 0.0 || vTokens <= 0.0) {
            return TradeQuote(
                isBuy = false,
                solInputOrOutput = 0.0,
                tokenOutputOrInput = 0.0,
                protocolFeeSol = 0.0,
                priorityFeeSol = 0.0,
                totalFeeSol = 0.0,
                executionPriceSol = spotPrice,
                spotPriceSol = spotPrice,
                priceImpactPercent = 0.0,
                isHighImpactWarning = false,
                newVSol = vSol,
                newVTokens = vTokens
            )
        }

        val k = vSol * vTokens
        val newVTokens = vTokens + safeTokens
        val newVSol = k / newVTokens
        val grossSolOut = (vSol - newVSol).coerceAtLeast(0.0)
        val protocolFee = grossSolOut * PROTOCOL_FEE_RATE
        val afterProtocol = (grossSolOut - protocolFee).coerceAtLeast(0.0)
        // Never block dust or small sells: cap priority fee to at most 25% of proceeds if proceeds are tiny
        val effectivePriority = min(priorityFeeSol.coerceAtLeast(0.0), afterProtocol * 0.25)
        val netSolOut = (afterProtocol - effectivePriority).coerceAtLeast(0.0)

        val execPrice = if (safeTokens > 0.0) grossSolOut / safeTokens else spotPrice
        val impact = if (spotPrice > 0.0) {
            ((spotPrice - execPrice) / spotPrice * 100.0).coerceAtLeast(0.0)
        } else {
            0.0
        }

        return TradeQuote(
            isBuy = false,
            solInputOrOutput = netSolOut,
            tokenOutputOrInput = safeTokens,
            protocolFeeSol = protocolFee,
            priorityFeeSol = effectivePriority,
            totalFeeSol = protocolFee + effectivePriority,
            executionPriceSol = execPrice,
            spotPriceSol = spotPrice,
            priceImpactPercent = impact,
            isHighImpactWarning = impact >= HIGH_IMPACT_WARNING_THRESHOLD,
            newVSol = newVSol,
            newVTokens = newVTokens
        )
    }

    fun parseNumericInput(raw: String): Double? {
        val cleaned = raw.trim()
            .replace(',', '.')
            .replace(" ", "")
        if (cleaned.isEmpty() || cleaned == ".") return null
        return cleaned.toDoubleOrNull()
    }
}
