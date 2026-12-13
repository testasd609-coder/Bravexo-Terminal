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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.remote.IpfsImageResolver
import com.example.domain.model.DisplayCurrency
import com.example.domain.model.LaunchpadFilter
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBgSurface
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoCobalt
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoMist
import com.example.ui.theme.BravexoNeonCyan
import com.example.ui.theme.BravexoSapphire
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.launchpadAccentColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-accelerated Cosmic Cyber-Glass backdrop:
 * - Deep obsidian-navy base with subtle cyber horizon grid (cached via drawWithCache -> zero scroll jank)
 * - Dual sapphire-teal-violet aurora bloom
 * - Smooth isolated luminous plasma light wave ribbon across the top header zone
 */
@Composable
fun BravexoAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Isolated static atmospheric backdrop layer: single cached grid Path + cached Brushes
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val baseBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to BravexoBgDeep,
                            0.38f to BravexoBgSurface,
                            0.75f to Color(0xFF040918),
                            1.0f to BravexoBgDeep
                        )
                    )
                    val topLeftAura = Brush.radialGradient(
                        colors = listOf(
                            BravexoCobalt.copy(alpha = 0.28f),
                            BravexoBrandBlue.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.22f, h * 0.06f),
                        radius = (w * 0.90f).coerceAtLeast(1f)
                    )
                    val topRightTealAura = Brush.radialGradient(
                        colors = listOf(
                            BravexoBrandTeal.copy(alpha = 0.16f),
                            BravexoAuroraViolet.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.85f, h * 0.16f),
                        radius = (w * 0.75f).coerceAtLeast(1f)
                    )
                    val bottomVioletAura = Brush.radialGradient(
                        colors = listOf(
                            BravexoAuroraViolet.copy(alpha = 0.12f),
                            BravexoCobalt.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.94f),
                        radius = (w * 0.82f).coerceAtLeast(1f)
                    )
                    val gridPath = Path().apply {
                        val step = 84f
                        val maxY = h * 0.42f
                        var x = 0f
                        while (x <= w) {
                            moveTo(x, 0f)
                            lineTo(x, maxY)
                            x += step
                        }
                        var y = 0f
                        while (y <= maxY) {
                            moveTo(0f, y)
                            lineTo(w, y)
                            y += step
                        }
                    }
                    val gridBrush = Brush.verticalGradient(
                        colors = listOf(
                            BravexoBrandTeal.copy(alpha = 0.055f),
                            BravexoBrandBlue.copy(alpha = 0.025f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = (h * 0.42f).coerceAtLeast(1f)
                    )
                    val gridStroke = Stroke(width = 1f)

                    onDrawBehind {
                        drawRect(brush = baseBrush)
                        drawRect(brush = topLeftAura)
                        drawRect(brush = topRightTealAura)
                        drawRect(brush = bottomVioletAura)
                        drawPath(path = gridPath, brush = gridBrush, style = gridStroke)
                    }
                }
        )
        // Isolated top aurora wave so its animation NEVER invalidates the static background or children
        AuroraTopWaveRibbon(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .align(Alignment.TopCenter)
        )
        content()
    }
}

@Composable
private fun AuroraTopWaveRibbon(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "bravexo_aurora_wave")
    val phaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val wavePath = remember { Path() }
    val crestPath = remember { Path() }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val baseY = h * 0.62f
            val amp = 18f
            val steps = 20
            val fillBrush = Brush.verticalGradient(
                colors = listOf(
                    BravexoBrandBlue.copy(alpha = 0.14f),
                    BravexoBrandTeal.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h.coerceAtLeast(1f)
            )
            val crestBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    BravexoBrandBlue.copy(alpha = 0.38f),
                    BravexoBrandTeal.copy(alpha = 0.52f),
                    BravexoAuroraViolet.copy(alpha = 0.30f),
                    Color.Transparent
                )
            )
            val crestStroke = Stroke(width = 2.4f, cap = StrokeCap.Round)

            onDrawBehind {
                val phase = phaseState.value
                wavePath.reset()
                crestPath.reset()
                wavePath.moveTo(0f, 0f)
                wavePath.lineTo(0f, baseY)
                for (i in 0..steps) {
                    val frac = i / steps.toFloat()
                    val x = w * frac
                    val y = baseY +
                        sin(frac * 2.2f * PI.toFloat() + phase) * amp +
                        cos(frac * 3.8f * PI.toFloat() - phase * 0.65f) * (amp * 0.35f)
                    wavePath.lineTo(x, y)
                    if (i == 0) crestPath.moveTo(x, y) else crestPath.lineTo(x, y)
                }
                wavePath.lineTo(w, 0f)
                wavePath.close()

                drawPath(path = wavePath, brush = fillBrush)
                drawPath(path = crestPath, brush = crestBrush, style = crestStroke)
            }
        }
    )
}

