package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.FilterPresetEntity
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.LaunchpadFilter
import com.example.domain.model.TrenchesCategory
import com.example.domain.model.TrenchesSortMode
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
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
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.launchpadAccentColor

/**
 * Full Pump.fun / Axiom Pro Filter Studio Bottom Sheet:
 * Multi-select Launchpads, Sort Mode, Include/Exclude Keywords, Socials & On-Chain Audit Toggles,
 * MCap/Vol/Liquidity/Holders/Curve/Top10/Age/Txns numeric bounds, and Room Saved Presets.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProFilterStudioSheet(
    category: TrenchesCategory,
    currentFilter: CategoryFilterState,
    presets: List<FilterPresetEntity>,
    onApplyFilter: (CategoryFilterState) -> Unit,
    onSavePresetClick: (CategoryFilterState) -> Unit,
    onApplyPreset: (FilterPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draft by remember(category, currentFilter) { mutableStateOf(currentFilter) }
    var minMcText by remember(category, currentFilter) { mutableStateOf(currentFilter.minMcapUsd?.toLong()?.toString().orEmpty()) }
    var maxMcText by remember(category, currentFilter) { mutableStateOf(currentFilter.maxMcapUsd?.toLong()?.toString().orEmpty()) }
    var minVolText by remember(category, currentFilter) { mutableStateOf(currentFilter.minVolumeSol?.toString().orEmpty()) }
    var maxVolText by remember(category, currentFilter) { mutableStateOf(currentFilter.maxVolumeSol?.toString().orEmpty()) }
    var minLiqText by remember(category, currentFilter) { mutableStateOf(currentFilter.minLiquidityUsd?.toLong()?.toString().orEmpty()) }
    var minHoldersText by remember(category, currentFilter) { mutableStateOf(currentFilter.minHolders?.toString().orEmpty()) }
    var minCurveText by remember(category, currentFilter) { mutableStateOf(currentFilter.minCurvePct?.toInt()?.toString().orEmpty()) }
    var maxCurveText by remember(category, currentFilter) { mutableStateOf(currentFilter.maxCurvePct?.toInt()?.toString().orEmpty()) }
    var maxTop10Text by remember(category, currentFilter) { mutableStateOf(currentFilter.maxTopHoldersPct?.toInt()?.toString().orEmpty()) }
    var maxAgeMinText by remember(category, currentFilter) { mutableStateOf(currentFilter.maxAgeMinutes?.toString().orEmpty()) }
    var minTxnsText by remember(category, currentFilter) { mutableStateOf(currentFilter.minTxns?.toString().orEmpty()) }

    fun buildFinalDraft(): CategoryFilterState = draft.copy(
        minMcapUsd = BondingCurveMath.parseNumericInput(minMcText),
        maxMcapUsd = BondingCurveMath.parseNumericInput(maxMcText),
        minVolumeSol = BondingCurveMath.parseNumericInput(minVolText),
        maxVolumeSol = BondingCurveMath.parseNumericInput(maxVolText),
        minLiquidityUsd = BondingCurveMath.parseNumericInput(minLiqText),
        minHolders = BondingCurveMath.parseNumericInput(minHoldersText)?.toInt(),
        minCurvePct = BondingCurveMath.parseNumericInput(minCurveText),
        maxCurvePct = BondingCurveMath.parseNumericInput(maxCurveText),
        maxTopHoldersPct = BondingCurveMath.parseNumericInput(maxTop10Text),
        maxAgeMinutes = BondingCurveMath.parseNumericInput(maxAgeMinText)?.toInt(),
        minTxns = BondingCurveMath.parseNumericInput(minTxnsText)?.toInt()
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFA060E20),
        contentColor = BravexoTextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(BravexoBrandBlue, BravexoBrandTeal))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = BravexoBgDeep,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Pro Filter Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BravexoTextPrimary
                        )
                        Text(
                            text = "Kategoria: ${category.label} | Aktywne: ${buildFinalDraft().activeFilterCount()}",
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            color = BravexoBrandTeal
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSavePresetClick(buildFinalDraft()) },
                        modifier = Modifier.testTag("save_filter_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Zapisz preset filtra",
                            tint = BravexoBrandTeal
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Zamknij filtry",
                            tint = BravexoTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Scrollable Studio Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Saved Presets Strip
                if (presets.isNotEmpty()) {
                    StudioSectionHeader("Zapisane Presety (SQLite)")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BravexoGlassFillElevated,
                                border = BorderStroke(0.9.dp, BravexoBrandTeal.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            onApplyPreset(preset)
                                            onDismiss()
                                        }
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

                // 2. Launchpads Multi-Select
                StudioSectionHeader("Launchpady & Protokoly Solana")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val allSelected = draft.selectedLaunchpads.isEmpty()
                    LaunchpadStudioChip(
                        label = "Wszystkie",
                        accent = BravexoBrandTeal,
                        selected = allSelected,
                        onClick = { draft = draft.copy(selectedLaunchpads = emptySet()) }
                    )
                    LaunchpadFilter.entries.filter { it != LaunchpadFilter.ALL }.forEach { lp ->
                        val isSel = lp.key in draft.selectedLaunchpads
                        LaunchpadStudioChip(
                            label = lp.label,
                            accent = launchpadAccentColor(lp.key),
                            selected = isSel,
                            onClick = {
                                val next = draft.selectedLaunchpads.toMutableSet()
                                if (!next.add(lp.key)) next.remove(lp.key)
                                draft = draft.copy(selectedLaunchpads = next)
                            }
                        )
                    }
                }

                // 3. Sort Mode
                StudioSectionHeader("Sortowanie Wynikow")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrenchesSortMode.entries.forEach { mode ->
                        val selected = draft.sortMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) BravexoBrandBlue.copy(alpha = 0.25f) else BravexoMidnight)
                                .border(
                                    0.9.dp,
                                    if (selected) BravexoBrandBlue else BravexoGlassBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { draft = draft.copy(sortMode = mode) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                color = if (selected) BravexoTextPrimary else BravexoTextSecondary
                            )
                        }
                    }
                }

                // 4. Socials & On-Chain Audit Toggles
                StudioSectionHeader("Socials & Audyt On-Chain")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AuditToggleChip(
                        label = "Safe Audit (No Mint/Freeze)",
                        icon = Icons.Rounded.Shield,
                        selected = draft.requireSafeAudit,
                        accent = BravexoBuyGreen,
                        onClick = { draft = draft.copy(requireSafeAudit = !draft.requireSafeAudit) }
                    )
                    AuditToggleChip(
                        label = "Min 1 Social",
                        icon = Icons.Rounded.Public,
                        selected = draft.requireAnySocial,
                        accent = BravexoBrandTeal,
                        onClick = { draft = draft.copy(requireAnySocial = !draft.requireAnySocial) }
                    )
                    AuditToggleChip(
                        label = "X / Twitter",
                        icon = Icons.Rounded.AlternateEmail,
                        selected = draft.requireTwitter,
                        accent = BravexoIceLight,
                        onClick = { draft = draft.copy(requireTwitter = !draft.requireTwitter) }
                    )
                    AuditToggleChip(
                        label = "Website",
                        icon = Icons.Rounded.Language,
                        selected = draft.requireWebsite,
                        accent = BravexoBrandBlue,
                        onClick = { draft = draft.copy(requireWebsite = !draft.requireWebsite) }
                    )
                    AuditToggleChip(
                        label = "Telegram",
                        icon = Icons.Rounded.Send,
                        selected = draft.requireTelegram,
                        accent = BravexoBrandBlue,
                        onClick = { draft = draft.copy(requireTelegram = !draft.requireTelegram) }
                    )
                }

                // 5. Keywords Include / Exclude
                StudioSectionHeader("Slowa Kluczowe (po przecinku)")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioTextField(
                        label = "Uwzglednij (np. ai, cat)",
                        value = draft.searchQuery,
                        onValueChange = { draft = draft.copy(searchQuery = it) },
                        isNumeric = false,
                        modifier = Modifier.weight(1f)
                    )
                    StudioTextField(
                        label = "Wyklucz (np. test, rug)",
                        value = draft.excludeKeywords,
                        onValueChange = { draft = draft.copy(excludeKeywords = it) },
                        isNumeric = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 6. Pro Metric Bounds
                StudioSectionHeader("Metryki Rynkowe & Ryzyko")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField("Min MCap ($)", minMcText, { minMcText = it }, true, Modifier.weight(1f))
                    StudioTextField("Max MCap ($)", maxMcText, { maxMcText = it }, true, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField("Min Vol (SOL)", minVolText, { minVolText = it }, true, Modifier.weight(1f))
                    StudioTextField("Max Vol (SOL)", maxVolText, { maxVolText = it }, true, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField("Min Liq ($)", minLiqText, { minLiqText = it }, true, Modifier.weight(1f))
                    StudioTextField("Min Holders", minHoldersText, { minHoldersText = it }, true, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField("Min Curve %", minCurveText, { minCurveText = it }, true, Modifier.weight(1f))
                    StudioTextField("Max Curve %", maxCurveText, { maxCurveText = it }, true, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField("Max Top 10 %", maxTop10Text, { maxTop10Text = it }, true, Modifier.weight(1f))
                    StudioTextField("Max Wiek (min)", maxAgeMinText, { maxAgeMinText = it }, true, Modifier.weight(1f))
                    StudioTextField("Min Txns", minTxnsText, { minTxnsText = it }, true, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        draft = CategoryFilterState()
                        minMcText = ""
                        maxMcText = ""
                        minVolText = ""
                        maxVolText = ""
                        minLiqText = ""
                        minHoldersText = ""
                        minCurveText = ""
                        maxCurveText = ""
                        maxTop10Text = ""
                        maxAgeMinText = ""
                        minTxnsText = ""
                        onApplyFilter(CategoryFilterState())
                    },
                    modifier = Modifier.weight(0.42f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BravexoSellRose),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        onApplyFilter(buildFinalDraft())
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("apply_pro_filters_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBrandTeal,
                        contentColor = BravexoBgDeep
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Zastosuj Filtry", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun StudioSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MonoMetricSmall,
        fontSize = 10.sp,
        letterSpacing = 1.1.sp,
        fontWeight = FontWeight.Bold,
        color = BravexoBrandBlue
    )
}

@Composable
private fun LaunchpadStudioChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else BravexoMidnight)
            .border(
                width = 1.dp,
                color = if (selected) accent else BravexoGlassBorder,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) BravexoTextPrimary else BravexoTextSecondary
        )
    }
}

@Composable
private fun AuditToggleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accent.copy(alpha = 0.20f) else BravexoGlassFill)
            .border(
                width = 1.dp,
                color = if (selected) accent else BravexoGlassBorder,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else BravexoTextMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            color = if (selected) BravexoTextPrimary else BravexoTextSecondary
        )
    }
}

@Composable
private fun StudioTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isNumeric: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = if (isNumeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        textStyle = MonoMetricSmall.copy(color = BravexoTextPrimary, fontSize = 12.sp),
        shape = RoundedCornerShape(11.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BravexoBrandTeal,
            unfocusedBorderColor = BravexoGlassBorder,
            focusedContainerColor = BravexoMidnight,
            unfocusedContainerColor = BravexoMidnight,
            focusedLabelColor = BravexoBrandTeal,
            unfocusedLabelColor = BravexoTextMuted
        )
    )
}
