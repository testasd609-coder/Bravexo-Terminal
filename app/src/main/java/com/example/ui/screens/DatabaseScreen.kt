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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.local.dao.DatabaseStatsSnapshot
import com.example.data.local.entity.TokenEntity
import com.example.domain.model.DatabaseAgeFilter
import com.example.domain.model.DatabaseSortMode
import com.example.domain.model.DatabaseStatusFilter
import com.example.domain.model.LaunchpadFilter
import com.example.ui.DatabaseQueryParams
import com.example.ui.components.BravexoFormat
import com.example.ui.components.CircularCurveTokenAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.LaunchpadBadge
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.SocialAndAuditStrip
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.launchpadAccentColor
import java.util.Locale
import kotlin.math.ceil

@Composable
fun DatabaseScreen(
    stats: DatabaseStatsSnapshot,
    params: DatabaseQueryParams,
    tokens: List<TokenEntity>,
    totalMatches: Int,
    isSyncing: Boolean,
    lastSyncStatus: String,
    quickBuySol: Double,
    scrollResetCounter: Int,
    onUpdateParams: ((DatabaseQueryParams) -> DatabaseQueryParams) -> Unit,
    onTriggerDeepSync: () -> Unit,
    onOpenChart: (TokenEntity) -> Unit,
    onQuickBuy: (TokenEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    val totalPages = ceil(totalMatches.toDouble() / params.pageSize.toDouble()).toInt().coerceAtLeast(1)

    LaunchedEffect(scrollResetCounter, params.page) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("database_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Holographic Vault Hero Banner
        item(key = "db_header", contentType = "hero") {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentStart = BravexoBrandBlue,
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
                                .background(Brush.linearGradient(listOf(BravexoBrandBlue, BravexoBrandTeal))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = BravexoBgDeep,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.dbTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = lastSyncStatus,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                color = BravexoBrandTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onTriggerDeepSync,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("sync_deep_index_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoBrandTeal,
                            contentColor = BravexoBgDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                color = BravexoBgDeep,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.dbDeepSyncBtn, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2x2 Glowing KPI Tiles
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DatabaseStatTile(
                            title = "Zapisane Tokeny",
                            value = "${stats.totalCount}",
                            subtitle = "Multi-Launchpad .db",
                            accent = BravexoBrandTeal,
                            modifier = Modifier.weight(1f)
                        )
                        DatabaseStatTile(
                            title = "Weterani OG",
                            value = "${stats.og10mCount} / ${stats.vet6mCount}",
                            subtitle = "10m+ OG / 6m+",
                            accent = BravexoWarnAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DatabaseStatTile(
                            title = "Swieze <24h",
                            value = "${stats.fresh24hCount}",
                            subtitle = "Live indeksator",
                            accent = BravexoBrandBlue,
                            modifier = Modifier.weight(1f)
                        )
                        DatabaseStatTile(
                            title = "DEX / Curve",
                            value = "${stats.migratedCount} / ${stats.bondingCount}",
                            subtitle = "Migrated vs Bonding",
                            accent = BravexoBuyGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Live Search Input
        item(key = "db_search", contentType = "search") {
            OutlinedTextField(
                value = params.searchQuery,
                onValueChange = { q -> onUpdateParams { it.copy(searchQuery = q, page = 0) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("database_search_input"),
                placeholder = {
                    Text(
                        "Szukaj po nazwie, tickerze lub adresie mint...",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextMuted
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
                    if (params.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onUpdateParams { it.copy(searchQuery = "", page = 0) } }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Wyczysc",
                                tint = BravexoTextMuted,
                                modifier = Modifier.size(16.dp)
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
        }

        // Launchpad + Age + Status/Sort Filters
        item(key = "db_filters", contentType = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Multi-Launchpad Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LaunchpadFilter.entries.forEach { lp ->
                        val accent = if (lp == LaunchpadFilter.ALL) BravexoBrandTeal else launchpadAccentColor(lp.key)
                        FilterPillChip(
                            label = if (lp == LaunchpadFilter.ALL) "All Launchpads" else lp.label,
                            selected = params.launchpadFilter == lp,
                            accent = accent,
                            onClick = { onUpdateParams { it.copy(launchpadFilter = lp, page = 0) } }
                        )
                    }
                }

                // Age Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DatabaseAgeFilter.entries.forEach { age ->
                        FilterPillChip(
                            label = age.label,
                            selected = params.ageFilter == age,
                            accent = BravexoAuroraViolet,
                            onClick = { onUpdateParams { it.copy(ageFilter = age, page = 0) } }
                        )
                    }
                }

                // Status + Sort Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DatabaseStatusFilter.entries.forEach { st ->
                        FilterPillChip(
                            label = st.label,
                            selected = params.statusFilter == st,
                            accent = BravexoBuyGreen,
                            onClick = { onUpdateParams { it.copy(statusFilter = st, page = 0) } }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(18.dp)
                            .background(BravexoGlassBorder)
                    )
                    DatabaseSortMode.entries.forEach { sort ->
                        FilterPillChip(
                            label = sort.label,
                            selected = params.sortMode == sort,
                            accent = BravexoIceLight,
                            onClick = { onUpdateParams { it.copy(sortMode = sort, page = 0) } }
                        )
                    }
                }
            }
        }

        // Match count + Pagination Summary
        item(key = "db_count_row", contentType = "meta") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wyniki: $totalMatches tokenow",
                    style = MonoMetricSmall,
                    color = BravexoTextSecondary
                )
                Text(
                    text = "Strona ${params.page + 1} / $totalPages",
                    style = MonoMetricSmall,
                    color = BravexoBrandTeal
                )
            }
        }

        // Token List
        if (tokens.isEmpty()) {
            item(key = "db_empty", contentType = "empty") {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                    Text(
                        text = "Brak pasujacych tokenow w lokalnej bazie.",
                        style = MaterialTheme.typography.titleSmall,
                        color = BravexoTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kliknij Deep Sync aby pobrac aktualne tokeny OG oraz live ze wszystkich launchpadow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                }
            }
        } else {
            items(
                items = tokens,
                key = { it.mint },
                contentType = { "db_token" }
            ) { token ->
                DatabaseTokenRow(
                    token = token,
                    quickBuySol = quickBuySol,
                    onOpenChart = { onOpenChart(token) },
                    onQuickBuy = { onQuickBuy(token) }
                )
            }
        }

        // Pagination Controls
        item(key = "db_pagination", contentType = "pagination") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (params.page > 0) onUpdateParams { it.copy(page = it.page - 1) }
                    },
                    enabled = params.page > 0,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, BravexoGlassBorderBright)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Poprzednia", fontSize = 12.sp)
                }

                Text(
                    text = "${params.page + 1} / $totalPages",
                    style = MonoMetricMedium,
                    color = BravexoBrandTeal
                )

                OutlinedButton(
                    onClick = {
                        if (params.page + 1 < totalPages) onUpdateParams { it.copy(page = it.page + 1) }
                    },
                    enabled = params.page + 1 < totalPages,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, BravexoGlassBorderBright)
                ) {
                    Text("Nastepna", fontSize = 12.sp)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun DatabaseStatTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0x9E061024))
            .border(0.8.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            color = BravexoTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MonoMetricLarge,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 9.5.sp,
            color = BravexoTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FilterPillChip(
    label: String,
    selected: Boolean,
    accent: Color = BravexoIcePrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else BravexoGlassFill)
            .border(
                width = 0.9.dp,
                color = if (selected) accent else BravexoGlassBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun DatabaseTokenRow(
    token: TokenEntity,
    quickBuySol: Double,
    onOpenChart: () -> Unit,
    onQuickBuy: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart),
        cornerRadius = 15.dp,
        borderColor = launchpadAccentColor(token.launchpad).copy(alpha = 0.28f),
        contentPadding = 10.dp
    ) {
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
                size = 44.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = token.symbol,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        maxLines = 1
                    )
                    LaunchpadBadge(launchpadKey = token.launchpad)
                    Text(
                        text = BravexoFormat.formatAge(token.createdAtMillis),
                        style = MonoMetricSmall,
                        fontSize = 9.5.sp,
                        color = BravexoBrandTeal
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "${token.name} | ${BravexoFormat.shortenAddress(token.mint)}",
                        style = MonoMetricSmall,
                        fontSize = 9.5.sp,
                        color = BravexoTextMuted,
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BravexoTextPrimary
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", token.volumeSol)} SOL",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(7.dp))
            Surface(
                onClick = onOpenChart,
                shape = RoundedCornerShape(9.dp),
                color = BravexoMidnight,
                border = BorderStroke(0.8.dp, BravexoGlassBorderBright)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CandlestickChart,
                    contentDescription = "Wykres ${token.symbol}",
                    tint = BravexoIceLight,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(BravexoBuyGreen, BravexoBrandTeal)))
                    .clickable(onClick = onQuickBuy)
                    .padding(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Quick Buy ${token.symbol} za $quickBuySol SOL",
                    tint = BravexoBgDeep,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