/**
 * Upgraded Glassmorphism Card with top specular sheen & crisp 1dp border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    borderColor: Color = BravexoGlassBorder,
    fillColor: Color = BravexoGlassFill,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = fillColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    borderColor.copy(alpha = (borderColor.alpha * 1.45f).coerceAtMost(0.95f)),
                    borderColor.copy(alpha = (borderColor.alpha * 0.65f).coerceAtLeast(0.14f)),
                    BravexoBrandTeal.copy(alpha = 0.22f)
                )
            )
        ),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BravexoIceLight.copy(alpha = 0.055f),
                            Color.Transparent,
                            BravexoBgDeep.copy(alpha = 0.16f)
                        )
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * High-impact Hero Neon Glass Card with vibrant prism rim and internal atmospheric glow.
 */
@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentStart: Color = BravexoBrandBlue,
    accentEnd: Color = BravexoBrandTeal,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color(0xD80A152C),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentStart.copy(alpha = 0.85f),
                    accentEnd.copy(alpha = 0.72f),
                    BravexoAuroraViolet.copy(alpha = 0.45f)
                )
            )
        ),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentStart.copy(alpha = 0.16f),
                            Color(0x00071226),
                            accentEnd.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Official bravexo.pl logo (exact 32x32 split X-arms, ascending cyan-teal gradient slash,
 * and luminous apex spark orb at (26,6)) with smooth dark-blue glassmorphism aura and
 * gentle animated orbital motion.
 */
@Composable
fun BravexoMorphingLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    speedMultiplier: Float = 1f,
    accentColor: Color = BravexoBrandTeal,
    glowIntensity: Float = 1f
) {
    val infinite = rememberInfiniteTransition(label = "bravexo_official_logo")
    val safeSpeed = speedMultiplier.coerceIn(0.25f, 3.0f)
    val rotationDuration = (9600 / safeSpeed).toInt().coerceAtLeast(1800)
    val pulseDuration = (2600 / safeSpeed).toInt().coerceAtLeast(800)

    val angleState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = rotationDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_rotation"
    )
    val sparkPulseState = infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spark_pulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val minDim = minOf(w, h).coerceAtLeast(1f)
                val s = (minDim / 32f) * 0.84f

                fun pt(vx: Float, vy: Float): Offset = Offset(
                    x = cx + (vx - 16f) * s,
                    y = cy + (vy - 16f) * s
                )

                val p66 = pt(6f, 6f)
                val p114 = pt(11.4f, 11.4f)
                val p206 = pt(20.6f, 20.6f)
                val p2626 = pt(26f, 26f)
                val p626 = pt(6f, 26f)
                val apex = pt(26f, 6f)
                val orbHighlight = pt(25.35f, 5.35f)
                val outerRadius = (minDim * 0.54f).coerceAtLeast(1f)

                val outerGlowBrush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = (0.34f * glowIntensity).coerceIn(0f, 0.72f)),
                        BravexoCobalt.copy(alpha = (0.18f * glowIntensity).coerceIn(0f, 0.45f)),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerRadius
                )
                val slashBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to BravexoBrandBlue,
                        0.48f to BravexoBrandTeal,
                        0.82f to BravexoMist,
                        1.00f to BravexoBrandTeal
                    ),
                    start = pt(5f, 27f),
                    end = pt(27f, 5f)
                )
                val orbBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.98f),
                        0.46f to BravexoBrandTeal.copy(alpha = 0.96f),
                        1.00f to BravexoBrandBlue.copy(alpha = 0.92f)
                    ),
                    center = pt(25.4f, 5.3f),
                    radius = (2.6f * s).coerceAtLeast(1f)
                )
                val haloColor = BravexoBrandTeal.copy(alpha = (0.28f * glowIntensity).coerceIn(0.1f, 0.65f))
                val haloRingColor = BravexoMist.copy(alpha = 0.55f)
                val haloStroke = Stroke(width = 0.55f * s)

                onDrawBehind {
                    drawCircle(
                        brush = outerGlowBrush,
                        radius = outerRadius,
                        center = Offset(cx, cy)
                    )
                    rotate(degrees = angleState.value, pivot = Offset(cx, cy)) {
                        drawLine(
                            color = BravexoTextPrimary,
                            start = p66,
                            end = p114,
                            strokeWidth = 3.9f * s,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = BravexoTextPrimary,
                            start = p206,
                            end = p2626,
                            strokeWidth = 3.9f * s,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            brush = slashBrush,
                            start = p626,
                            end = apex,
                            strokeWidth = 4.1f * s,
                            cap = StrokeCap.Round
                        )
                        val haloRadius = 3.8f * s * sparkPulseState.value
                        drawCircle(
                            color = haloColor,
                            radius = haloRadius,
                            center = apex
                        )
                        drawCircle(
                            color = haloRingColor,
                            radius = haloRadius,
                            center = apex,
                            style = haloStroke
                        )
                        drawCircle(
                            brush = orbBrush,
                            radius = 2.0f * s,
                            center = apex
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.95f),
                            radius = 0.65f * s,
                            center = orbHighlight
                        )
                    }
                }
            }
    )
}

