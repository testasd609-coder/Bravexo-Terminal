package com.example.ui.components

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.remote.IpfsImageResolver
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBgSurface
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoCobalt
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSapphire
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.SpaceGroteskFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Bravexo dark-blue background (#030712 -> #050a18) with a subtle luminous top light wave.
 */
@Composable
fun BravexoAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "bravexo_wave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BravexoBgDeep, BravexoBgSurface, BravexoBgDeep)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft sapphire-cyan top aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BravexoCobalt.copy(alpha = 0.24f),
                        BravexoIcePrimary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.04f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.5f, h * 0.04f)
            )

            // Subtle flowing light-wave ribbon across the top header region
            val wavePath = Path()
            val baseY = h * 0.12f
            val amp = 26f
            wavePath.moveTo(0f, 0f)
            wavePath.lineTo(0f, baseY)
            val steps = 40
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val x = w * frac
                val y = baseY +
                    sin(frac * 2.2f * PI.toFloat() + wavePhase) * amp +
                    cos(frac * 4.0f * PI.toFloat() - wavePhase * 0.6f) * (amp * 0.35f)
                wavePath.lineTo(x, y)
            }
            wavePath.lineTo(w, 0f)
            wavePath.close()

            drawPath(
                path = wavePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        BravexoIcePrimary.copy(alpha = 0.11f),
                        BravexoSapphire.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = baseY + amp * 2.2f
                )
            )

            // Thin luminous wave crest stroke
            val crest = Path()
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val x = w * frac
                val y = baseY +
                    sin(frac * 2.2f * PI.toFloat() + wavePhase) * amp +
                    cos(frac * 4.0f * PI.toFloat() - wavePhase * 0.6f) * (amp * 0.35f)
                if (i == 0) crest.moveTo(x, y) else crest.lineTo(x, y)
            }
            drawPath(
                path = crest,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BravexoIceLight.copy(alpha = 0.25f),
                        BravexoIcePrimary.copy(alpha = 0.35f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

/**
 * Glassmorphism card with translucent dark-blue fill and crisp 1dp icy-blue border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    borderColor: Color = BravexoGlassBorder,
    fillColor: Color = BravexoGlassFill,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = fillColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Official bravexo.pl logo (exact 32x32 split X-arms, ascending cyan-teal gradient slash,
 * and luminous apex spark orb at (26,6)) with smooth dark-blue glassmorphism aura and
 * gentle animated orbital motion. Used in TopBar, Profile showcase, and Trade Clip watermark.
 */
@Composable
fun BravexoMorphingLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    speedMultiplier: Float = 1f,
    accentColor: Color = BravexoIcePrimary,
    glowIntensity: Float = 1f
) {
    val infinite = rememberInfiniteTransition(label = "bravexo_official_logo")
    val safeSpeed = speedMultiplier.coerceIn(0.25f, 3.0f)
    val rotationDuration = (9600 / safeSpeed).toInt().coerceAtLeast(1800)
    val pulseDuration = (2600 / safeSpeed).toInt().coerceAtLeast(800)

    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = rotationDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_rotation"
    )
    val sparkPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spark_pulse"
    )

    val brandBlue = Color(0xFF63AAEC)
    val brandTeal = Color(0xFF6FD4D5)
    val natureMist = Color(0xFFB2D9DF)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val minDim = minOf(w, h)
        val scale = minDim / 32f

        fun pt(vx: Float, vy: Float): Offset = Offset(
            x = cx + (vx - 16f) * scale * 0.84f,
            y = cy + (vy - 16f) * scale * 0.84f
        )

        // Subtle dark-blue neon radial aura behind the official emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = (0.30f * glowIntensity).coerceIn(0f, 0.7f)),
                    BravexoCobalt.copy(alpha = (0.16f * glowIntensity).coerceIn(0f, 0.45f)),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.52f
            ),
            radius = minDim * 0.52f,
            center = Offset(cx, cy)
        )

        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            val s = scale * 0.84f

            // 1. Official bravexo.pl split diagonal arms: (6,6)->(11.4,11.4) and (20.6,20.6)->(26,26)
            drawLine(
                color = BravexoTextPrimary,
                start = pt(6f, 6f),
                end = pt(11.4f, 11.4f),
                strokeWidth = 3.9f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = BravexoTextPrimary,
                start = pt(20.6f, 20.6f),
                end = pt(26f, 26f),
                strokeWidth = 3.9f * s,
                cap = StrokeCap.Round
            )

            // 2. Official bravexo.pl sweeping ascending gradient slash: (6,26)->(26,6)
            drawLine(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to brandBlue,
                        0.48f to brandTeal,
                        0.82f to natureMist,
                        1.00f to brandTeal
                    ),
                    start = pt(5f, 27f),
                    end = pt(27f, 5f)
                ),
                start = pt(6f, 26f),
                end = pt(26f, 6f),
                strokeWidth = 4.1f * s,
                cap = StrokeCap.Round
            )

            // 3. Official bravexo.pl luminous apex spark orb at (26,6)
            val apex = pt(26f, 6f)
            val haloRadius = 3.8f * s * sparkPulse
            drawCircle(
                color = brandTeal.copy(alpha = (0.26f * glowIntensity).coerceIn(0.1f, 0.6f)),
                radius = haloRadius,
                center = apex
            )
            drawCircle(
                color = natureMist.copy(alpha = 0.50f),
                radius = haloRadius,
                center = apex,
                style = Stroke(width = 0.55f * s)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.96f),
                        0.46f to brandTeal.copy(alpha = 0.96f),
                        1.00f to brandBlue.copy(alpha = 0.92f)
                    ),
                    center = pt(25.4f, 5.3f),
                    radius = 2.6f * s
                ),
                radius = 2.0f * s,
                center = apex
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = 0.65f * s,
                center = pt(25.35f, 5.35f)
            )
        }
    }
}

