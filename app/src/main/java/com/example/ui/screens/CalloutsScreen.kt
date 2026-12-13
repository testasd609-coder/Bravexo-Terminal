package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Campaign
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.TokenEntity
import com.example.ui.components.BravexoFormat
import com.example.ui.components.CircularCurveTokenAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.LaunchpadBadge
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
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
        // Signal Radar Hero Card with Circular Hit-Rate Gauge
        item(key = "callout_hero", contentType = "hero") {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentStart = BravexoAuroraViolet,
                accentEnd = BravexoBrandTeal
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(BravexoAuroraViolet, BravexoBrandTeal))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = BravexoBgDeep,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Alpha Signal Radar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = "Auto-skaner on-chain + dziennik tez",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = BravexoTextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_callout_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoBrandTeal,
                            contentColor = BravexoBgDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Callout", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Circular 2x+ Hit Rate Gauge
                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 5.5.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = BravexoMidnight,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(BravexoBuyGreen, BravexoBrandTeal, BravexoBuyGreen)),
                                startAngle = -90f,
                                sweepAngle = (hitRate2x.coerceIn(0.0, 100.0) * 3.6).toFloat().coerceAtLeast(10f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${String.format(Locale.US, "%.0f", hitRate2x)}%",
                                style = MonoMetricMedium,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoBuyGreen
                            )
                            Text(
                                text = "2x HIT",
                                style = MonoMetricSmall,
                                fontSize = 7.5.sp,
                                color = BravexoTextMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CalloutKpiCard(
                            label = "Sr. Peak ATH",
                            value = "${String.format(Locale.US, "%.2f", avgMultiplier)}x",
                            accent = BravexoBrandTeal,
                            modifier = Modifier.weight(1f)
                        )
                        CalloutKpiCard(
                            label = "Top Performer",
                            value = topPerformer?.let { "${it.first.symbol} ${String.format(Locale.US, "%.1f", it.second)}x" } ?: "-",
                            accent = BravexoWarnAmber,
                            modifier = Modifier.weight(1.25f)
                        )
                    }
                }
            }
        }

        // Category Filter Pills
        item(key = "callout_filters", contentType = "filters") {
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
                        accent = BravexoBrandTeal,
                        onClick = { selectedFilter = key }
                    )
                }
            }
        }

        if (filteredCallouts.isEmpty()) {
            item(key = "callouts_empty", contentType = "empty") {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                    Text(
                        text = "Brak sygnalow w tej kategorii",
                        style = MaterialTheme.typography.titleSmall,
                        color = BravexoTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Skaner automatycznie zapisuje realne ruchy on-chain (Graduation, Breakout, Fresh Runner, Migrated). Mozesz tez dodac wlasny callout z teza.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                }
            }
        } else {
            items(
                items = filteredCallouts,
                key = { it.id },
                contentType = { "callout_card" }
            ) { callout ->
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
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0x9E061024))
            .border(0.8.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 9.5.sp,
            color = BravexoTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MonoMetricMedium,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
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
        "BREAKOUT" -> BravexoBrandBlue
        "FRESH_RUNNER" -> BravexoBrandTeal
        else -> BravexoAuroraViolet
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart),
        cornerRadius = 17.dp,
        borderColor = if (peakMult >= 2.0) BravexoBuyGreen.copy(alpha = 0.48f) else badgeColor.copy(alpha = 0.35f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularCurveTokenAvatar(
                imageUri = liveToken?.imageUri?.ifBlank { callout.imageUri } ?: callout.imageUri,
                symbol = callout.symbol,
                launchpad = liveToken?.launchpad ?: "pump.fun",
                progressPercent = liveToken?.bondingCurveProgress ?: 100.0,
                isMigrated = liveToken?.isMigrated ?: (callout.category == "MIGRATED"),
                size = 46.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = callout.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                    if (liveToken != null) {
                        LaunchpadBadge(launchpadKey = liveToken.launchpad)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .border(0.6.dp, badgeColor.copy(alpha = 0.48f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = callout.category.replace('_', ' '),
                            style = MonoMetricSmall,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                Text(
                    text = BravexoFormat.formatTimestamp(callout.createdAtMillis),
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoTextMuted
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (peakMult >= 2.0) BravexoBuyGreenDim else BravexoWarnAmberDim,
                border = BorderStroke(
                    0.9.dp,
                    if (peakMult >= 2.0) BravexoBuyGreen.copy(alpha = 0.55f) else BravexoWarnAmber.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = "ATH ${String.format(Locale.US, "%.2f", peakMult)}x",
                    style = MonoMetricMedium,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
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
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = callout.note,
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(9.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0x9E050D1E))
                .border(0.6.dp, BravexoGlassBorder.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CalloutMetricCol("Call MC", BravexoFormat.formatUsdCompact(callout.callMcapUsd), BravexoTextPrimary)
            CalloutMetricCol(
                "Live MC",
                "${BravexoFormat.formatUsdCompact(liveMc)} (${String.format(Locale.US, "%.2f", liveMult)}x)",
                if (liveMult >= 1.0) BravexoBuyGreen else BravexoSellRose
            )
            CalloutMetricCol("Peak MC", BravexoFormat.formatUsdCompact(peakMc), BravexoBrandTeal)
        }

        Spacer(modifier = Modifier.height(9.dp))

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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(BravexoBuyGreen, BravexoBrandTeal)))
                    .clickable(onClick = onQuickBuy),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = BravexoBgDeep, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Quick Buy ${quickBuySol} SOL", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = BravexoBgDeep)
                }
            }
        }
    }
}

@Composable
private fun CalloutMetricCol(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 9.sp, color = BravexoTextMuted)
        Text(value, style = MonoMetricSmall, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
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
                        focusedBorderColor = BravexoBrandTeal,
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
                            accent = BravexoBrandTeal,
                            onClick = { selectedToken = tok }
                        )
                    }
                }
                selectedToken?.let {
                    Text(
                        text = "Wybrany: ${it.symbol} (${BravexoFormat.formatUsdCompact(it.marketCapUsd)})",
                        style = MonoMetricSmall,
                        color = BravexoBrandTeal
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Teza / notatka tradera") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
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
                colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep)
            ) {
                Text("Zapisz Callout", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}
