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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.TokenEntity
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.DisplayCurrency
import com.example.domain.model.LaunchpadFilter
import com.example.domain.model.TrenchesCategory
import com.example.domain.model.TrenchesSortMode
import com.example.ui.components.BondingCurveProgressBar
import com.example.ui.components.BravexoFormat
import com.example.ui.components.CircularCurveTokenAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.LaunchpadBadge
import com.example.ui.components.ProFilterStudioSheet
import com.example.ui.components.SocialAndAuditStrip
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.launchpadAccentColor
import java.util.Locale

@Composable
fun TrenchesScreen(
    selectedCategory: TrenchesCategory,
    tokens: List<TokenEntity>,
    filterState: CategoryFilterState,
    launchpadCounts: Map<String, Int>,
    presets: List<FilterPresetEntity>,
    quickBuySol: Double,
    solPriceUsd: Double = 180.0,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    isSyncing: Boolean,
    scrollResetCounter: Int,
    onCategorySelected: (TrenchesCategory) -> Unit,
    onFilterChanged: ((CategoryFilterState) -> CategoryFilterState) -> Unit,
    onToggleLaunchpad: (LaunchpadFilter) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (FilterPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onOpenChart: (TokenEntity) -> Unit,
    onQuickBuy: (TokenEntity) -> Unit,
    onTriggerSync: () -> Unit
) {
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    var showFilterStudio by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    LaunchedEffect(scrollResetCounter, selectedCategory) {
        listState.scrollToItem(0)
    }

    val categoryPresets = remember(presets, selectedCategory) {
        presets.filter { it.category == selectedCategory.key }
    }
    val activeFilterCount = remember(filterState) { filterState.activeFilterCount() }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("trenches_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Cyber-Glass 3-Category Pulse Switcher
        item(key = "category_switcher", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xD4071226))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(BravexoBrandBlue.copy(alpha = 0.55f), BravexoBrandTeal.copy(alpha = 0.55f))),
                        RoundedCornerShape(16.dp)
                    )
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
                    val accent = when (cat) {
                        TrenchesCategory.NEW_PAIRS -> BravexoBrandTeal
                        TrenchesCategory.ALMOST_BONDED -> BravexoWarnAmber
                        TrenchesCategory.MIGRATED -> BravexoBuyGreen
                    }
                    val label = when (cat) {
                        TrenchesCategory.NEW_PAIRS -> strings.trenchesNewPairs
                        TrenchesCategory.ALMOST_BONDED -> strings.trenchesFinalStretch
                        TrenchesCategory.MIGRATED -> strings.trenchesMigrated
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.28f), BravexoBrandBlue.copy(alpha = 0.22f))
                                ) else Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.Transparent)
                                )
                            )
                            .border(
                                width = 0.9.dp,
                                color = if (selected) accent.copy(alpha = 0.85f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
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
                            tint = if (selected) accent else BravexoTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Multi-Launchpad Live Selector Strip (Pump.fun, LetsBonk, LaunchLab, Meteora DBC, Moonshot, Believe, Boop, DEX)
        item(key = "launchpad_strip", contentType = "launchpads") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LaunchpadFilter.entries.forEach { lp ->
                    val isAll = lp == LaunchpadFilter.ALL
                    val selected = if (isAll) {
                        filterState.selectedLaunchpads.isEmpty()
                    } else {
                        lp.key in filterState.selectedLaunchpads
                    }
                    val accent = if (isAll) BravexoBrandTeal else launchpadAccentColor(lp.key)
                    val count = launchpadCounts[lp.key] ?: 0
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) accent.copy(alpha = 0.22f) else BravexoGlassFill)
                            .border(
                                width = 0.95.dp,
                                color = if (selected) accent else BravexoGlassBorder,
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { onToggleLaunchpad(lp) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("launchpad_chip_${lp.key}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = if (isAll) "All" else lp.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary
                        )
                        if (count > 0) {
                            Text(
                                text = "$count",
                                style = MonoMetricSmall,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // 3. Search + Pro Filter Studio Trigger + Quick Sort Pill
        item(key = "filter_bar", contentType = "filter_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                                text = strings.trenchesSearchPlaceholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onFilterChanged { it.copy(searchQuery = "") } },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Wyczysc",
                                        tint = BravexoTextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = BravexoTextPrimary),
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BravexoBrandTeal,
                            unfocusedBorderColor = BravexoGlassBorder,
                            focusedContainerColor = BravexoGlassFill,
                            unfocusedContainerColor = BravexoGlassFill
                        )
                    )

                    // Quick Sort Cycler
                    Surface(
                        onClick = {
                            val entries = TrenchesSortMode.entries
                            val next = entries[(entries.indexOf(filterState.sortMode) + 1) % entries.size]
                            onFilterChanged { it.copy(sortMode = next) }
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("trenches_quick_sort"),
                        shape = RoundedCornerShape(13.dp),
                        color = if (filterState.sortMode != TrenchesSortMode.DEFAULT) BravexoBrandBlue.copy(alpha = 0.22f) else BravexoGlassFill,
                        border = BorderStroke(
                            1.dp,
                            if (filterState.sortMode != TrenchesSortMode.DEFAULT) BravexoBrandBlue else BravexoGlassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Sortuj",
                                tint = BravexoIceLight,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (filterState.sortMode == TrenchesSortMode.DEFAULT) "Sort" else filterState.sortMode.label.take(6),
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BravexoTextPrimary
                            )
                        }
                    }

                    // Pro Filter Studio Button with Active Badge
                    Surface(
                        onClick = { showFilterStudio = true },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("trenches_filter_toggle"),
                        shape = RoundedCornerShape(13.dp),
                        color = if (activeFilterCount > 0) BravexoBrandTeal.copy(alpha = 0.24f) else BravexoGlassFill,
                        border = BorderStroke(
                            1.dp,
                            if (activeFilterCount > 0) BravexoBrandTeal else BravexoGlassBorderBright
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Otworz Pro Filter Studio",
                                tint = if (activeFilterCount > 0) BravexoBrandTeal else BravexoIceLight,
                                modifier = Modifier.size(21.dp)
                            )
                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 4.dp)
                                        .clip(CircleShape)
                                        .background(BravexoBrandTeal)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "$activeFilterCount",
                                        style = MonoMetricSmall,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BravexoBgDeep
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Saved Filter Presets Row (Room persisted)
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
                                border = BorderStroke(0.8.dp, BravexoBrandTeal.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onApplyPreset(preset) }
                                        .padding(start = 9.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 11.sp,
                                        color = BravexoIceLight
                                    )
                                    IconButton(
                                        onClick = { onDeletePreset(preset.id) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Usun preset",
                                            tint = BravexoTextMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Empty / Syncing State or Live Token Feed
        if (tokens.isEmpty()) {
            item(key = "empty_trenches", contentType = "empty") {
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
                                color = BravexoBrandTeal,
                                strokeWidth = 2.6.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Laczenie ze strumieniem live Solana...",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Pump.fun, LetsBonk, LaunchLab, Meteora DBC, Moonshot — 100% realne dane.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        } else {
                            Text(
                                text = strings.trenchesNoTokensTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.trenchesNoTokensBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (activeFilterCount > 0) {
                                    OutlinedButton(
                                        onClick = { onFilterChanged { CategoryFilterState() } },
                                        border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Text(strings.trenchesResetFilters, color = BravexoSellRose, fontSize = 12.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onTriggerSync,
                                    border = BorderStroke(1.dp, BravexoBrandTeal),
                                    shape = RoundedCornerShape(11.dp)
                                ) {
                                    Text(strings.trenchesSyncNow, color = BravexoBrandTeal, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(
                items = tokens,
                key = { it.mint },
                contentType = { "token_card" }
            ) { token ->
                TrenchesTokenCard(
                    token = token,
                    quickBuySol = quickBuySol,
                    solPriceUsd = solPriceUsd,
                    displayCurrency = displayCurrency,
                    onOpenChart = { onOpenChart(token) },
                    onQuickBuy = { onQuickBuy(token) }
                )
            }
        }
    }

    if (showFilterStudio) {
        ProFilterStudioSheet(
            category = selectedCategory,
            currentFilter = filterState,
            presets = categoryPresets,
            onApplyFilter = { next -> onFilterChanged { next } },
            onSavePresetClick = { draft ->
                onFilterChanged { draft }
                showSavePresetDialog = true
            },
            onApplyPreset = onApplyPreset,
            onDeletePreset = onDeletePreset,
            onDismiss = { showFilterStudio = false }
        )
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
                        focusedBorderColor = BravexoBrandTeal,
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
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep)
                ) {
                    Text("Zapisz", fontWeight = FontWeight.Bold)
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
fun TrenchesTokenCard(
    token: TokenEntity,
    quickBuySol: Double,
    solPriceUsd: Double = 180.0,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    onOpenChart: () -> Unit,
    onQuickBuy: () -> Unit
) {
    val qbLabel = if (displayCurrency == DisplayCurrency.USD) {
        BravexoFormat.formatUsdCompact(quickBuySol * solPriceUsd)
    } else {
        if (quickBuySol >= 1.0) "${quickBuySol.toInt()} SOL" else "$quickBuySol SOL"
    }
    val volLabel = if (displayCurrency == DisplayCurrency.USD) {
        val volUsd = if (token.volume24hUsd > 0.0) token.volume24hUsd else token.volumeSol * solPriceUsd
        "V ${BravexoFormat.formatUsdCompact(volUsd)}"
    } else {
        "V ${String.format(Locale.US, "%.1f", token.volumeSol)} SOL"
    }
    val lpAccent = launchpadAccentColor(token.launchpad)
    val totalTxns = token.buyCount + token.sellCount
    val buyRatio = if (totalTxns > 0) (token.buyCount.toFloat() / totalTxns.toFloat()).coerceIn(0.08f, 0.92f) else 0.5f

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart)
            .testTag("token_card_${token.symbol}"),
        cornerRadius = 18.dp,
        borderColor = when {
            token.isMigrated -> BravexoBuyGreen.copy(alpha = 0.42f)
            token.bondingCurveProgress >= 65.0 -> BravexoWarnAmber.copy(alpha = 0.48f)
            else -> lpAccent.copy(alpha = 0.34f)
        },
        contentPadding = 12.dp
    ) {
        // Row 1: Circular Ring Avatar + Ticker / Launchpad / Socials + MCap / Volume
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularCurveTokenAvatar(
                imageUri = token.imageUri,
                symbol = token.symbol,
                launchpad = token.launchpad,
                progressPercent = token.bondingCurveProgress,
                isMigrated = token.isMigrated,
                size = 50.dp
            )
            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = token.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LaunchpadBadge(launchpadKey = token.launchpad)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BravexoMidnight)
                            .border(0.6.dp, BravexoGlassBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = BravexoFormat.formatAge(token.createdAtMillis),
                            style = MonoMetricSmall,
                            fontSize = 9.5.sp,
                            color = BravexoBrandTeal
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = token.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    SocialAndAuditStrip(
                        twitter = token.twitter,
                        website = token.website,
                        telegram = token.telegram,
                        mintAuthDisabled = token.mintAuthDisabled,
                        freezeAuthDisabled = token.freezeAuthDisabled,
                        isVerified = token.isVerified
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BravexoFormat.formatUsdCompact(token.marketCapUsd),
                    style = MonoMetricMedium,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoTextPrimary
                )
                Text(
                    text = volLabel,
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoIceLight
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        // Row 2: Pro On-Chain Telemetry Strip (Liquidity, Holders, Top10%, Organic, Txns B/S)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x99050D1E))
                .border(0.6.dp, BravexoGlassBorder.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = BravexoBrandBlue, modifier = Modifier.size(11.dp))
                Text(
                    text = if (token.liquidityUsd > 0.0) BravexoFormat.formatUsdCompact(token.liquidityUsd) else "-",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoTextSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.Group, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(11.dp))
                Text(
                    text = if (token.holderCount > 0) BravexoFormat.formatCountCompact(token.holderCount) else "-",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoTextSecondary
                )
            }
            if (token.topHoldersPercent > 0.0) {
                val topColor = if (token.topHoldersPercent > 30.0) BravexoSellRose else BravexoBuyGreen
                Text(
                    text = "T10 ${String.format(Locale.US, "%.0f", token.topHoldersPercent)}%",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = topColor
                )
            }
            if (token.organicScore > 0.0) {
                Text(
                    text = "ORG ${token.organicScore.toInt()}",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoIceLight
                )
            }
            // Mini Buy / Sell Pressure Bar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${token.buyCount}/${token.sellCount}",
                    style = MonoMetricSmall,
                    fontSize = 9.sp,
                    color = BravexoTextMuted
                )
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(BravexoSellRose.copy(alpha = 0.7f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(buyRatio)
                            .height(4.dp)
                            .background(BravexoBuyGreen)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row 3: Bonding Curve Progress Bar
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
                text = if (token.isMigrated) "MIGRATED" else "${String.format(Locale.US, "%.1f", token.bondingCurveProgress)}%",
                style = MonoMetricSmall,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    token.isMigrated -> BravexoBuyGreen
                    token.bondingCurveProgress >= 65.0 -> BravexoWarnAmber
                    else -> BravexoBrandTeal
                }
            )
        }

        Spacer(modifier = Modifier.height(9.dp))

        // Row 4: Tactile Chart & Neon Quick Buy Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenChart,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shape = RoundedCornerShape(11.dp),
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(BravexoBuyGreen, BravexoBrandTeal)
                        )
                    )
                    .clickable(onClick = onQuickBuy),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = BravexoBgDeep,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Buy $qbLabel",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoBgDeep,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
