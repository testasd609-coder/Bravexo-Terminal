package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.TokenEntity
import com.example.ui.components.BravexoFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.TokenAvatar
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

private val CALLOUT_FILTERS = listOf(
    "ALL" to "All",
    "MANUAL" to "Manual",
    "GRADUATION" to "Graduation",
    "BREAKOUT" to "Breakout",
    "FRESH_RUNNER" to "Fresh Runner",
    "MIGRATED" to "Migrated"
)

@Composable
fun CalloutsScreen(
    callouts: List<CalloutEntity>,
    availableTokens: List<TokenEntity>,
    tokensByMint: Map<String, TokenEntity>,
    quickBuySol: Double,
    scrollResetCounter: Int,
    onAddManualCallout: (TokenEntity, String) -> Unit,
    onDeleteCallout: (Long) -> Unit,
    onOpenChart: (String) -> Unit,
    onQuickBuy: (TokenEntity) -> Unit
) {
    val listState = rememberLazyListState()
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(scrollResetCounter) {
        listState.scrollToItem(0)
    }

    val filteredCallouts = remember(callouts, selectedFilter) {
        if (selectedFilter == "ALL") callouts
        else callouts.filter { it.category == selectedFilter }
    }

    // Performance metrics across all callouts
    val multipliers = remember(callouts, tokensByMint) {
        callouts.map { c ->
            val liveMc = tokensByMint[c.mint]?.marketCapUsd?.takeIf { it > 0.0 } ?: c.liveMcapUsd
            val peak = maxOf(c.peakMcapUsd, liveMc, c.callMcapUsd)
            val mult = if (c.callMcapUsd > 0.0) peak / c.callMcapUsd else 1.0
            c to mult
        }
    }
    val hitRate2x = if (multipliers.isNotEmpty()) {
        (multipliers.count { it.second >= 2.0 }.toDouble() / multipliers.size.toDouble()) * 100.0
    } else 0.0
    val avgMultiplier = if (multipliers.isNotEmpty()) {
        multipliers.map { it.second }.average()
    } else 0.0
    val topPerformer = multipliers.maxByOrNull { it.second }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("callouts_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Add Manual Callout
        item(key = "callout_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Skaner Calloutow",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = "Sygnaly on-chain + wlasny dziennik tez",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_callout_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoIcePrimary,
                        contentColor = BravexoBgDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Callout", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // KPI Row: 2x+ Hit Rate, Avg Multiplier, Top Performer
        item(key = "callout_kpis") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalloutKpiCard(
                    label = "2x+ Hit Rate",
                    value = "${String.format(Locale.US, "%.0f", hitRate2x)}%",
                    accent = BravexoBuyGreen,
                    modifier = Modifier.weight(1f)
                )
                CalloutKpiCard(
                    label = "Sr. Peak ATH",
                    value = "${String.format(Locale.US, "%.2f", avgMultiplier)}x",
                    accent = BravexoIceLight,
                    modifier = Modifier.weight(1f)
                )
                CalloutKpiCard(
                    label = "Top Performer",
                    value = topPerformer?.let { "${it.first.symbol} ${String.format(Locale.US, "%.1f", it.second)}x" } ?: "-",
                    accent = BravexoWarnAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category Filter Pills
        item(key = "callout_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CALLOUT_FILTERS.forEach { (key, label) ->
                    FilterPillChip(
                        label = label,
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key }
                    )
                }
            }
        }

        if (filteredCallouts.isEmpty()) {
            item(key = "callouts_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                    Text(
                        text = "Brak sygnalow w tej kategorii",
                        style = MaterialTheme.typography.titleSmall,
                        color = BravexoTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Skaner automatycznie zapisuje realne ruchy on-chain (Graduation, Breakout, Fresh Runner, Migrated). Mozesz tez dodac wlasny callout z notatka.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                }
            }
        } else {
            items(items = filteredCallouts, key = { it.id }) { callout ->
                val liveToken = tokensByMint[callout.mint]
                CalloutCard(
                    callout = callout,
                    liveToken = liveToken,
                    quickBuySol = quickBuySol,
                    onOpenChart = { onOpenChart(callout.mint) },
                    onQuickBuy = {
                        val target = liveToken ?: TokenEntity(
                            mint = callout.mint,
                            name = callout.name,
                            symbol = callout.symbol,
                            imageUri = callout.imageUri,
                            marketCapUsd = callout.liveMcapUsd
                        )
                        onQuickBuy(target)
                    },
                    onDelete = { onDeleteCallout(callout.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddManualCalloutDialog(
            tokens = availableTokens.take(40),
            onConfirm = { token, note ->
                onAddManualCallout(token, note)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun CalloutKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, cornerRadius = 14.dp, contentPadding = 10.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            color = BravexoTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MonoMetricMedium,
            fontSize = 14.sp,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalloutCard(
    callout: CalloutEntity,
    liveToken: TokenEntity?,
    quickBuySol: Double,
    onOpenChart: () -> Unit,
    onQuickBuy: () -> Unit,
    onDelete: () -> Unit
) {
    val liveMc = liveToken?.marketCapUsd?.takeIf { it > 0.0 } ?: callout.liveMcapUsd
    val peakMc = maxOf(callout.peakMcapUsd, liveMc, callout.callMcapUsd)
    val peakMult = if (callout.callMcapUsd > 0.0) peakMc / callout.callMcapUsd else 1.0
    val liveMult = if (callout.callMcapUsd > 0.0) liveMc / callout.callMcapUsd else 1.0

    val badgeColor = when (callout.category) {
        "MIGRATED" -> BravexoBuyGreen
        "GRADUATION" -> BravexoWarnAmber
        "BREAKOUT" -> BravexoIcePrimary
        "FRESH_RUNNER" -> BravexoIceLight
        else -> BravexoIceLight
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart),
        cornerRadius = 16.dp,
        borderColor = if (peakMult >= 2.0) BravexoBuyGreen.copy(alpha = 0.42f) else BravexoGlassBorder,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TokenAvatar(
                imageUri = liveToken?.imageUri?.ifBlank { callout.imageUri } ?: callout.imageUri,
                symbol = callout.symbol,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = callout.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = BravexoTextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .border(0.6.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = callout.category.replace('_', ' '),
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                Text(
                    text = BravexoFormat.formatTimestamp(callout.createdAtMillis),
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoTextMuted
                )
            }

            // Peak ATH Multiplier Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (peakMult >= 2.0) BravexoBuyGreenDim else BravexoWarnAmberDim,
                border = BorderStroke(
                    0.8.dp,
                    if (peakMult >= 2.0) BravexoBuyGreen.copy(alpha = 0.45f) else BravexoWarnAmber.copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = "ATH ${String.format(Locale.US, "%.2f", peakMult)}x",
                    style = MonoMetricMedium,
                    fontSize = 12.sp,
                    color = if (peakMult >= 2.0) BravexoBuyGreen else BravexoWarnAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (callout.isManual) {
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Usun callout",
                        tint = BravexoTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (callout.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = callout.note,
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Call MC -> Live MC -> Peak ATH
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BravexoMidnight)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CalloutMetricCol("Call MC", BravexoFormat.formatUsdCompact(callout.callMcapUsd), BravexoTextPrimary)
            CalloutMetricCol(
                "Live MC",
                "${BravexoFormat.formatUsdCompact(liveMc)} (${String.format(Locale.US, "%.2f", liveMult)}x)",
                if (liveMult >= 1.0) BravexoBuyGreen else BravexoSellRose
            )
            CalloutMetricCol("Peak MC", BravexoFormat.formatUsdCompact(peakMc), BravexoIceLight)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenChart,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BravexoGlassBorderBright),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Rounded.CandlestickChart, contentDescription = null, tint = BravexoIceLight, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Chart", color = BravexoIceLight, fontSize = 12.sp)
            }
            Button(
                onClick = onQuickBuy,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BravexoBuyGreen, contentColor = BravexoBgDeep),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Quick Buy ${quickBuySol} SOL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CalloutMetricCol(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 9.sp, color = BravexoTextMuted)
        Text(value, style = MonoMetricSmall, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun AddManualCalloutDialog(
    tokens: List<TokenEntity>,
    onConfirm: (TokenEntity, String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedToken by remember { mutableStateOf(tokens.firstOrNull()) }
    var note by remember { mutableStateOf("") }

    val matching = remember(tokens, search) {
        if (search.isBlank()) tokens.take(6)
        else tokens.filter {
            it.symbol.contains(search, true) || it.name.contains(search, true) || it.mint.contains(search, true)
        }.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BravexoGlassFillElevated,
        title = { Text("Nowy Callout", color = BravexoTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Filtruj token") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoIcePrimary,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matching.forEach { tok ->
                        FilterPillChip(
                            label = tok.symbol,
                            selected = selectedToken?.mint == tok.mint,
                            onClick = { selectedToken = tok }
                        )
                    }
                }
                selectedToken?.let {
                    Text(
                        text = "Wybrany: ${it.symbol} (${BravexoFormat.formatUsdCompact(it.marketCapUsd)})",
                        style = MonoMetricSmall,
                        color = BravexoIceLight
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Teza / notatka tradera") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoIcePrimary,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedToken?.let { onConfirm(it, note) } },
                enabled = selectedToken != null,
                colors = ButtonDefaults.buttonColors(containerColor = BravexoIcePrimary, contentColor = BravexoBgDeep)
            ) {
                Text("Zapisz Callout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}