/**
 * Ultra-smooth Coil token avatar with explicit size(128) downsampling and memory/disk caching.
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

    val request = remember(activeUrl) {
        if (activeUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(activeUrl)
            .size(128)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }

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
        if (request != null) {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = "Avatar $symbol",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    if (candidateIdx + 1 < candidates.size) {
                        candidateIdx++
                    }
                },
                loading = { TokenMonogramFallback(symbol = symbol, size = size) },
                error = { TokenMonogramFallback(symbol = symbol, size = size) }
            )
        } else {
            TokenMonogramFallback(symbol = symbol, size = size)
        }
    }
}

/**
 * Axiom/Pump.fun-inspired Circular Progress Ring Token Avatar with launchpad glow ring!
 */
@Composable
fun CircularCurveTokenAvatar(
    imageUri: String,
    symbol: String,
    launchpad: String,
    progressPercent: Double,
    isMigrated: Boolean,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val lpColor = launchpadAccentColor(launchpad)
    val sweepAngle = if (isMigrated) 360f else (progressPercent.coerceIn(2.0, 100.0) * 3.6).toFloat()
    val ringColor = when {
        isMigrated -> BravexoBuyGreen
        progressPercent >= 65.0 -> BravexoWarnAmber
        else -> lpColor
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            // Track
            drawArc(
                color = BravexoMidnight,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Soft outer neon halo
            drawArc(
                color = ringColor.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx * 2.1f, cap = StrokeCap.Round)
            )
            // Crisp active progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(ringColor, BravexoBrandTeal, ringColor)
                ),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        TokenAvatar(
            imageUri = imageUri,
            symbol = symbol,
            size = size - 8.dp
        )

        // Bottom-right launchpad indicator dot
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(13.dp)
                .clip(CircleShape)
                .background(BravexoBgDeep)
                .border(1.2.dp, lpColor, CircleShape)
                .padding(2.5.dp)
                .clip(CircleShape)
                .background(lpColor)
        )
    }
}

