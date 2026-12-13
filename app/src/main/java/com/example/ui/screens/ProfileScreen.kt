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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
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
import coil.compose.AsyncImage
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.domain.model.ClipTier
import com.example.ui.components.BravexoFormat
import com.example.ui.components.BravexoMorphingLogo
import com.example.ui.components.GlassCard
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoCobalt
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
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
    val unlocked: Boolean
)

@Composable
fun ProfileScreen(
    profile: ProfileEntity,
    wallet: WalletStateEntity,
    fills: List<TradeFillEntity>,
    callouts: List<CalloutEntity>,
    scrollResetCounter: Int,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onClipSettingsChanged: (Boolean?, Boolean?) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var showEditDialog by remember { mutableStateOf(false) }
    var logoSpeed by remember { mutableFloatStateOf(1.1f) }
    var logoGlow by remember { mutableFloatStateOf(1.1f) }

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

    // XP & Rank calculation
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

    // Achievements computed from live local SQLite history
    val sells = remember(fills) { fills.filter { it.side == "SELL" } }
    val totalSolVolume = remember(fills) { fills.sumOf { it.solAmount } }
    val hasMoonshot = remember(sells) { sells.any { it.clipTier == ClipTier.MOONSHOT.key || it.roiPercent >= 100.0 } }
    val hasProfit = remember(sells) { sells.any { it.realizedPnlSol > 0.0 } }
    val manualCalloutsCount = remember(callouts) { callouts.count { it.isManual } }

    val badges = remember(fills, sells, totalSolVolume, hasMoonshot, hasProfit, manualCalloutsCount) {
        listOf(
            AchievementBadge("First Fill", "Pierwszy trade", Icons.Rounded.Bolt, fills.isNotEmpty()),
            AchievementBadge("Green Lock", "Zyskowny sell", Icons.Rounded.EmojiEvents, hasProfit),
            AchievementBadge("Moonshot 2x+", "ROI min. +100%", Icons.Rounded.RocketLaunch, hasMoonshot),
            AchievementBadge("Callout Pro", "Wlasny callout", Icons.Rounded.Campaign, manualCalloutsCount > 0),
            AchievementBadge("High Roller", "Wolumen 10+ SOL", Icons.Rounded.WorkspacePremium, totalSolVolume >= 10.0),
            AchievementBadge("Veteran", "Min. 10 transakcji", Icons.Rounded.MilitaryTech, fills.size >= 10)
        )
    }

    // Cumulative PnL series for chart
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
        // 1. TRADER PROFILE CARD + XP / RANK
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            borderColor = BravexoGlassBorderBright,
            fillColor = BravexoGlassFillElevated,
            contentPadding = 14.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BravexoCobalt, BravexoSapphire)))
                        .border(1.5.dp, BravexoIcePrimary, CircleShape)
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
                            .border(1.dp, BravexoIcePrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Zmien avatar",
                            tint = BravexoIceLight,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = profile.handle,
                        style = MonoMetricSmall,
                        color = BravexoIcePrimary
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

                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edytuj profil",
                        tint = BravexoIceLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // XP Level & Rank bar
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
                        color = BravexoIceLight
                    )
                }
                Text(
                    text = "${profile.xp} XP",
                    style = MonoMetricSmall,
                    color = BravexoTextSecondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BravexoMidnight)
                    .border(0.6.dp, BravexoGlassBorder, RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(xpInLevel.coerceIn(0.04f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(listOf(BravexoCobalt, BravexoIcePrimary, BravexoBuyGreen)))
                )
            }
        }

        // 2. ACHIEVEMENT BADGES (VECTOR ICONS ONLY)
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
            Text(
                text = "Odznaki Osiagniec (${badges.count { it.unlocked }}/${badges.size})",
                style = MaterialTheme.typography.titleSmall,
                color = BravexoTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(3).forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowBadges.forEach { b ->
                            val tint = if (b.unlocked) BravexoIceLight else BravexoTextMuted
                            val borderCol = if (b.unlocked) BravexoIcePrimary.copy(alpha = 0.5f) else BravexoGlassBorder
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (b.unlocked) BravexoIcePrimary.copy(alpha = 0.14f) else BravexoMidnight)
                                    .border(0.9.dp, borderCol, RoundedCornerShape(12.dp))
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = b.icon,
                                    contentDescription = b.title,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = b.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 10.sp,
                                    color = if (b.unlocked) BravexoTextPrimary else BravexoTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = b.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 9.sp,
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

        // 3. CUMULATIVE REALIZED PNL CHART
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Skumulowany PnL (SOL)",
                    style = MaterialTheme.typography.titleSmall,
                    color = BravexoTextPrimary
                )
                val lastPnl = cumulativePnlSeries.lastOrNull() ?: 0.0
                Text(
                    text = BravexoFormat.formatSignedSol(lastPnl, 3),
                    style = MonoMetricMedium,
                    color = if (lastPnl >= 0.0) BravexoBuyGreen else BravexoSellRose
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            CumulativePnlChart(
                series = cumulativePnlSeries,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            )
        }

        // 4. TRADE CLIP SETTINGS (Auto-play & SFX)
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
            Text(
                text = "Animowane Klipy Po Trade'ach",
                style = MaterialTheme.typography.titleSmall,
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
                        checkedTrackColor = BravexoIcePrimary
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

        // 5. INTERACTIVE BRAVEXO MORPHING LOGO SHOWCASE + HIGH-RES PNG EXPORT
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            borderColor = BravexoIcePrimary.copy(alpha = 0.55f),
            fillColor = BravexoGlassFillElevated,
            contentPadding = 16.dp
        ) {
            Text(
                text = "Gablota Logo Bravexo",
                style = MaterialTheme.typography.titleMedium,
                color = BravexoTextPrimary
            )
            Text(
                text = "Interaktywne obracajace sie morphing logo z eksportem HD (1080x1080 PNG)",
                style = MaterialTheme.typography.bodySmall,
                color = BravexoTextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(BravexoSapphire.copy(alpha = 0.55f), BravexoBgDeep)
                        )
                    )
                    .border(1.dp, BravexoGlassBorder, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                BravexoMorphingLogo(
                    size = 152.dp,
                    speedMultiplier = logoSpeed,
                    glowIntensity = logoGlow
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Predkosc rotacji", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                Text("${String.format(Locale.US, "%.1f", logoSpeed)}x", style = MonoMetricSmall, color = BravexoIceLight)
            }
            Slider(
                value = logoSpeed,
                onValueChange = { logoSpeed = it },
                valueRange = 0.3f..2.8f,
                colors = SliderDefaults.colors(
                    thumbColor = BravexoIceLight,
                    activeTrackColor = BravexoIcePrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Neonowy polysk", style = MaterialTheme.typography.bodySmall, color = BravexoTextSecondary)
                Text("${(logoGlow * 100).toInt()}%", style = MonoMetricSmall, color = BravexoIceLight)
            }
            Slider(
                value = logoGlow,
                onValueChange = { logoGlow = it },
                valueRange = 0.4f..1.8f,
                colors = SliderDefaults.colors(
                    thumbColor = BravexoIceLight,
                    activeTrackColor = BravexoIcePrimary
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoIcePrimary, contentColor = BravexoBgDeep),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eksportuj PNG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BravexoGlassBorderBright),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = BravexoIceLight, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Udostepnij", color = BravexoIceLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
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
            .clip(RoundedCornerShape(12.dp))
            .background(BravexoBgDeep)
            .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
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

                // Zero baseline
                val zeroY = yFor(0.0)
                drawLine(
                    color = BravexoGlassBorder,
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.5f
                )

                val linePath = Path()
                val fillPath = Path()
                series.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = yFor(v)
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
                        colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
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
                        focusedBorderColor = BravexoIcePrimary,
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
                        focusedBorderColor = BravexoIcePrimary,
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
                onClick = { onConfirm(name, handle, bio) },
                colors = ButtonDefaults.buttonColors(containerColor = BravexoIcePrimary, contentColor = BravexoBgDeep)
            ) {
                Text("Zapisz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj", color = BravexoTextSecondary)
            }
        }
    )
}
