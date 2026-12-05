package com.vsa.stockanalyzer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vsa.stockanalyzer.domain.model.Candle
import com.vsa.stockanalyzer.domain.model.VsaSignal
import com.vsa.stockanalyzer.ui.theme.AccentAmber
import com.vsa.stockanalyzer.ui.theme.BearishRed
import com.vsa.stockanalyzer.ui.theme.BorderDark
import com.vsa.stockanalyzer.ui.theme.BullishGreen
import com.vsa.stockanalyzer.ui.theme.CardDark
import com.vsa.stockanalyzer.ui.theme.TextPrimary
import com.vsa.stockanalyzer.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun VsaCandlestickChart(
    candles: List<Candle>,
    sma20: List<Double?>,
    volumeMa20: List<Double?>,
    signals: List<VsaSignal>,
    modifier: Modifier = Modifier
) {
    if (candles.isEmpty()) return

    val visibleCount = 42
    val maxStart = (candles.size - visibleCount).coerceAtLeast(0)
    var scrollOffset by remember(candles) { mutableFloatStateOf(maxStart.toFloat()) }
    var selectedIndex by remember(candles) { mutableStateOf<Int?>(candles.lastIndex) }

    val startIdx = scrollOffset.roundToInt().coerceIn(0, maxStart)
    val endIdx = (startIdx + visibleCount).coerceAtMost(candles.size)
    val visibleCandles = candles.subList(startIdx, endIdx)

    val signalMap = remember(signals) { signals.associateBy { it.index } }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardDark, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        // Tooltip phiên đang chọn
        val inspectedIdx = selectedIndex?.coerceIn(0, candles.lastIndex) ?: candles.lastIndex
        val inspected = candles[inspectedIdx]
        val inspectedSignal = signalMap[inspectedIdx]

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Phiên ${inspected.date}  |  Đóng: ${formatVal(inspected.close)}  |  Vol: ${formatVol(inspected.volume)}",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (inspectedSignal != null) {
                Text(
                    text = inspectedSignal.type.shortCode,
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(
                            if (inspectedSignal.type.isBullish) BullishGreen else BearishRed,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .padding(top = 8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(candles) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val step = dragAmount / (size.width / visibleCount.toFloat())
                            scrollOffset = (scrollOffset - step).coerceIn(0f, maxStart.toFloat())
                        }
                    }
                    .pointerInput(candles, startIdx) {
                        detectTapGestures { offset ->
                            val slotWidth = size.width.toFloat() / visibleCandles.size.coerceAtLeast(1)
                            val localIdx = (offset.x / slotWidth).toInt().coerceIn(0, visibleCandles.lastIndex)
                            selectedIndex = startIdx + localIdx
                        }
                    }
            ) {
                val width = size.width
                val height = size.height
                val priceChartHeight = height * 0.68f
                val volumeTop = height * 0.74f
                val volumeHeight = height * 0.24f

                val minPrice = visibleCandles.minOf { it.low } * 0.992
                val maxPrice = visibleCandles.maxOf { it.high } * 1.008
                val priceRange = (maxPrice - minPrice).coerceAtLeast(0.01)

                val maxVol = visibleCandles.maxOf { it.volume }.toFloat().coerceAtLeast(1f)
                val slotWidth = width / visibleCandles.size.coerceAtLeast(1)
                val candleBodyWidth = (slotWidth * 0.62f).coerceAtLeast(3f)

                // Grid lines
                for (g in 0..3) {
                    val y = priceChartHeight * (g / 3f)
                    drawLine(
                        color = BorderDark.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1f
                    )
                }

                val smaPath = Path()
                var smaStarted = false
                val volMaPath = Path()
                var volMaStarted = false

                visibleCandles.forEachIndexed { localIdx, c ->
                    val globalIdx = startIdx + localIdx
                    val centerX = localIdx * slotWidth + slotWidth / 2f

                    fun priceToY(p: Double): Float {
                        return (priceChartHeight - ((p - minPrice) / priceRange) * priceChartHeight).toFloat()
                    }

                    val color = if (c.isUpBar) BullishGreen else BearishRed
                    val highY = priceToY(c.high)
                    val lowY = priceToY(c.low)
                    val openY = priceToY(c.open)
                    val closeY = priceToY(c.close)

                    // Highlight selected candle
                    if (globalIdx == inspectedIdx) {
                        drawLine(
                            color = TextSecondary.copy(alpha = 0.35f),
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, height),
                            strokeWidth = 2f
                        )
                    }

                    // Wick
                    drawLine(
                        color = color,
                        start = Offset(centerX, highY),
                        end = Offset(centerX, lowY),
                        strokeWidth = 2f
                    )

                    // Body
                    val topBody = minOf(openY, closeY)
                    val bodyH = kotlin.math.abs(closeY - openY).coerceAtLeast(2f)
                    drawRect(
                        color = color,
                        topLeft = Offset(centerX - candleBodyWidth / 2f, topBody),
                        size = Size(candleBodyWidth, bodyH)
                    )

                    // Volume Bar
                    val vHeight = (c.volume / maxVol) * volumeHeight
                    drawRect(
                        color = color.copy(alpha = 0.7f),
                        topLeft = Offset(centerX - candleBodyWidth / 2f, volumeTop + volumeHeight - vHeight),
                        size = Size(candleBodyWidth, vHeight)
                    )

                    // SMA20
                    val smaVal = sma20.getOrNull(globalIdx)
                    if (smaVal != null) {
                        val sy = priceToY(smaVal)
                        if (!smaStarted) {
                            smaPath.moveTo(centerX, sy)
                            smaStarted = true
                        } else {
                            smaPath.lineTo(centerX, sy)
                        }
                    }

                    // Volume MA20
                    val vMa = volumeMa20.getOrNull(globalIdx)
                    if (vMa != null) {
                        val vy = volumeTop + volumeHeight - ((vMa.toFloat() / maxVol) * volumeHeight)
                        if (!volMaStarted) {
                            volMaPath.moveTo(centerX, vy)
                            volMaStarted = true
                        } else {
                            volMaPath.lineTo(centerX, vy)
                        }
                    }

                    // VSA Signal Badge on Chart
                    val sig = signalMap[globalIdx]
                    if (sig != null) {
                        val badgeColor = if (sig.type.isBullish) BullishGreen else BearishRed
                        val textResult = textMeasurer.measure(
                            text = sig.type.shortCode,
                            style = TextStyle(
                                color = Color.Black,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val badgeW = textResult.size.width + 6f
                        val badgeH = textResult.size.height + 4f
                        val badgeY = if (sig.type.isBullish) {
                            (lowY + 4f).coerceAtMost(priceChartHeight - badgeH)
                        } else {
                            (highY - badgeH - 4f).coerceAtLeast(0f)
                        }
                        drawRect(
                            color = badgeColor,
                            topLeft = Offset(centerX - badgeW / 2f, badgeY),
                            size = Size(badgeW, badgeH)
                        )
                        drawText(
                            textLayoutResult = textResult,
                            topLeft = Offset(centerX - textResult.size.width / 2f, badgeY + 2f)
                        )
                    }
                }

                if (smaStarted) {
                    drawPath(smaPath, color = AccentAmber, style = Stroke(width = 2.5f))
                }
                if (volMaStarted) {
                    drawPath(volMaPath, color = AccentAmber, style = Stroke(width = 2f))
                }
            }
        }

        Text(
            text = "Vuốt ngang để xem lịch sử • Chạm vào nến để xem chi tiết • Đường vàng: MA20",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

private fun formatVal(v: Double): String =
    if (v >= 1000) String.format("%,.0f", v) else String.format("%.2f", v)

private fun formatVol(v: Long): String = when {
    v >= 1_000_000 -> String.format("%.2fM", v / 1_000_000.0)
    v >= 1_000 -> String.format("%.1fK", v / 1_000.0)
    else -> v.toString()
}