/**
 * Loads real Pump.fun token avatars with ordered IPFS/CDN gateway fallbacks
 * and a crisp geometric monogram fallback if image is still resolving.
 */
@Composable
fun TokenAvatar(
    imageUri: String,
    symbol: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val candidates = remember(imageUri) { IpfsImageResolver.fallbackCandidates(imageUri) }
    var candidateIdx by remember(imageUri) { mutableIntStateOf(0) }
    val activeUrl = candidates.getOrNull(candidateIdx)
    val context = LocalContext.current

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(BravexoSapphire, BravexoMidnight)
                )
            )
            .border(1.dp, BravexoGlassBorderBright, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!activeUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(activeUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Avatar $symbol",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    if (candidateIdx + 1 < candidates.size) {
                        candidateIdx++
                    }
                },
                loading = {
                    TokenMonogramFallback(symbol = symbol, size = size)
                },
                error = {
                    TokenMonogramFallback(symbol = symbol, size = size)
                }
            )
        } else {
            TokenMonogramFallback(symbol = symbol, size = size)
        }
    }
}

@Composable
private fun TokenMonogramFallback(symbol: String, size: Dp) {
    val clean = symbol.trim().uppercase().take(3).ifBlank { "SOL" }
    val fontSize = when {
        size >= 48.dp -> 15.sp
        size >= 36.dp -> 12.sp
        else -> 10.sp
    }
    Text(
        text = clean,
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        color = BravexoIceLight,
        maxLines = 1
    )
}

/**
 * Glowing Bonding Curve progress bar with automatic color transition near graduation.
 */
@Composable
fun BondingCurveProgressBar(
    progressPercent: Double,
    isMigrated: Boolean,
    modifier: Modifier = Modifier
) {
    val clamped = if (isMigrated) 1f else (progressPercent / 100.0).toFloat().coerceIn(0f, 1f)
    val barBrush = when {
        isMigrated -> Brush.horizontalGradient(listOf(BravexoBuyGreen, BravexoIcePrimary))
        progressPercent >= 65.0 -> Brush.horizontalGradient(listOf(BravexoWarnAmber, BravexoBuyGreen))
        else -> Brush.horizontalGradient(listOf(BravexoCobalt, BravexoIcePrimary))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(BravexoMidnight)
            .border(0.5.dp, BravexoGlassBorder, RoundedCornerShape(4.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped.coerceAtLeast(0.02f))
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(barBrush)
        )
    }
}

object BravexoFormat {
    fun formatUsdCompact(value: Double): String {
        val sign = if (value < 0) "-" else ""
        val v = abs(value)
        return when {
            v >= 1_000_000_000.0 -> "$sign$${String.format(Locale.US, "%.2f", v / 1_000_000_000.0)}B"
            v >= 1_000_000.0 -> "$sign$${String.format(Locale.US, "%.2f", v / 1_000_000.0)}M"
            v >= 1_000.0 -> "$sign$${String.format(Locale.US, "%.1f", v / 1_000.0)}K"
            v >= 1.0 -> "$sign$${String.format(Locale.US, "%.2f", v)}"
            else -> "$sign$${String.format(Locale.US, "%.4f", v)}"
        }
    }

    fun formatSol(value: Double, decimals: Int = 3): String {
        return "${String.format(Locale.US, "%.${decimals}f", value)} SOL"
    }

    fun formatSignedSol(value: Double, decimals: Int = 3): String {
        val prefix = if (value >= 0.0) "+" else ""
        return "$prefix${String.format(Locale.US, "%.${decimals}f", value)} SOL"
    }

    fun formatSignedUsd(value: Double): String {
        val prefix = if (value >= 0.0) "+" else "-"
        val v = abs(value)
        return if (v >= 1000.0) {
            "$prefix${formatUsdCompact(v)}"
        } else {
            "$prefix$${String.format(Locale.US, "%.2f", v)}"
        }
    }

    fun formatPriceSol(priceSol: Double): String {
        if (priceSol <= 0.0) return "0.000000"
        return when {
            priceSol >= 0.01 -> String.format(Locale.US, "%.5f", priceSol)
            priceSol >= 0.0001 -> String.format(Locale.US, "%.7f", priceSol)
            else -> String.format(Locale.US, "%.9f", priceSol)
        }
    }

    fun formatTokensCompact(amount: Double): String {
        val v = abs(amount)
        return when {
            v >= 1_000_000_000.0 -> "${String.format(Locale.US, "%.2f", v / 1_000_000_000.0)}B"
            v >= 1_000_000.0 -> "${String.format(Locale.US, "%.2f", v / 1_000_000.0)}M"
            v >= 1_000.0 -> "${String.format(Locale.US, "%.1f", v / 1_000.0)}K"
            v >= 1.0 -> String.format(Locale.US, "%.2f", v)
            else -> String.format(Locale.US, "%.5f", v)
        }
    }

    fun formatAge(createdAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSec = ((nowMillis - createdAtMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "${diffSec}s"
            diffSec < 3600L -> "${diffSec / 60L}m"
            diffSec < 86_400L -> "${diffSec / 3600L}h"
            diffSec < 2_592_000L -> "${diffSec / 86_400L}d"
            else -> "${diffSec / 2_592_000L}mo"
        }
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd.MM HH:mm:ss", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatShortTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return sdf.format(Date(millis))
    }

    fun shortenAddress(address: String): String {
        if (address.length <= 12) return address
        return "${address.take(5)}...${address.takeLast(4)}"
    }
}
