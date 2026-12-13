package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.TokenEntity
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.TrenchesCategory
import com.example.ui.components.BondingCurveProgressBar
import com.example.ui.components.BravexoFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.TokenAvatar
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun TrenchesScreen(
    selectedCategory: TrenchesCategory,
    tokens: List<TokenEntity>,
    filterState: CategoryFilterState,
    presets: List<FilterPresetEntity>,
    quickBuySol: Double,
    isSyncing: Boolean,
    scrollResetCounter: Int,
    onCategorySelected: (TrenchesCategory) -> Unit,
    onFilterChanged: ((CategoryFilterState) -> CategoryFilterState) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (FilterPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onOpenChart: (TokenEntity) -> Unit,
    onQuickBuy: (TokenEntity) -> Unit,
    onTriggerSync: () -> Unit
) {
    val listState = rememberLazyListState()
    var filtersExpanded by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    var minMcText by remember(selectedCategory, filterState.minMcapUsd) {
        mutableStateOf(filterState.minMcapUsd?.toLong()?.toString().orEmpty())
    }
    var maxMcText by remember(selectedCategory, filterState.maxMcapUsd) {
        mutableStateOf(filterState.maxMcapUsd?.toLong()?.toString().orEmpty())
    }
    var minVolText by remember(selectedCategory, filterState.minVolumeSol) {
        mutableStateOf(filterState.minVolumeSol?.toString().orEmpty())
    }

    LaunchedEffect(scrollResetCounter, selectedCategory) {
        listState.scrollToItem(0)
    }

    val categoryPresets = remember(presets, selectedCategory) {
        presets.filter { it.category == selectedCategory.key }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("trenches_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 3-Category Segmented Switcher
        item(key = "category_switcher") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BravexoGlassFill)
                    .border(1.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TrenchesCategory.entries.forEach { cat ->
                    val selected = cat == selectedCategory
                    val icon = when (cat) {
                        TrenchesCategory.NEW_PAIRS -> Icons.Rounded.LocalFireDepartment
                        TrenchesCategory.ALMOST_BONDED -> Icons.Rounded.RocketLaunch
                        TrenchesCategory.MIGRATED -> Icons.Rounded.Verified
                    }
                    val label = when (cat) {
                        TrenchesCategory.NEW_PAIRS -> "New Pairs"
                        TrenchesCategory.ALMOST_BONDED -> "Bonded 65%+"
                        TrenchesCategory.MIGRATED -> "Migrated"
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BravexoIcePrimary.copy(alpha = 0.22f) else BravexoBgDeep.copy(alpha = 0.35f))
                            .border(
                                width = 0.8.dp,
                                color = if (selected) BravexoIcePrimary else BravexoGlassBorder.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onCategorySelected(cat) }
                            .padding(vertical = 9.dp, horizontal = 4.dp)
                            .testTag("trenches_cat_${cat.key.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) BravexoIceLight else BravexoTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            color = if (selected) BravexoIceLight else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Compact Search + Filter Toggle Bar
        item(key = "filter_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = filterState.searchQuery,
                        onValueChange = { q -> onFilterChanged { it.copy(searchQuery = q) } },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trenches_search_input"),
                        placeholder = {
                            Text(
                                text = "Szukaj ticker, nazwe lub mint...",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BravexoIcePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onFilterChanged { it.copy(searchQuery = "") } },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Wyczysc wyszukiwanie",
                                        tint = BravexoTextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = BravexoTextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BravexoIcePrimary,
                            unfocusedBorderColor = BravexoGlassBorder,
                            focusedContainerColor = BravexoGlassFill,
                            unfocusedContainerColor = BravexoGlassFill
                        )
                    )

                    val hasActiveNumericFilter = filterState.minMcapUsd != null ||
                        filterState.maxMcapUsd != null ||
                        filterState.minVolumeSol != null

                    Surface(
                        onClick = { filtersExpanded = !filtersExpanded },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("trenches_filter_toggle"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (filtersExpanded || hasActiveNumericFilter) BravexoIcePrimary.copy(alpha = 0.2f) else BravexoGlassFill,
                        border = BorderStroke(
                            1.dp,
                            if (filtersExpanded || hasActiveNumericFilter) BravexoIcePrimary else BravexoGlassBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filtry kategorii",
                                tint = if (filtersExpanded || hasActiveNumericFilter) BravexoIceLight else BravexoTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Saved Filter Presets Row (Room persisted)
                if (categoryPresets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryPresets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BravexoGlassFillElevated,
                                border = BorderStroke(0.8.dp, BravexoGlassBorderBright)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onApplyPreset(preset) }
                                        .padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BravexoIceLight
                                    )
                                    IconButton(
                                        onClick = { onDeletePreset(preset.id) },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Usun preset",
                                            tint = BravexoTextMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Expandable Independent Category Filter Panel
                AnimatedVisibility(visible = filtersExpanded) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filtry: ${selectedCategory.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoIceLight
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = {
                                        minMcText = ""
                                        maxMcText = ""
                                        minVolText = ""
                                        onFilterChanged { CategoryFilterState() }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Reset", fontSize = 11.sp, color = BravexoTextSecondary)
                                }
                                TextButton(
                                    onClick = { showSavePresetDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("save_filter_preset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        tint = BravexoIcePrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Zapisz preset", fontSize = 11.sp, color = BravexoIcePrimary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactNumericField(
                                label = "Min MC ($)",
                                value = minMcText,
                                onValueChange = { txt ->
                                    minMcText = txt
                                    onFilterChanged { it.copy(minMcapUsd = BondingCurveMath.parseNumericInput(txt)) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CompactNumericField(
                                label = "Max MC ($)",
                                value = maxMcText,
                                onValueChange = { txt ->
                                    maxMcText = txt
                                    onFilterChanged { it.copy(maxMcapUsd = BondingCurveMath.parseNumericInput(txt)) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CompactNumericField(
                                label = "Min Vol (SOL)",
                                value = minVolText,
                                onValueChange = { txt ->
                                    minVolText = txt
                                    onFilterChanged { it.copy(minVolumeSol = BondingCurveMath.parseNumericInput(txt)) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Empty / Syncing State
        if (tokens.isEmpty()) {
            item(key = "empty_trenches") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 24.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                color = BravexoIcePrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Laczenie ze strumieniem live Pump.fun...",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Nowe pary i transakcje pojawia sie automatycznie bez symulacji.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        } else {
                            Text(
                                text = "Brak par spelniajacych filtry",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Zmien kryteria filtrowania lub odswiez indeks Pump.fun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onTriggerSync,
                                border = BorderStroke(1.dp, BravexoIcePrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Odswiez indeks live", color = BravexoIceLight, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        } else {
            items(items = tokens, key = { it.mint }) { token ->
                TrenchesTokenCard(
                    token = token,
                    quickBuySol = quickBuySol,
                    onOpenChart = { onOpenChart(token) },
                    onQuickBuy = { onQuickBuy(token) }
                )
            }
        }
    }

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = BravexoGlassFillElevated,
            title = { Text("Zapisz preset filtra", color = BravexoTextPrimary) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Nazwa presetu") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoIcePrimary,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            onSavePreset(presetNameInput)
                            presetNameInput = ""
                            showSavePresetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoIcePrimary, contentColor = BravexoBgDeep)
                ) {
                    Text("Zapisz")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Anuluj", color = BravexoTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun CompactNumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MonoMetricSmall.copy(color = BravexoTextPrimary),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BravexoIcePrimary,
            unfocusedBorderColor = BravexoGlassBorder,
            focusedContainerColor = BravexoMidnight,
            unfocusedContainerColor = BravexoMidnight
        )
    )
}

@Composable
fun TrenchesTokenCard(
    token: TokenEntity,
    quickBuySol: Double,
    onOpenChart: () -> Unit,
    onQuickBuy: () -> Unit
) {
    val qbLabel = if (quickBuySol >= 1.0) "${quickBuySol.toInt()} SOL" else "$quickBuySol SOL"

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart)
            .testTag("token_card_${token.symbol}"),
        cornerRadius = 16.dp,
        borderColor = if (token.isMigrated) BravexoBuyGreen.copy(alpha = 0.35f)
        else if (token.bondingCurveProgress >= 65.0) BravexoWarnAmber.copy(alpha = 0.42f)
        else BravexoGlassBorder,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TokenAvatar(
                imageUri = token.imageUri,
                symbol = token.symbol,
                size = 44.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = token.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BravexoMidnight,
                        border = BorderStroke(0.6.dp, BravexoGlassBorder)
                    ) {
                        Text(
                            text = BravexoFormat.formatAge(token.createdAtMillis),
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            color = BravexoIceLight,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (token.isMigrated) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BravexoBuyGreenDim
                        ) {
                            Text(
                                text = "DEX",
                                style = MonoMetricSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = BravexoBuyGreen,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = token.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BravexoFormat.formatUsdCompact(token.marketCapUsd),
                    style = MonoMetricMedium,
                    color = BravexoTextPrimary
                )
                Text(
                    text = "Vol ${String.format(Locale.US, "%.1f", token.volumeSol)} SOL",
                    style = MonoMetricSmall,
                    color = BravexoTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bonding Curve Progress Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BondingCurveProgressBar(
                progressPercent = token.bondingCurveProgress,
                isMigrated = token.isMigrated,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (token.isMigrated) "100% MIGRATED" else "${String.format(Locale.US, "%.1f", token.bondingCurveProgress)}%",
                style = MonoMetricSmall,
                fontSize = 10.sp,
                color = if (token.isMigrated) BravexoBuyGreen
                else if (token.bondingCurveProgress >= 65.0) BravexoWarnAmber
                else BravexoIceLight
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons: Chart & Quick Buy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenChart,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BravexoGlassBorderBright),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CandlestickChart,
                    contentDescription = null,
                    tint = BravexoIceLight,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Chart", color = BravexoIceLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onQuickBuy,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BravexoBuyGreen,
                    contentColor = BravexoBgDeep
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Buy $qbLabel", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
