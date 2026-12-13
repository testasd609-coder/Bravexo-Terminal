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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.CloudLeaderboardEntry
import com.example.domain.model.DisplayCurrency
import com.example.ui.components.BravexoFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

private enum class LeaderboardSortKey {
    TOTAL_PNL,
    REALIZED_PNL,
    WIN_RATE,
    EQUITY
}

private val GOLD_ACCENT = Color(0xFFF59E0B)
private val SILVER_ACCENT = Color(0xFFCBD5E1)
private val BRONZE_ACCENT = Color(0xFFD97706)

/**
 * Dedicated Global Earnings Leaderboards Tab (AppTab.LEADERBOARDS).
 * 100% real data streamed from Firestore /leaderboard synced by actual app users.
 */
@Composable
fun LeaderboardsScreen(
    entries: List<CloudLeaderboardEntry>,
    currentUserUid: String,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency,
    scrollResetCounter: Int,
    onSyncNow: () -> Unit
) {
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    var sortKey by remember { mutableStateOf(LeaderboardSortKey.TOTAL_PNL) }

    LaunchedEffect(scrollResetCounter, sortKey) {
        listState.scrollToItem(0)
    }

    val sortedEntries = remember(entries, sortKey) {
        when (sortKey) {
            LeaderboardSortKey.TOTAL_PNL -> entries.sortedWith(
                compareByDescending<CloudLeaderboardEntry> { it.totalPnlUsd }
                    .thenByDescending { it.realizedPnlSol }
                    .thenByDescending { it.closedTrades }
            )
            LeaderboardSortKey.REALIZED_PNL -> entries.sortedWith(
                compareByDescending<CloudLeaderboardEntry> { it.realizedPnlSol }
                    .thenByDescending { it.totalPnlUsd }
            )
            LeaderboardSortKey.WIN_RATE -> entries.sortedWith(
                compareByDescending<CloudLeaderboardEntry> { it.winRatePercent }
                    .thenByDescending { it.closedTrades }
                    .thenByDescending { it.totalPnlUsd }
            )
            LeaderboardSortKey.EQUITY -> entries.sortedWith(
                compareByDescending<CloudLeaderboardEntry> { it.totalPortfolioSol }
                    .thenByDescending { it.totalPnlUsd }
            )
        }
    }

    val myRankIndex = remember(sortedEntries, currentUserUid) {
        if (currentUserUid.isBlank()) -1
        else sortedEntries.indexOfFirst { it.userId == currentUserUid }
    }
    val myEntry = if (myRankIndex >= 0) sortedEntries[myRankIndex] else null
    val podiumEntries = remember(sortedEntries) { sortedEntries.take(3) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("leaderboards_screen_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. HERO HEADER + USER'S OWN LIVE RANK SUMMARY
        item(key = "lb_hero", contentType = "lb_hero") {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentStart = GOLD_ACCENT,
                accentEnd = BravexoBrandTeal,
                contentPadding = 15.dp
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(GOLD_ACCENT.copy(alpha = 0.28f), BravexoBrandBlue.copy(alpha = 0.22f))
                                    )
                                )
                                .border(1.dp, GOLD_ACCENT.copy(alpha = 0.72f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = GOLD_ACCENT,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.lbTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = "${entries.size} ${strings.lbRealTradersCount}  |  ${strings.lbSubtitle}",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.5.sp,
                                color = BravexoTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("leaderboards_sync_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = BravexoBrandTeal.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, BravexoBrandTeal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = strings.lbSyncBtn,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.lbSyncBtn,
                                style = MonoMetricSmall,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Current user's live standing card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BravexoBgDeep.copy(alpha = 0.72f))
                        .border(
                            0.9.dp,
                            if (myEntry != null) BravexoBrandTeal.copy(alpha = 0.55f) else BravexoGlassBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.lbYourRank.uppercase(Locale.US),
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                            color = BravexoBrandTeal
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (myRankIndex >= 0) "#${myRankIndex + 1} / ${sortedEntries.size}" else strings.lbUnranked,
                            style = MonoMetricLarge,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary
                        )
                    }
                    if (myEntry != null) {
                        val isPos = myEntry.totalPnlSol >= 0.0
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = BravexoFormat.formatSignedCurrencyAmount(myEntry.totalPnlSol, solPriceUsd, displayCurrency, 2),
                                style = MonoMetricMedium,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isPos) BravexoBuyGreen else BravexoSellRose
                            )
                            Text(
                                text = "${strings.lbEquityLabel} ${BravexoFormat.formatCurrencyAmount(myEntry.totalPortfolioSol, solPriceUsd, displayCurrency, 2)}  |  WR ${String.format(Locale.US, "%.0f", myEntry.winRatePercent)}%",
                                style = MonoMetricSmall,
                                fontSize = 9.5.sp,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. SORT PILLS
        item(key = "lb_sort_pills", contentType = "lb_sort") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val options = listOf(
                    LeaderboardSortKey.TOTAL_PNL to strings.lbSortTotalPnl,
                    LeaderboardSortKey.REALIZED_PNL to strings.lbSortRealized,
                    LeaderboardSortKey.WIN_RATE to strings.lbSortWinRate,
                    LeaderboardSortKey.EQUITY to strings.lbSortEquity
                )
                options.forEach { (key, label) ->
                    val selected = sortKey == key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (selected) BravexoBrandTeal.copy(alpha = 0.22f) else BravexoGlassFill
                            )
                            .border(
                                width = 0.9.dp,
                                color = if (selected) BravexoBrandTeal else BravexoGlassBorder,
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { sortKey = key }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("lb_sort_${key.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary
                        )
                    }
                }
            }
        }

        // 3. TOP-3 PODIUM SPOTLIGHT (REAL DATA ONLY)
        if (podiumEntries.isNotEmpty()) {
            item(key = "lb_podium", contentType = "lb_podium") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.lbPodiumTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        podiumEntries.forEachIndexed { idx, entry ->
                            PodiumSpotlightCard(
                                rank = idx + 1,
                                entry = entry,
                                isCurrentUser = currentUserUid.isNotBlank() && entry.userId == currentUserUid,
                                solPriceUsd = solPriceUsd,
                                displayCurrency = displayCurrency,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. FULL REAL-TIME STANDINGS LIST
        if (sortedEntries.isEmpty()) {
            item(key = "lb_empty", contentType = "lb_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                    Text(
                        text = strings.lbEmptyTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.lbEmptyBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("leaderboards_empty_sync_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoBrandTeal,
                            contentColor = BravexoBgDeep
                        )
                    ) {
                        Text(strings.lbSyncNowCta, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
        } else {
            item(key = "lb_standings_title", contentType = "lb_section_title") {
                Text(
                    text = strings.lbRankingsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BravexoTextPrimary,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                )
            }

            items(
                items = sortedEntries.withIndex().toList(),
                key = { "lb_row_${it.value.userId.ifBlank { it.value.id }}" },
                contentType = { "lb_row" }
            ) { (idx, entry) ->
                LeaderboardStandingRow(
                    rank = idx + 1,
                    entry = entry,
                    isCurrentUser = currentUserUid.isNotBlank() && entry.userId == currentUserUid,
                    solPriceUsd = solPriceUsd,
                    displayCurrency = displayCurrency
                )
            }
        }
    }
}

@Composable
private fun PodiumSpotlightCard(
    rank: Int,
    entry: CloudLeaderboardEntry,
    isCurrentUser: Boolean,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val accent = when (rank) {
        1 -> GOLD_ACCENT
        2 -> SILVER_ACCENT
        else -> BRONZE_ACCENT
    }
    val icon = when (rank) {
        1 -> Icons.Rounded.EmojiEvents
        2 -> Icons.Rounded.WorkspacePremium
        else -> Icons.Rounded.MilitaryTech
    }
    val isProfit = entry.totalPnlSol >= 0.0

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = if (rank == 1) 0.24f else 0.14f),
                        BravexoMidnight.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = if (isCurrentUser) 1.4.dp else 1.dp,
                color = if (isCurrentUser) BravexoBrandTeal else accent.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 8.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (rank == 1) 36.dp else 30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.20f))
                .border(1.dp, accent.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "#$rank",
                tint = accent,
                modifier = Modifier.size(if (rank == 1) 20.dp else 16.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "#$rank",
            style = MonoMetricSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = entry.displayName.ifBlank { entry.username },
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BravexoTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = entry.handle,
            style = MonoMetricSmall,
            fontSize = 8.5.sp,
            color = BravexoTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = BravexoFormat.formatSignedCurrencyAmount(entry.totalPnlSol, solPriceUsd, displayCurrency, 2),
            style = MonoMetricSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isProfit) BravexoBuyGreen else BravexoSellRose,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isCurrentUser) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(BravexoBrandTeal.copy(alpha = 0.22f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = strings.lbYouBadge,
                    style = MonoMetricSmall,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BravexoBrandTeal
                )
            }
        }
    }
}

