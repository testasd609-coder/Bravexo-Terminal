package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import coil.compose.AsyncImage
import com.example.data.local.entity.AccessRequestEntity
import com.example.data.local.entity.AuthAccountEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.domain.model.AccountRole
import com.example.domain.model.ClipTier
import com.example.ui.components.BravexoFormat
import com.example.ui.components.BravexoMorphingLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoCobalt
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoPlasmaPurple
import com.example.ui.theme.BravexoSapphire
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.util.BravexoExportUtils
import kotlinx.coroutines.launch
import java.util.Locale

private data class AchievementBadge(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
    val unlocked: Boolean
)

private val LOGO_PRISM_ACCENTS = listOf(
    "Teal" to BravexoBrandTeal,
    "Blue" to BravexoBrandBlue,
    "Violet" to BravexoAuroraViolet,
    "Emerald" to BravexoBuyGreen,
    "Amber" to BravexoWarnAmber
)

@Composable
fun ProfileScreen(
    profile: ProfileEntity,
    wallet: WalletStateEntity,
    activeAccount: AuthAccountEntity? = null,
    allAccounts: List<AuthAccountEntity> = emptyList(),
    accessRequests: List<AccessRequestEntity> = emptyList(),
    fills: List<TradeFillEntity>,
    callouts: List<CalloutEntity>,
    scrollResetCounter: Int,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onClipSettingsChanged: (Boolean?, Boolean?) -> Unit,
    onSwitchSimulatorMode: () -> Unit = {},
    onLogout: () -> Unit = {},
    onAdminCreateAccount: (String, String, String, AccountRole, Long?) -> Unit = { _, _, _, _, _ -> },
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var showEditDialog by remember { mutableStateOf(false) }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var prefillReqUsername by remember { mutableStateOf("") }
    var prefillReqEmail by remember { mutableStateOf("") }
    var prefillReqId by remember { mutableStateOf<Long?>(null) }
    var logoSpeed by remember { mutableFloatStateOf(1.1f) }
    var logoGlow by remember { mutableFloatStateOf(1.15f) }
    var selectedPrismIdx by remember { mutableIntStateOf(0) }
    val activeLogoAccent = LOGO_PRISM_ACCENTS[selectedPrismIdx].second

    LaunchedEffect(scrollResetCounter) {
        scrollState.scrollTo(0)
    }

    // Zero-permission Android Photo Picker for trader avatar
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateProfile(profile.displayName, profile.handle, profile.bio, uri.toString())
        }
    }

    val level = (profile.xp / 250L).toInt() + 1
    val xpInLevel = (profile.xp % 250L).toFloat() / 250f
    val rankTitle = when {
        level >= 10 -> "Bravexo Legend"
        level >= 7 -> "Alpha Whale"
        level >= 5 -> "Degen Sniper"
        level >= 3 -> "Curve Hunter"
        level >= 2 -> "Trench Scout"
        else -> "Paper Rookie"
    }

    val sells = remember(fills) { fills.filter { it.side == "SELL" } }
    val totalSolVolume = remember(fills) { fills.sumOf { it.solAmount } }
    val hasMoonshot = remember(sells) { sells.any { it.clipTier == ClipTier.MOONSHOT.key || it.roiPercent >= 100.0 } }
    val hasProfit = remember(sells) { sells.any { it.realizedPnlSol > 0.0 } }
    val manualCalloutsCount = remember(callouts) { callouts.count { it.isManual } }

    val badges = remember(fills, sells, totalSolVolume, hasMoonshot, hasProfit, manualCalloutsCount) {
        listOf(
            AchievementBadge("First Fill", "Pierwszy trade", Icons.Rounded.Bolt, BravexoBrandTeal, fills.isNotEmpty()),
            AchievementBadge("Green Lock", "Zyskowny sell", Icons.Rounded.EmojiEvents, BravexoBuyGreen, hasProfit),
            AchievementBadge("Moonshot 2x+", "ROI min. +100%", Icons.Rounded.RocketLaunch, BravexoPlasmaPurple, hasMoonshot),
            AchievementBadge("Callout Pro", "Wlasny callout", Icons.Rounded.Campaign, BravexoWarnAmber, manualCalloutsCount > 0),
            AchievementBadge("High Roller", "Wolumen 10+ SOL", Icons.Rounded.WorkspacePremium, BravexoBrandBlue, totalSolVolume >= 10.0),
            AchievementBadge("Veteran", "Min. 10 transakcji", Icons.Rounded.MilitaryTech, BravexoAuroraViolet, fills.size >= 10)
        )
    }

    val cumulativePnlSeries = remember(sells) {
        val chronological = sells.sortedBy { it.timestampMillis }
        var acc = 0.0
        buildList {
            add(0.0)
            chronological.forEach { s ->
                acc += s.realizedPnlSol
                add(acc)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("profile_scroll_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. CYBER-TRADER PASSPORT CARD + XP / RANK
        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            accentStart = BravexoBrandBlue,
            accentEnd = BravexoAuroraViolet,
            contentPadding = 15.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(Brush.sweepGradient(listOf(BravexoBrandBlue, BravexoBrandTeal, BravexoAuroraViolet, BravexoBrandBlue)))
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BravexoCobalt, BravexoSapphire)))
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("profile_avatar_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    if (profile.avatarUri.isNotBlank()) {
                        AsyncImage(
                            model = profile.avatarUri,
                            contentDescription = "Avatar tradera",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Domyslny avatar tradera",
                            tint = BravexoIceLight,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(BravexoBgDeep)
                            .border(1.dp, BravexoBrandTeal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Zmien avatar",
                            tint = BravexoBrandTeal,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeAccount != null) {
                            val roleAccent = if (activeAccount.isAdmin) BravexoWarnAmber else BravexoBrandTeal
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(roleAccent.copy(alpha = 0.18f))
                                    .border(0.8.dp, roleAccent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (activeAccount.isAdmin) "ADMIN" else "USER",
                                    style = MonoMetricSmall,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = roleAccent
                                )
                            }
                        }
                    }
                    Text(
                        text = if (activeAccount != null) "${profile.handle}  |  ${activeAccount.email}" else profile.handle,
                        style = MonoMetricSmall,
                        fontSize = 10.sp,
                        color = BravexoBrandTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = BravexoTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BravexoBgDeep.copy(alpha = 0.55f))
                            .border(0.8.dp, BravexoGlassBorder, CircleShape)
                            .testTag("edit_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edytuj profil",
                            tint = BravexoBrandTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onSwitchSimulatorMode,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BravexoBrandBlue.copy(alpha = 0.16f))
                            .border(0.8.dp, BravexoBrandBlue.copy(alpha = 0.55f), CircleShape)
                            .testTag("switch_simulator_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Zmien tryb symulatora",
                            tint = BravexoIceLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BravexoSellRose.copy(alpha = 0.15f))
                            .border(0.8.dp, BravexoSellRose.copy(alpha = 0.55f), CircleShape)
                            .testTag("logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Wyloguj sie",
                            tint = BravexoSellRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Trader Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PassportStatCell(label = "TRANSAKCJE", value = "${fills.size}", accent = BravexoBrandBlue, modifier = Modifier.weight(1f))
                PassportStatCell(label = "WOLUMEN", value = "${String.format(Locale.US, "%.1f", totalSolVolume)} SOL", accent = BravexoBrandTeal, modifier = Modifier.weight(1f))
                PassportStatCell(label = "CALLOUTY", value = "${callouts.size}", accent = BravexoWarnAmber, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Luminous XP Level & Rank Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = BravexoWarnAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "LVL $level  |  $rankTitle",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                }
                Text(
                    text = "${profile.xp} XP",
                    style = MonoMetricSmall,
                    color = BravexoBrandTeal
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(BravexoMidnight)
                    .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(5.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(xpInLevel.coerceIn(0.05f, 1f))
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(BravexoBrandBlue, BravexoBrandTeal, BravexoBuyGreen)
                            )
                        )
                )
            }
        }

        // 2. ACHIEVEMENT MEDALLIONS (VECTOR ICONS ONLY — ZERO EMOJIS)
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 13.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Odznaki Osiagniec",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BravexoTextPrimary
                )
                Text(
                    text = "${badges.count { it.unlocked }} / ${badges.size}",
                    style = MonoMetricSmall,
                    color = BravexoBrandTeal
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(3).forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowBadges.forEach { b ->
                            val tint = if (b.unlocked) b.accent else BravexoTextMuted
                            val borderCol = if (b.unlocked) b.accent.copy(alpha = 0.65f) else BravexoGlassBorder
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (b.unlocked) b.accent.copy(alpha = 0.13f) else BravexoMidnight.copy(alpha = 0.78f))
                                    .border(0.9.dp, borderCol, RoundedCornerShape(13.dp))
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (b.unlocked) b.accent.copy(alpha = 0.18f) else BravexoBgDeep.copy(alpha = 0.6f))
                                        .border(0.8.dp, borderCol, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = b.icon,
                                        contentDescription = b.title,
                                        tint = tint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = b.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (b.unlocked) BravexoTextPrimary else BravexoTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = b.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 8.5.sp,
                                    color = BravexoTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. LUMINOUS CUMULATIVE REALIZED PNL CHART
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 13.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Skumulowany PnL (SOL)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BravexoTextPrimary
                )
                val lastPnl = cumulativePnlSeries.lastOrNull() ?: 0.0
                Text(
                    text = BravexoFormat.formatSignedSol(lastPnl, 3),
                    style = MonoMetricMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (lastPnl >= 0.0) BravexoBuyGreen else BravexoSellRose
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            CumulativePnlChart(
                series = cumulativePnlSeries,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )
        }

        // 4. TRADE CLIP SETTINGS (Auto-play & SFX)
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 13.dp) {
            Text(
                text = "Animowane Klipy Po Trade'ach",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = BravexoTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-odtwarzanie po sprzedazy", style = MaterialTheme.typography.bodyMedium, color = BravexoTextPrimary)
                    Text("Pokazuj animowany klip po kazdym zamknieciu pozycji", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                }
                Switch(
                    checked = wallet.autoPlayClips,
                    onCheckedChange = { onClipSettingsChanged(it, null) },
                    modifier = Modifier.testTag("toggle_auto_clips"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BravexoBgDeep,
                        checkedTrackColor = BravexoBrandTeal
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Efekty dzwiekowe (SFX)", style = MaterialTheme.typography.bodyMedium, color = BravexoTextPrimary)
                    Text("Dzwieki dla Moonshot, Profit, Break-Even i Rekt", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                }
                Switch(
                    checked = wallet.clipSfxEnabled,
                    onCheckedChange = { onClipSettingsChanged(null, it) },
                    modifier = Modifier.testTag("toggle_clip_sfx"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BravexoBgDeep,
                        checkedTrackColor = BravexoBuyGreen
                    )
                )
            }
        }

        // 5. HOLOGRAM BRAVEXO LOGO SHOWCASE + PRISM ACCENT + HIGH-RES PNG EXPORT
        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            accentStart = activeLogoAccent,
            accentEnd = BravexoBrandBlue,
            contentPadding = 16.dp
        ) {
            Text(
                text = "Gablota Logo Bravexo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = BravexoTextPrimary
            )
            Text(
                text = "Oficjalne animowane logo bravexo.pl z eksportem HD (1080x1080 PNG)",
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                activeLogoAccent.copy(alpha = 0.28f),
                                BravexoSapphire.copy(alpha = 0.45f),
                                BravexoBgDeep
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(activeLogoAccent.copy(alpha = 0.7f), BravexoBrandBlue.copy(alpha = 0.45f))),
                        RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                BravexoMorphingLogo(
                    size = 158.dp,
                    speedMultiplier = logoSpeed,
                    accentColor = activeLogoAccent,
                    glowIntensity = logoGlow
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prism Aura Accent Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Aura pryzmatu", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LOGO_PRISM_ACCENTS.forEachIndexed { idx, (_, color) ->
                        val isSelected = selectedPrismIdx == idx
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.25f))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) BravexoTextPrimary else color.copy(alpha = 0.65f),
                                    shape = CircleShape
                                )
                                .clickable { selectedPrismIdx = idx }
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Predkosc rotacji", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                Text("${String.format(Locale.US, "%.1f", logoSpeed)}x", style = MonoMetricSmall, color = activeLogoAccent)
            }
            Slider(
                value = logoSpeed,
                onValueChange = { logoSpeed = it },
                valueRange = 0.3f..2.8f,
                colors = SliderDefaults.colors(
                    thumbColor = activeLogoAccent,
                    activeTrackColor = activeLogoAccent
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Neonowy polysk", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                Text("${(logoGlow * 100).toInt()}%", style = MonoMetricSmall, color = activeLogoAccent)
            }
            Slider(
                value = logoGlow,
                onValueChange = { logoGlow = it },
                valueRange = 0.4f..1.8f,
                colors = SliderDefaults.colors(
                    thumbColor = activeLogoAccent,
                    activeTrackColor = activeLogoAccent
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val bmp = BravexoExportUtils.renderHighResLogoBitmap(1080)
                            val saved = BravexoExportUtils.saveBitmapToGallery(
                                context = context,
                                bitmap = bmp,
                                filename = "bravexo_logo_${System.currentTimeMillis()}"
                            )
                            onToast(if (saved) "Zapisano logo HD w Galerii (Pictures/Bravexo)" else "Nie udalo sie zapisac PNG")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_logo_png_button"),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eksportuj PNG", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val bmp = BravexoExportUtils.renderHighResLogoBitmap(1080)
                            BravexoExportUtils.shareBitmap(
                                context = context,
                                bitmap = bmp,
                                fileName = "bravexo_logo_hd",
                                shareTitle = "Bravexo Terminal Logo HD"
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_logo_button"),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, BravexoGlassBorderBright),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = BravexoBrandTeal, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Udostepnij", color = BravexoTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        // 6. ADMIN ACCESS & ACCOUNTS MANAGER (VISIBLE ONLY TO ADMIN ROLE)
        if (activeAccount?.isAdmin == true) {
            NeonGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_management_panel"),
                cornerRadius = 20.dp,
                accentStart = BravexoWarnAmber,
                accentEnd = BravexoBrandTeal,
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = BravexoWarnAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Panel Administratora",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = "Zakladka Database widoczna tylko dla roli ADMIN",
                                style = MonoMetricSmall,
                                fontSize = 9.sp,
                                color = BravexoWarnAmber
                            )
                        }
                    }
                    Button(
                        onClick = {
                            prefillReqUsername = ""
                            prefillReqEmail = ""
                            prefillReqId = null
                            showCreateAccountDialog = true
                        },
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("admin_create_account_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoWarnAmber,
                            contentColor = BravexoBgDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nowe konto", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Konta w systemie (${allAccounts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = BravexoIceLight
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    allAccounts.forEach { acc ->
                        val rColor = if (acc.isAdmin) BravexoWarnAmber else BravexoBrandTeal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BravexoBgDeep.copy(alpha = 0.65f))
                                .border(0.7.dp, rColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.username, style = MaterialTheme.typography.titleSmall, color = BravexoTextPrimary)
                                Text(acc.email, style = MonoMetricSmall, fontSize = 9.5.sp, color = BravexoTextMuted)
                            }
                            Text(
                                text = acc.role,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = rColor
                            )
                        }
                    }
                }

                if (accessRequests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Wnioski o dostep (${accessRequests.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = BravexoBrandTeal
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        accessRequests.take(10).forEach { req ->
                            val isApproved = req.deliveryStatus == "APPROVED"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BravexoBgDeep.copy(alpha = 0.65f))
                                    .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${req.requestedUsername}  (${req.deliveryStatus})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BravexoTextPrimary
                                    )
                                    Text(
                                        text = req.email,
                                        style = MonoMetricSmall,
                                        fontSize = 9.5.sp,
                                        color = BravexoTextSecondary
                                    )
                                }
                                if (!isApproved) {
                                    OutlinedButton(
                                        onClick = {
                                            prefillReqUsername = req.requestedUsername
                                            prefillReqEmail = req.email
                                            prefillReqId = req.id
                                            showCreateAccountDialog = true
                                        },
                                        modifier = Modifier.height(30.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.9.dp, BravexoBuyGreen),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text("Utworz", color = BravexoBuyGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onConfirm = { name, handle, bio ->
                onUpdateProfile(name, handle, bio, profile.avatarUri)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showCreateAccountDialog) {
        AdminCreateAccountDialog(
            initialUsername = prefillReqUsername,
            initialEmail = prefillReqEmail,
            onConfirm = { username, email, password, role ->
                onAdminCreateAccount(username, email, password, role, prefillReqId)
                showCreateAccountDialog = false
            },
            onDismiss = { showCreateAccountDialog = false }
        )
    }
}

@Composable
private fun PassportStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(BravexoBgDeep.copy(alpha = 0.62f))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MonoMetricSmall, fontSize = 8.5.sp, color = BravexoTextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoMetricMedium,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CumulativePnlChart(
    series: List<Double>,
    modifier: Modifier = Modifier
) {
    val isPositive = (series.lastOrNull() ?: 0.0) >= 0.0
    val lineColor = if (isPositive) BravexoBuyGreen else BravexoSellRose

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BravexoBgDeep.copy(alpha = 0.92f))
            .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (series.size < 2) {
            Text(
                text = "Zamknij pierwszy trade, aby zobaczyc krzywa PnL",
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextMuted
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val minV = series.min().coerceAtMost(0.0)
                val maxV = series.max().coerceAtLeast(0.01)
                val range = (maxV - minV).coerceAtLeast(0.001)
                val stepX = size.width / (series.size - 1).coerceAtLeast(1)

                fun yFor(v: Double): Float {
                    val ratio = ((v - minV) / range).toFloat().coerceIn(0f, 1f)
                    return size.height - ratio * size.height
                }

                // Subtle dashed gridlines
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
                for (i in 1..3) {
                    val gy = size.height * (i / 4f)
                    drawLine(
                        color = BravexoGlassBorder.copy(alpha = 0.25f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1f,
                        pathEffect = dash
                    )
                }

                // Zero baseline
                val zeroY = yFor(0.0)
                drawLine(
                    color = BravexoIcePrimary.copy(alpha = 0.45f),
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.5f
                )

                val linePath = Path()
                val fillPath = Path()
                var lastPt = Offset.Zero
                series.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = yFor(v)
                    lastPt = Offset(x, y)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == series.lastIndex) {
                        fillPath.lineTo(x, zeroY)
                        fillPath.close()
                    }
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)
                    )
                )
                // Soft luminous halo
                drawPath(
                    path = linePath,
                    color = lineColor.copy(alpha = 0.3f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                // Crisp primary stroke
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
                // Glowing endpoint beacon
                drawCircle(color = lineColor.copy(alpha = 0.35f), radius = 9f, center = lastPt)
                drawCircle(color = BravexoTextPrimary, radius = 3.8f, center = lastPt)
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: ProfileEntity,
    onConfirm: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BravexoGlassFillElevated,
        title = { Text("Edytuj Profil Tradera", color = BravexoTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nazwa tradera") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("@handle") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    minLines = 2,
                    maxLines = 3,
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
                onClick = { onConfirm(name, handle, bio) },
                colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep)
            ) {
                Text("Zapisz", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}

@Composable
private fun AdminCreateAccountDialog(
    initialUsername: String,
    initialEmail: String,
    onConfirm: (String, String, String, AccountRole) -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(AccountRole.USER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BravexoGlassFillElevated,
        title = { Text("Utworz nowe konto", color = BravexoTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Nazwa konta") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Adres email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Haslo (min. 8 znakow)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBrandTeal,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedTextColor = BravexoTextPrimary,
                        unfocusedTextColor = BravexoTextPrimary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountRole.entries.forEach { option ->
                        val selected = role == option
                        val accent = if (option == AccountRole.ADMIN) BravexoWarnAmber else BravexoBrandTeal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else BravexoMidnight)
                                .border(1.dp, if (selected) accent else BravexoGlassBorder, RoundedCornerShape(10.dp))
                                .clickable { role = option }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MonoMetricSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else BravexoTextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(username, email, password, role) },
                enabled = username.isNotBlank() && email.isNotBlank() && password.length >= 8,
                colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep)
            ) {
                Text("Utworz konto", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}
