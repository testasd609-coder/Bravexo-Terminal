package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.SwapAssetKind
import com.example.domain.model.SwapAssetOption
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

/**
 * Instant Real-Time Token & Currency Swap Converter (SOL <-> USDC and held tokens <-> SOL/USDC).
 * Uses 100% live SOL/USD price and live token market pricing.
 */
@Composable
fun TokenSwapDialog(
    assets: List<SwapAssetOption>,
    solPriceUsd: Double,
    onExecuteSwap: (fromId: String, toId: String, amount: Double) -> Unit,
    onDismiss: () -> Unit
) {
    if (assets.size < 2) {
        onDismiss()
        return
    }

    var fromId by remember { mutableStateOf("SOL") }
    var toId by remember { mutableStateOf("USDC") }
    var amountInput by remember { mutableStateOf("1") }

    val fromAsset = assets.firstOrNull { it.id == fromId } ?: assets.first()
    val toAsset = assets.firstOrNull { it.id == toId && it.id != fromAsset.id }
        ?: assets.first { it.id != fromAsset.id }

    val parsedAmount = BondingCurveMath.parseNumericInput(amountInput) ?: 0.0
    val inputUsd = parsedAmount * fromAsset.priceUsd
    val feeRate = if (fromAsset.kind == SwapAssetKind.TOKEN || toAsset.kind == SwapAssetKind.TOKEN) 0.011 else 0.001
    val feeUsd = inputUsd * feeRate
    val estimatedOutput = if (toAsset.priceUsd > 0.0 && parsedAmount > 0.0) {
        (inputUsd * (1.0 - feeRate)) / toAsset.priceUsd
    } else {
        0.0
    }
    val unitRate = if (toAsset.priceUsd > 0.0) fromAsset.priceUsd / toAsset.priceUsd else 0.0
    val hasEnoughBalance = parsedAmount > 0.0 && parsedAmount <= fromAsset.balance + 1e-6

    Dialog(onDismissRequest = onDismiss) {
        NeonGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("token_swap_dialog"),
            cornerRadius = 24.dp,
            accentStart = BravexoBrandTeal,
            accentEnd = BravexoAuroraViolet,
            contentPadding = 16.dp
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(BravexoBrandTeal.copy(alpha = 0.18f))
                            .border(0.9.dp, BravexoBrandTeal.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = null,
                            tint = BravexoBrandTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(9.dp))
                    Column {
                        Text(
                            text = "Konwerter SOL / USDC",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary
                        )
                        Text(
                            text = "1 SOL = $${String.format(Locale.US, "%.2f", solPriceUsd)} USDC LIVE",
                            style = MonoMetricSmall,
                            fontSize = 9.5.sp,
                            color = BravexoBrandTeal
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zamknij konwerter",
                        tint = BravexoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // FROM ASSET PANEL
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.72f))
                    .border(0.9.dp, BravexoGlassBorder, RoundedCornerShape(16.dp))
                    .padding(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sprzedajesz", style = MaterialTheme.typography.labelSmall, color = BravexoTextSecondary)
                    Text(
                        text = "Saldo: ${formatAssetBal(fromAsset)}",
                        style = MonoMetricSmall,
                        fontSize = 10.sp,
                        color = BravexoIceLight
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assets.forEach { opt ->
                        SwapAssetChip(
                            asset = opt,
                            selected = opt.id == fromAsset.id,
                            onClick = {
                                if (opt.id == toAsset.id) {
                                    toId = fromAsset.id
                                }
                                fromId = opt.id
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        amountInput = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("swap_amount_input"),
                    singleLine = true,
                    placeholder = { Text("0.00", color = BravexoTextMuted) },
                    suffix = {
                        Text(
                            text = fromAsset.symbol,
                            style = MonoMetricMedium,
                            color = BravexoBrandTeal,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoMetricMedium.copy(fontSize = 17.sp, color = BravexoTextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedContainerColor = BravexoMidnight.copy(alpha = 0.9f),
                        unfocusedContainerColor = BravexoMidnight.copy(alpha = 0.75f)
                    )
                )
                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("25%" to 0.25, "50%" to 0.50, "75%" to 0.75, "MAX" to 1.0).forEach { (label, frac) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BravexoMidnight)
                                .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    val v = (fromAsset.balance * frac).coerceAtLeast(0.0)
                                    val dec = if (fromAsset.kind == SwapAssetKind.USDC) 2 else 4
                                    amountInput = String.format(Locale.US, "%.${dec}f", v).trimEnd('0').trimEnd('.')
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (label == "MAX") BravexoBrandTeal else BravexoIceLight
                            )
                        }
                    }
                }
            }

            // FLIP DIRECTION BUTTON
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = {
                        val oldFrom = fromAsset.id
                        fromId = toAsset.id
                        toId = oldFrom
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("swap_flip_button"),
                    shape = CircleShape,
                    color = BravexoBrandBlue.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, BravexoBrandTeal)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Odwroc kierunek konwersji",
                            tint = BravexoBrandTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // TO ASSET PANEL
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.72f))
                    .border(0.9.dp, BravexoBrandTeal.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Otrzymujesz (szac.)", style = MaterialTheme.typography.labelSmall, color = BravexoTextSecondary)
                    Text(
                        text = "Saldo: ${formatAssetBal(toAsset)}",
                        style = MonoMetricSmall,
                        fontSize = 10.sp,
                        color = BravexoTextMuted
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assets.filter { it.id != fromAsset.id }.forEach { opt ->
                        SwapAssetChip(
                            asset = opt,
                            selected = opt.id == toAsset.id,
                            onClick = { toId = opt.id }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = formatEstimatedOutput(estimatedOutput, toAsset),
                        style = MonoMetricMedium,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoBuyGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = BravexoFormat.formatUsdCompact(inputUsd * (1.0 - feeRate)),
                        style = MonoMetricSmall,
                        fontSize = 11.sp,
                        color = BravexoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Conversion rate & fee box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.6f))
                    .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kurs live", style = MaterialTheme.typography.bodySmall, fontSize = 10.5.sp, color = BravexoTextSecondary)
                    Text(
                        text = "1 ${fromAsset.symbol} = ${formatRate(unitRate)} ${toAsset.symbol}",
                        style = MonoMetricSmall,
                        fontSize = 10.5.sp,
                        color = BravexoTextPrimary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Prowizja DEX", style = MaterialTheme.typography.bodySmall, fontSize = 10.5.sp, color = BravexoTextSecondary)
                    Text(
                        text = "${String.format(Locale.US, "%.2f", feeRate * 100.0)}% (${BravexoFormat.formatUsdCompact(feeUsd)})",
                        style = MonoMetricSmall,
                        fontSize = 10.5.sp,
                        color = BravexoIceLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val canSwap = hasEnoughBalance && estimatedOutput > 0.0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (canSwap) Brush.horizontalGradient(listOf(BravexoBrandBlue, BravexoBrandTeal))
                        else Brush.horizontalGradient(listOf(BravexoMidnight, BravexoMidnight))
                    )
                    .border(
                        width = if (canSwap) 1.dp else 0.7.dp,
                        color = if (canSwap) Color.White.copy(alpha = 0.25f) else BravexoGlassBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = canSwap) {
                        onExecuteSwap(fromAsset.id, toAsset.id, parsedAmount)
                    }
                    .testTag("execute_swap_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (!hasEnoughBalance && parsedAmount > 0.0) {
                        "Niewystarczajace saldo ${fromAsset.symbol}"
                    } else {
                        "Konwertuj ${fromAsset.symbol} -> ${toAsset.symbol}"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = if (canSwap) BravexoBgDeep else BravexoTextMuted
                )
            }
        }
    }
}

