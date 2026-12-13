package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TradeFillEntity
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.ChartStyle
import com.example.domain.model.ChartValueMode
import com.example.domain.model.OhlcvCandle
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale
import kotlin.math.abs

/**
 * Interactive Compose Canvas Candlestick / Area chart with volume histogram,
 * touch scrubbing OHLCV readout, MCap($)/Price(SOL) conversion, and separate
 * user paper trade markers (B / S) that never contaminate market candles.
 */
@Composable
fun InteractiveCandlestickChart(
    candles: List<OhlcvCandle>,
    userFills: List<TradeFillEntity>,
    chartStyle: ChartStyle,
    valueMode: ChartValueMode,
    solPriceUsd: Double,
    totalSupply: Double,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val visibleCandles = remember(candles) { candles.takeLast(64) }
    var inspectedIndex by remember(visibleCandles) { mutableStateOf<Int?>(null) }

    val supply = if (totalSupply > 0.0) totalSupply else BondingCurveMath.DEFAULT_TOTAL_SUPPLY
    val valueFactor = if (valueMode == ChartValueMode.MCAP_USD) supply * solPriceUsd else 1.0

    val activeCandle = inspectedIndex?.let { visibleCandles.getOrNull(it) } ?: visibleCandles.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BravexoBgDeep.copy(alpha = 0.88f))
            .border(1.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        // Live OHLCV Readout Strip
        if (activeCandle != null) {
            val isBull = activeCandle.close >= activeCandle.open
            val color = if (isBull) BravexoBuyGreen else BravexoSellRose
            val fmt: (Double) -> String = { rawPriceSol ->
                val v = rawPriceSol * valueFactor
                if (valueMode == ChartValueMode.MCAP_USD) BravexoFormat.formatUsdCompact(v)
                else BravexoFormat.formatPriceSol(v)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "O ${fmt(activeCandle.open)}  H ${fmt(activeCandle.high)}  L ${fmt(activeCandle.low)}  C ${fmt(activeCandle.close)}",
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = color,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Vol ${String.format(Locale.US, "%.2f", activeCandle.volumeSol)} SOL",
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoIceLight
                )
                Text(
                    text = BravexoFormat.formatShortTime(activeCandle.timestampSec * 1000L),
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoTextMuted
                )
            }
        } else {
            Text(
                text = if (isLoading) "Pobieranie realnych swiec OHLCV..." else "Oczekiwanie na realne transakcje z Pump.fun...",
                style = MonoMetricSmall,
                fontSize = 10.sp,
                color = BravexoTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .testTag("analyzer_chart_canvas"),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading && visibleCandles.isEmpty()) {
                CircularProgressIndicator(
                    color = BravexoIcePrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
            } else if (visibleCandles.isEmpty()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Brak swiec historycznych dla tego interwalu",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                    Text(
                        text = "Swiece buduja sie na zywo wylacznie z realnych transakcji on-chain",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = BravexoTextMuted
                    )
                }
            } else {
                val axisPaint = remember {
                    android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 24f
                        color = android.graphics.Color.parseColor("#94A3B8")
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                }
                val markerTextPaint = remember {
                    android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 22f
                        color = android.graphics.Color.parseColor("#030712")
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(visibleCandles) {
                            detectTapGestures { offset ->
                                val plotW = size.width - 145f
                                if (plotW > 0f && visibleCandles.isNotEmpty()) {
                                    val idx = ((offset.x / plotW) * visibleCandles.size)
                                        .toInt()
                                        .coerceIn(0, visibleCandles.lastIndex)
                                    inspectedIndex = if (inspectedIndex == idx) null else idx
                                }
                            }
                        }
                        .pointerInput(visibleCandles) {
                            detectHorizontalDragGestures(
                                onDragEnd = { inspectedIndex = null },
                                onDragCancel = { inspectedIndex = null }
                            ) { change, _ ->
                                val plotW = size.width - 145f
                                if (plotW > 0f && visibleCandles.isNotEmpty()) {
                                    val idx = ((change.position.x / plotW) * visibleCandles.size)
                                        .toInt()
                                        .coerceIn(0, visibleCandles.lastIndex)
                                    inspectedIndex = idx
                                }
                            }
                        }
                ) {
                    val rightAxisW = 140f
                    val plotWidth = (size.width - rightAxisW).coerceAtLeast(60f)
                    val totalH = size.height
                    val priceTop = 10f
                    val priceBottom = totalH * 0.74f
                    val priceH = (priceBottom - priceTop).coerceAtLeast(40f)
                    val volTop = totalH * 0.78f
                    val volBottom = totalH - 4f
                    val volH = (volBottom - volTop).coerceAtLeast(20f)

                    val rawMin = visibleCandles.minOf { it.low } * valueFactor
                    val rawMax = visibleCandles.maxOf { it.high } * valueFactor
                    val pad = ((rawMax - rawMin) * 0.12).takeIf { it > 0.0 } ?: (rawMax * 0.08).coerceAtLeast(1e-12)
                    val minVal = (rawMin - pad).coerceAtLeast(0.0)
                    val maxVal = rawMax + pad
                    val range = (maxVal - minVal).coerceAtLeast(1e-12)

                    val maxVol = visibleCandles.maxOf { it.volumeSol }.coerceAtLeast(0.001)

                    fun yForValue(v: Double): Float {
                        val ratio = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                        return priceBottom - ratio * priceH
                    }

                    // Horizontal dashed grid + right axis labels
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    for (g in 0..3) {
                        val frac = g / 3f
                        val y = priceTop + frac * priceH
                        drawLine(
                            color = BravexoGlassBorder.copy(alpha = 0.35f),
                            start = Offset(0f, y),
                            end = Offset(plotWidth, y),
                            strokeWidth = 1f,
                            pathEffect = dashEffect
                        )
                        val labelVal = maxVal - frac * range
                        val txt = if (valueMode == ChartValueMode.MCAP_USD) {
                            BravexoFormat.formatUsdCompact(labelVal)
                        } else {
                            BravexoFormat.formatPriceSol(labelVal)
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            txt,
                            plotWidth + 8f,
                            y + 8f,
                            axisPaint
                        )
                    }

                    val stepX = plotWidth / visibleCandles.size.coerceAtLeast(1)
                    val candleWidth = (stepX * 0.62f).coerceIn(3f, 18f)

                    // Draw Volume Histogram first
                    visibleCandles.forEachIndexed { idx, c ->
                        val cx = idx * stepX + stepX * 0.5f
                        val vh = ((c.volumeSol / maxVol).toFloat().coerceIn(0.05f, 1f)) * volH
                        val col = if (c.close >= c.open) BravexoBuyGreen.copy(alpha = 0.42f) else BravexoSellRose.copy(alpha = 0.42f)
                        drawRect(
                            color = col,
                            topLeft = Offset(cx - candleWidth / 2f, volBottom - vh),
                            size = Size(candleWidth, vh)
                        )
                    }

                    // Draw Candles or Area Line
                    if (chartStyle == ChartStyle.CANDLES) {
                        visibleCandles.forEachIndexed { idx, c ->
                            val cx = idx * stepX + stepX * 0.5f
                            val yOpen = yForValue(c.open * valueFactor)
                            val yClose = yForValue(c.close * valueFactor)
                            val yHigh = yForValue(c.high * valueFactor)
                            val yLow = yForValue(c.low * valueFactor)
                            val isBull = c.close >= c.open
                            val col = if (isBull) BravexoBuyGreen else BravexoSellRose

                            // Wick
                            drawLine(
                                color = col,
                                start = Offset(cx, yHigh),
                                end = Offset(cx, yLow),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                            // Body
                            val top = minOf(yOpen, yClose)
                            val bodyH = abs(yClose - yOpen).coerceAtLeast(2.5f)
                            drawRect(
                                color = col,
                                topLeft = Offset(cx - candleWidth / 2f, top),
                                size = Size(candleWidth, bodyH)
                            )
                        }
                    } else {
                        val linePath = Path()
                        val areaPath = Path()
                        visibleCandles.forEachIndexed { idx, c ->
                            val cx = idx * stepX + stepX * 0.5f
                            val cy = yForValue(c.close * valueFactor)
                            if (idx == 0) {
                                linePath.moveTo(cx, cy)
                                areaPath.moveTo(cx, priceBottom)
                                areaPath.lineTo(cx, cy)
                            } else {
                                linePath.lineTo(cx, cy)
                                areaPath.lineTo(cx, cy)
                            }
                            if (idx == visibleCandles.lastIndex) {
                                areaPath.lineTo(cx, priceBottom)
                                areaPath.close()
                            }
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    BravexoIcePrimary.copy(alpha = 0.36f),
                                    BravexoIcePrimary.copy(alpha = 0.02f)
                                ),
                                startY = priceTop,
                                endY = priceBottom
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = BravexoIceLight,
                            style = Stroke(width = 3f, cap = StrokeCap.Round)
                        )
                    }

                    // Current price horizontal marker line
                    val lastCloseY = yForValue(visibleCandles.last().close * valueFactor)
                    drawLine(
                        color = BravexoIcePrimary.copy(alpha = 0.65f),
                        start = Offset(0f, lastCloseY),
                        end = Offset(plotWidth, lastCloseY),
                        strokeWidth = 1.5f,
                        pathEffect = dashEffect
                    )

                    // Overlay User Paper Trade Markers (B / S) cleanly without altering candles
                    if (userFills.isNotEmpty()) {
                        val firstTs = visibleCandles.first().timestampSec
                        val lastTs = visibleCandles.last().timestampSec
                        for (fill in userFills) {
                            val fillSec = fill.timestampMillis / 1000L
                            val closestIdx = visibleCandles.indices.minByOrNull { idx ->
                                abs(visibleCandles[idx].timestampSec - fillSec)
                            } ?: continue
                            // Plot marker if within range or on the latest candle if recent
                            if (fillSec < firstTs - 3600L && closestIdx == 0) continue
                            val cx = closestIdx * stepX + stepX * 0.5f
                            val fillVal = fill.priceSol * valueFactor
                            val cy = if (fillVal in minVal..maxVal) {
                                yForValue(fillVal)
                            } else {
                                yForValue(visibleCandles[closestIdx].close * valueFactor)
                            }
                            val isBuy = fill.side == "BUY"
                            val markerColor = if (isBuy) BravexoBuyGreen else BravexoSellRose
                            val yOffset = if (isBuy) 14f else -14f
                            val markerCenter = Offset(cx, (cy + yOffset).coerceIn(priceTop + 14f, priceBottom - 14f))

                            drawCircle(
                                color = Color.White,
                                radius = 13.5f,
                                center = markerCenter
                            )
                            drawCircle(
                                color = markerColor,
                                radius = 11.5f,
                                center = markerCenter
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                if (isBuy) "B" else "S",
                                markerCenter.x,
                                markerCenter.y + 7.5f,
                                markerTextPaint
                            )
                        }
                    }

                    // Crosshair on touch inspection
                    inspectedIndex?.let { idx ->
                        val c = visibleCandles.getOrNull(idx) ?: return@let
                        val cx = idx * stepX + stepX * 0.5f
                        val cy = yForValue(c.close * valueFactor)
                        drawLine(
                            color = BravexoIceLight.copy(alpha = 0.7f),
                            start = Offset(cx, priceTop),
                            end = Offset(cx, volBottom),
                            strokeWidth = 1.5f
                        )
                        drawCircle(
                            color = BravexoIceLight,
                            radius = 5.5f,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
        }
    }
}