@Composable
private fun LeaderboardStandingRow(
    rank: Int,
    entry: CloudLeaderboardEntry,
    isCurrentUser: Boolean,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency
) {
    val strings = LocalAppStrings.current
    val rankAccent = when (rank) {
        1 -> GOLD_ACCENT
        2 -> SILVER_ACCENT
        3 -> BRONZE_ACCENT
        else -> BravexoBrandBlue
    }
    val pnlSol = entry.totalPnlSol
    val isProfit = pnlSol >= 0.0
    val pnlAccent = if (isProfit) BravexoBuyGreen else BravexoSellRose
    val pnlDim = if (isProfit) BravexoBuyGreenDim else BravexoSellRoseDim

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_rank_$rank"),
        cornerRadius = 16.dp,
        borderColor = when {
            isCurrentUser -> BravexoBrandTeal.copy(alpha = 0.9f)
            rank <= 3 -> rankAccent.copy(alpha = 0.55f)
            else -> BravexoGlassBorder
        },
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(rankAccent.copy(alpha = if (rank <= 3) 0.22f else 0.12f))
                    .border(
                        1.dp,
                        rankAccent.copy(alpha = if (rank <= 3) 0.78f else 0.35f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (rank <= 3) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "#$rank",
                            tint = rankAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "#$rank",
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = rankAccent
                        )
                    }
                } else {
                    Text(
                        text = "#$rank",
                        style = MonoMetricMedium,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoIceLight
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = entry.displayName.ifBlank { entry.username },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isCurrentUser) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(BravexoBrandTeal.copy(alpha = 0.22f))
                                .border(0.7.dp, BravexoBrandTeal, RoundedCornerShape(5.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = strings.lbYouBadge,
                                style = MonoMetricSmall,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoBrandTeal
                            )
                        }
                    }
                }
                Text(
                    text = "${entry.handle}  |  WR ${String.format(Locale.US, "%.0f", entry.winRatePercent)}%  |  ${entry.closedTrades} ${strings.lbClosedShort}",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pnlDim)
                        .border(0.8.dp, pnlAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = BravexoFormat.formatSignedCurrencyAmount(pnlSol, solPriceUsd, displayCurrency, 2),
                        style = MonoMetricMedium,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pnlAccent
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${strings.lbEquityLabel} ${BravexoFormat.formatCurrencyAmount(entry.totalPortfolioSol, solPriceUsd, displayCurrency, 2)}",
                    style = MonoMetricSmall,
                    fontSize = 9.sp,
                    color = BravexoTextMuted
                )
            }
        }
    }
}
