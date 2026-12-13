package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TradeFillEntity
import com.example.domain.model.ClipTier
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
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
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SpaceGroteskFamily
import com.example.util.BravexoExportUtils
import com.example.util.TradeClipSoundPlayer
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ClipParticle(
    val baseX: Float,
    val baseY: Float,
    val speed: Float,
    val radius: Float,
    val phase: Float,
    val isAccent: Boolean
)

/**
 * Pump.fun-inspired full-screen animated post-trade video clip overlay with
 * dynamic Canvas particle burst, rotating Bravexo watermark logo, count-up ROI %,
 * SOL/USD PnL, Entry MC -> Exit MC, synthesized SFX, and PNG Save/Share export.
 */
@Composable
fun TradeClipModalOverlay(
    fill: TradeFillEntity,
    sfxEnabled: Boolean,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tier = remember(fill.clipTier, fill.roiPercent) {
        if (fill.clipTier.isNotBlank()) ClipTier.fromKey(fill.clipTier)
        else ClipTier.fromRoi(fill.roiPercent)
    }

    val tierAccent = when (tier) {
        ClipTier.MOONSHOT -> BravexoIcePrimary
        ClipTier.PROFIT -> BravexoBuyGreen
        ClipTier.BREAK_EVEN -> BravexoIceLight
        ClipTier.REKT -> BravexoSellRose
    }
    val secondaryAccent = when (tier) {
        ClipTier.MOONSHOT -> BravexoWarnAmber
        ClipTier.PROFIT -> BravexoIceLight
        ClipTier.BREAK_EVEN -> BravexoIcePrimary
        ClipTier.REKT -> BravexoWarnAmber
    }

    // Play synthesized tier SFX on clip appearance
    LaunchedEffect(fill.id, sfxEnabled) {
        if (sfxEnabled) {
            TradeClipSoundPlayer.playTierSfx(tier)
        }
    }

    // Smooth count-up animation for ROI % and SOL PnL
    val revealProgress = remember(fill.id) { Animatable(0f) }
    LaunchedEffect(fill.id) {
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
        )
    }

    val infinite = rememberInfiniteTransition(label = "clip_fx")
    val fxTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clip_time"
    )
    val shockwave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clip_shockwave"
    )

    val particles = remember(fill.id) {
        val rng = Random(fill.id.toInt() xor fill.timestampMillis.toInt())
        List(44) {
            ClipParticle(
                baseX = rng.nextFloat(),
                baseY = rng.nextFloat(),
                speed = 0.4f + rng.nextFloat() * 1.1f,
                radius = 2.5f + rng.nextFloat() * 5.5f,
                phase = rng.nextFloat() * (2f * PI).toFloat(),
                isAccent = rng.nextBoolean()
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BravexoBgDeep.copy(alpha = 0.96f))
            .testTag("trade_clip_modal")
    ) {
        // Dynamic Particle & Shockwave Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.34f

            // Tier radial spotlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tierAccent.copy(alpha = 0.32f),
                        secondaryAccent.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(cx, cy)
            )

            // Expanding pulsing rings
            for (ring in 0..2) {
                val p = (shockwave + ring * 0.33f) % 1f
                val r = w * 0.12f + p * w * 0.62f
                drawCircle(
                    color = tierAccent.copy(alpha = (1f - p) * 0.35f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f)
                )
            }

            // Animated particles (rising for Moonshot/Profit, drifting for Break-Even, falling embers for Rekt)
            particles.forEach { pt ->
                val driftY = when (tier) {
                    ClipTier.MOONSHOT, ClipTier.PROFIT -> ((pt.baseY - fxTime * pt.speed) % 1f + 1f) % 1f
                    ClipTier.REKT -> (pt.baseY + fxTime * pt.speed) % 1f
                    ClipTier.BREAK_EVEN -> pt.baseY + sin(fxTime * 2f * PI.toFloat() + pt.phase) * 0.04f
                }
                val driftX = pt.baseX + cos(fxTime * 2f * PI.toFloat() + pt.phase) * 0.03f
                val px = (driftX.coerceIn(0f, 1f)) * w
                val py = (driftY.coerceIn(0f, 1f)) * h
                val pCol = if (pt.isAccent) tierAccent else secondaryAccent
                val alpha = 0.35f + 0.55f * sin(fxTime * 2f * PI.toFloat() + pt.phase).let { (it + 1f) * 0.5f }

                drawCircle(
                    color = pCol.copy(alpha = alpha),
                    radius = pt.radius,
                    center = Offset(px, py)
                )
            }
        }

        // Foreground Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with Bravexo watermark & Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BravexoMorphingLogo(size = 28.dp, speedMultiplier = 1.6f, accentColor = tierAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BRAVEXO CLIP",
                        style = MonoMetricSmall,
                        letterSpacing = 1.6.sp,
                        color = BravexoIceLight
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_clip_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zamknij klip",
                        tint = BravexoTextPrimary
                    )
                }
            }

            // Center Hero Result Card
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BravexoMorphingLogo(
                    size = 96.dp,
                    speedMultiplier = if (tier == ClipTier.MOONSHOT) 2.2f else 1.4f,
                    accentColor = tierAccent,
                    glowIntensity = 1.4f
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = tierAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, tierAccent)
                ) {
                    Text(
                        text = "${tier.headline}  |  ${tier.subtitle}",
                        style = MonoMetricSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = tierAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TokenAvatar(imageUri = fill.imageUri, symbol = fill.symbol, size = 34.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${fill.symbol} / SOL",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = BravexoTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val animatedRoi = fill.roiPercent * revealProgress.value
                val animatedPnlSol = fill.realizedPnlSol * revealProgress.value
                val animatedPnlUsd = fill.realizedPnlUsd * revealProgress.value
                val roiSign = if (animatedRoi >= 0.0) "+" else ""

                Text(
                    text = "$roiSign${String.format(Locale.US, "%.1f", animatedRoi)}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                    color = tierAccent
                )

                Text(
                    text = "${BravexoFormat.formatSignedSol(animatedPnlSol, 4)}  (${BravexoFormat.formatSignedUsd(animatedPnlUsd)})",
                    style = MonoMetricMedium,
                    fontSize = 16.sp,
                    color = BravexoTextPrimary
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Entry MC -> Exit MC glass box
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    fillColor = BravexoGlassFillElevated,
                    borderColor = tierAccent.copy(alpha = 0.45f),
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ENTRY MC", style = MonoMetricSmall, fontSize = 10.sp, color = BravexoTextMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = BravexoFormat.formatUsdCompact(fill.entryMcapUsd),
                                style = MonoMetricMedium,
                                fontSize = 16.sp,
                                color = BravexoTextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = tierAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("EXIT MC", style = MonoMetricSmall, fontSize = 10.sp, color = BravexoTextMuted)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = BravexoFormat.formatUsdCompact(fill.marketCapUsd),
                                style = MonoMetricMedium,
                                fontSize = 16.sp,
                                color = tierAccent
                            )
                        }
                    }
                }
            }

            // Bottom Watermark + Save / Share Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = BravexoExportUtils.renderTradeClipCardBitmap(fill)
                                val ok = BravexoExportUtils.saveBitmapToGallery(
                                    context = context,
                                    bitmap = bmp,
                                    filename = "bravexo_clip_${fill.symbol}_${fill.id}"
                                )
                                onToast(if (ok) "Zapisano karte klipu w Galerii" else "Blad zapisu obrazu")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("clip_save_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BravexoGlassBorderBright),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = BravexoIceLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Zapisz", color = BravexoIceLight, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val bmp = BravexoExportUtils.renderTradeClipCardBitmap(fill)
                                BravexoExportUtils.shareBitmap(
                                    context = context,
                                    bitmap = bmp,
                                    fileName = "bravexo_clip_${fill.symbol}_${fill.id}",
                                    shareTitle = "Bravexo Terminal: ${fill.symbol} (${String.format(Locale.US, "%.1f", fill.roiPercent)}%)"
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("clip_share_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tierAccent, contentColor = BravexoBgDeep),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Udostepnij", fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "BRAVEXO TERMINAL  |  LIVE PUMP.FUN PAPER TRADING",
                    style = MonoMetricSmall,
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    color = BravexoTextMuted
                )
            }
        }
    }
}