@Composable
private fun SwapAssetChip(
    asset: SwapAssetOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = when (asset.kind) {
        SwapAssetKind.SOL -> BravexoBrandTeal
        SwapAssetKind.USDC -> BravexoBuyGreen
        SwapAssetKind.TOKEN -> BravexoBrandBlue
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else BravexoGlassFill,
        border = BorderStroke(
            width = if (selected) 1.1.dp else 0.7.dp,
            color = if (selected) accent else BravexoGlassBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (asset.kind == SwapAssetKind.TOKEN && asset.imageUri.isNotBlank()) {
                TokenAvatar(imageUri = asset.imageUri, symbol = asset.symbol, size = 18.dp)
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = asset.symbol,
                style = MonoMetricSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) BravexoTextPrimary else BravexoTextSecondary
            )
        }
    }
}

private fun formatAssetBal(asset: SwapAssetOption): String = when (asset.kind) {
    SwapAssetKind.SOL -> "${String.format(Locale.US, "%.4f", asset.balance)} SOL"
    SwapAssetKind.USDC -> "$${String.format(Locale.US, "%.2f", asset.balance)} USDC"
    SwapAssetKind.TOKEN -> "${BravexoFormat.formatTokensCompact(asset.balance)} ${asset.symbol}"
}

private fun formatEstimatedOutput(value: Double, asset: SwapAssetOption): String = when (asset.kind) {
    SwapAssetKind.SOL -> "${String.format(Locale.US, "%.4f", value)} SOL"
    SwapAssetKind.USDC -> "$${String.format(Locale.US, "%.2f", value)} USDC"
    SwapAssetKind.TOKEN -> "${BravexoFormat.formatTokensCompact(value)} ${asset.symbol}"
}

private fun formatRate(rate: Double): String = when {
    rate >= 100.0 -> String.format(Locale.US, "%.2f", rate)
    rate >= 1.0 -> String.format(Locale.US, "%.4f", rate)
    rate >= 0.0001 -> String.format(Locale.US, "%.6f", rate)
    else -> String.format(Locale.US, "%.8f", rate)
}