@Composable
fun LaunchpadBadge(
    launchpadKey: String,
    modifier: Modifier = Modifier
) {
    val lp = LaunchpadFilter.fromKey(launchpadKey)
    val accent = launchpadAccentColor(lp.key)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = lp.shortTag,
            style = MonoMetricSmall,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
fun SocialAndAuditStrip(
    twitter: String,
    website: String,
    telegram: String,
    mintAuthDisabled: Boolean,
    freezeAuthDisabled: Boolean,
    isVerified: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isVerified) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Zweryfikowany",
                tint = BravexoNeonCyan,
                modifier = Modifier.size(13.dp)
            )
        }
        if (mintAuthDisabled && freezeAuthDisabled) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Bezpieczny kontrakt (No Mint / No Freeze)",
                tint = BravexoBuyGreen,
                modifier = Modifier.size(13.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Aktywne uprawnienia Mint/Freeze",
                tint = BravexoSellRose,
                modifier = Modifier.size(13.dp)
            )
        }
        if (twitter.isNotBlank()) {
            Icon(
                imageVector = Icons.Rounded.AlternateEmail,
                contentDescription = "Posiada X / Twitter",
                tint = BravexoIceLight,
                modifier = Modifier.size(12.dp)
            )
        }
        if (website.isNotBlank()) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = "Posiada strone www",
                tint = BravexoBrandTeal,
                modifier = Modifier.size(12.dp)
            )
        }
        if (telegram.isNotBlank()) {
            Icon(
                imageVector = Icons.Rounded.Send,
                contentDescription = "Posiada Telegram",
                tint = BravexoBrandBlue,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun TokenMonogramFallback(symbol: String, size: Dp) {
    val clean = symbol.trim().uppercase().take(3).ifBlank { "SOL" }
    val fontSize = when {
        size >= 48.dp -> 14.sp
        size >= 36.dp -> 11.sp
        else -> 9.sp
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
        isMigrated -> Brush.horizontalGradient(listOf(BravexoBuyGreen, BravexoBrandTeal, BravexoIcePrimary))
        progressPercent >= 65.0 -> Brush.horizontalGradient(listOf(BravexoWarnAmber, BravexoBuyGreen))
        else -> Brush.horizontalGradient(listOf(BravexoCobalt, BravexoBrandBlue, BravexoBrandTeal))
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
    private val fullDateFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd.MM HH:mm:ss", Locale.US)
    }
    private val shortTimeFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    }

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

    fun formatCountCompact(value: Int): String = when {
        value >= 1_000_000 -> "${String.format(Locale.US, "%.1f", value / 1_000_000.0)}M"
        value >= 1_000 -> "${String.format(Locale.US, "%.1f", value / 1_000.0)}K"
        else -> "$value"
    }

    fun formatSol(value: Double, decimals: Int = 3): String {
        return "${String.format(Locale.US, "%.${decimals}f", value)} SOL"
    }

    fun formatUsdc(value: Double, decimals: Int = 2): String {
        return "$${String.format(Locale.US, "%.${decimals}f", value)} USDC"
    }

    fun formatCurrencyAmount(
        solValue: Double,
        solPriceUsd: Double,
        currency: DisplayCurrency,
        solDecimals: Int = 3
    ): String {
        return when (currency) {
            DisplayCurrency.SOL -> formatSol(solValue, solDecimals)
            DisplayCurrency.USD -> formatUsdCompact(solValue * solPriceUsd)
        }
    }

    fun formatSecondaryCurrencyAmount(
        solValue: Double,
        solPriceUsd: Double,
        currency: DisplayCurrency,
        solDecimals: Int = 3
    ): String {
        return when (currency) {
            DisplayCurrency.SOL -> formatUsdCompact(solValue * solPriceUsd)
            DisplayCurrency.USD -> formatSol(solValue, solDecimals)
        }
    }

    fun formatSignedCurrencyAmount(
        solValue: Double,
        solPriceUsd: Double,
        currency: DisplayCurrency,
        solDecimals: Int = 3
    ): String {
        return when (currency) {
            DisplayCurrency.SOL -> formatSignedSol(solValue, solDecimals)
            DisplayCurrency.USD -> formatSignedUsd(solValue * solPriceUsd)
        }
    }

    fun formatSignedSecondaryCurrencyAmount(
        solValue: Double,
        solPriceUsd: Double,
        currency: DisplayCurrency,
        solDecimals: Int = 3
    ): String {
        return when (currency) {
            DisplayCurrency.SOL -> formatSignedUsd(solValue * solPriceUsd)
            DisplayCurrency.USD -> formatSignedSol(solValue, solDecimals)
        }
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
        return fullDateFmt.get()?.format(Date(millis)) ?: ""
    }

    fun formatShortTime(millis: Long): String {
        return shortTimeFmt.get()?.format(Date(millis)) ?: ""
    }

    fun shortenAddress(address: String): String {
        if (address.length <= 12) return address
        return "${address.take(5)}...${address.takeLast(4)}"
    }
}
