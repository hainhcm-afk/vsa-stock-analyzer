package com.vsa.stockanalyzer.domain.vsa

import com.vsa.stockanalyzer.domain.model.Candle
import com.vsa.stockanalyzer.domain.model.VsaAnalysisResult
import com.vsa.stockanalyzer.domain.model.VsaSignal
import com.vsa.stockanalyzer.domain.model.VsaSignalType
import com.vsa.stockanalyzer.domain.model.WyckoffPhase
import kotlin.math.roundToInt

object VsaAnalyzer {

    fun analyze(
        symbol: String,
        candles: List<Candle>,
        isLiveData: Boolean,
        dataSourceNote: String
    ): VsaAnalysisResult {
        if (candles.size < 25) {
            return VsaAnalysisResult(
                symbol = symbol,
                isLiveData = isLiveData,
                dataSourceNote = dataSourceNote,
                candles = candles,
                sma20 = List(candles.size) { null },
                volumeMa20 = List(candles.size) { null },
                signals = emptyList(),
                currentPhase = WyckoffPhase.SIDEWAY,
                overallScore = 50,
                recommendation = "Chưa đủ dữ liệu lịch sử (cần tối thiểu 25 phiên) để phân tích VSA."
            )
        }

        val sma20 = calculateSma(candles.map { it.close }, 20)
        val volumeMa20 = calculateSma(candles.map { it.volume.toDouble() }, 20)
        val spreadMa20 = calculateSma(candles.map { it.spread }, 20)

        val signals = mutableListOf<VsaSignal>()

        for (i in 21 until candles.size) {
            val c = candles[i]
            val prev1 = candles[i - 1]
            val prev2 = candles[i - 2]

            val avgVol = volumeMa20[i] ?: continue
            val avgSpread = spreadMa20[i] ?: continue
            val ma20 = sma20[i] ?: continue
            val ma20Prev = sma20[i - 5] ?: ma20

            val volRatio = if (avgVol > 0) c.volume / avgVol else 1.0
            val spreadRatio = if (avgSpread > 0) c.spread / avgSpread else 1.0
            val clv = c.closePosition
            val isUptrend = c.close > ma20 && ma20 >= ma20Prev
            val isDowntrend = c.close < ma20 && ma20 <= ma20Prev

            val lookbackLow = candles.subList(maxOf(0, i - 20), i).minOf { it.low }
            val lookbackHigh = candles.subList(maxOf(0, i - 20), i).maxOf { it.high }

            // 1. SPRING / SHAKEOUT: Phá đáy 20 phiên nhưng đóng cửa rút chân > 0.55
            if (c.low < lookbackLow && c.close > lookbackLow && clv >= 0.55) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.SPRING,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Giá thủng đáy 20 phiên (${formatPrice(lookbackLow)}) nhưng rút chân đóng cửa ở ${(clv * 100).roundToInt()}% biên độ nến, Vol = ${formatRatio(volRatio)}x MA20.",
                        strength = if (volRatio >= 1.2) 5 else 4
                    )
                )
                continue
            }

            // 2. UPTHRUST: Phá đỉnh 20 phiên nhưng bị bán ngược đóng cửa < 0.45
            if (c.high > lookbackHigh && c.close < lookbackHigh && clv <= 0.45 && volRatio >= 1.1) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.UPTHRUST,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Giá vượt đỉnh 20 phiên (${formatPrice(lookbackHigh)}) nhưng bị bán mạnh, đóng cửa ở ${(clv * 100).roundToInt()}% nến với Vol ${formatRatio(volRatio)}x MA20.",
                        strength = if (volRatio >= 1.5) 5 else 4
                    )
                )
                continue
            }

            // 3. SELLING CLIMAX: Giảm mạnh vùng đáy, Vol >= 1.8x, Spread >= 1.4x, bóng dưới dài
            if (isDowntrend && volRatio >= 1.8 && spreadRatio >= 1.4 && c.lowerWickRatio >= 0.35 && clv >= 0.35) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.SELLING_CLIMAX,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Cao trào bán hoảng loạn: Spread ${formatRatio(spreadRatio)}x, Vol đột biến ${formatRatio(volRatio)}x MA20 kèm bóng dưới rút chân ${(c.lowerWickRatio * 100).roundToInt()}%.",
                        strength = 5
                    )
                )
                continue
            }

            // 4. BUYING CLIMAX: Tăng mạnh vùng đỉnh, Vol >= 1.8x, Spread >= 1.3x, bóng trên dài
            if (isUptrend && volRatio >= 1.8 && spreadRatio >= 1.3 && c.upperWickRatio >= 0.35 && clv <= 0.6) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.BUYING_CLIMAX,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Cao trào mua vùng đỉnh: Vol ${formatRatio(volRatio)}x MA20 nhưng tạo râu nến trên ${(c.upperWickRatio * 100).roundToInt()}%, xuất hiện lực chốt lời lớn.",
                        strength = 5
                    )
                )
                continue
            }

            // 5. STOPPING VOLUME: Trong xu hướng giảm, Vol >= 1.5x, nến đóng cửa rút chân > 0.45
            if (isDowntrend && volRatio >= 1.5 && spreadRatio <= 1.25 && clv >= 0.45 && c.lowerWickRatio >= 0.3) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.STOPPING_VOLUME,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Khối lượng đỡ giá (${formatRatio(volRatio)}x MA20) trong xu hướng giảm, spread hẹp lại và đóng cửa ở ${(clv * 100).roundToInt()}% nến.",
                        strength = 4
                    )
                )
                continue
            }

            // 6. SIGN OF STRENGTH (SOS): Nến tăng, spread >= 1.25x, close >= 0.72, Vol >= 1.35x
            if (c.isUpBar && spreadRatio >= 1.25 && clv >= 0.72 && volRatio >= 1.35 && c.close > prev1.close) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.SIGN_OF_STRENGTH,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Cầu chủ động áp đảo: Nến tăng spread ${formatRatio(spreadRatio)}x, đóng cửa sát đỉnh (${(clv * 100).roundToInt()}%), Vol ${formatRatio(volRatio)}x MA20.",
                        strength = if (volRatio >= 1.7) 5 else 4
                    )
                )
                continue
            }

            // 7. SIGN OF WEAKNESS (SOW): Nến giảm, spread >= 1.25x, close <= 0.28, Vol >= 1.35x
            if (!c.isUpBar && spreadRatio >= 1.25 && clv <= 0.28 && volRatio >= 1.35 && c.close < prev1.close) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.SIGN_OF_WEAKNESS,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Cung áp đảo: Nến giảm spread ${formatRatio(spreadRatio)}x, đóng cửa gần đáy (${(clv * 100).roundToInt()}%), Vol ${formatRatio(volRatio)}x MA20.",
                        strength = if (volRatio >= 1.7) 5 else 4
                    )
                )
                continue
            }

            // 8. NO SUPPLY: Nến giảm nhẹ, spread <= 0.85x, Vol < 2 phiên trước & < 0.85x MA20
            if (c.close < prev1.close && spreadRatio <= 0.85 && c.volume < prev1.volume && c.volume < prev2.volume && volRatio <= 0.85) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.NO_SUPPLY,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Cạn cung: Giá giảm nhẹ với spread hẹp (${formatRatio(spreadRatio)}x) và Vol thấp hơn 2 phiên trước (${formatRatio(volRatio)}x MA20).",
                        strength = if (isUptrend) 4 else 3
                    )
                )
                continue
            }

            // 9. TEST FOR SUPPLY: Nến có bóng dưới >= 0.4, Vol <= 0.75x MA20
            if (c.lowerWickRatio >= 0.4 && clv >= 0.55 && volRatio <= 0.75 && spreadRatio <= 1.0) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.TEST_FOR_SUPPLY,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Kiểm tra cung thành công: Rút chân ${(c.lowerWickRatio * 100).roundToInt()}% với Vol cạn kiệt (${formatRatio(volRatio)}x MA20).",
                        strength = 3
                    )
                )
                continue
            }

            // 10. NO DEMAND: Nến tăng yếu, spread <= 0.85x, Vol < 2 phiên trước & < 0.85x MA20
            if (c.close > prev1.close && spreadRatio <= 0.85 && c.volume < prev1.volume && c.volume < prev2.volume && volRatio <= 0.85) {
                signals.add(
                    VsaSignal(
                        index = i,
                        date = c.date,
                        type = VsaSignalType.NO_DEMAND,
                        price = c.close,
                        volumeRatio = volRatio,
                        spreadRatio = spreadRatio,
                        closePosition = clv,
                        detailReason = "Cạn cầu: Giá hồi tăng nhẹ với spread hẹp (${formatRatio(spreadRatio)}x) nhưng Vol yếu hơn 2 phiên trước (${formatRatio(volRatio)}x MA20).",
                        strength = if (isDowntrend) 4 else 3
                    )
                )
            }
        }

        val recentSignals = signals.filter { it.index >= candles.size - 15 }
        val bullishWeight = recentSignals.filter { it.type.isBullish }.sumOf { it.strength }
        val bearishWeight = recentSignals.filter { !it.type.isBullish }.sumOf { it.strength }

        val lastClose = candles.last().close
        val lastMa20 = sma20.last() ?: lastClose
        val prevMa20 = sma20.getOrNull(candles.size - 10) ?: lastMa20
        val trendUp = lastClose > lastMa20 && lastMa20 > prevMa20
        val trendDown = lastClose < lastMa20 && lastMa20 < prevMa20

        val phase = when {
            trendUp && bearishWeight > bullishWeight + 3 -> WyckoffPhase.DISTRIBUTION
            trendUp -> WyckoffPhase.MARKUP
            trendDown && bullishWeight > bearishWeight + 2 -> WyckoffPhase.ACCUMULATION
            trendDown -> WyckoffPhase.MARKDOWN
            else -> if (bullishWeight >= bearishWeight) WyckoffPhase.ACCUMULATION else WyckoffPhase.SIDEWAY
        }

        var score = 50 + (bullishWeight - bearishWeight) * 4
        if (lastClose > lastMa20) score += 10 else score -= 10
        score = score.coerceIn(10, 95)

        val recommendation = when {
            score >= 70 -> "Tích cực (Ưu tiên nắm giữ / Canh mua khi test cung Vol thấp). Dòng tiền lớn đang ủng hộ xu hướng tăng."
            score >= 55 -> "Khả quan nhẹ. Quan sát thêm phiên xác nhận SOS hoặc No Supply quanh vùng hỗ trợ MA20."
            score >= 40 -> "Trung tính / Giằng co. Chưa có lợi thế rõ ràng giữa cung và cầu, hạn chế mua đuổi."
            else -> "Rủi ro cao (Thận trọng / Hạ tỷ trọng). Xuất hiện nhiều dấu hiệu cung áp đảo hoặc cạn cầu."
        }

        return VsaAnalysisResult(
            symbol = symbol,
            isLiveData = isLiveData,
            dataSourceNote = dataSourceNote,
            candles = candles,
            sma20 = sma20,
            volumeMa20 = volumeMa20,
            signals = signals.sortedByDescending { it.index },
            currentPhase = phase,
            overallScore = score,
            recommendation = recommendation
        )
    }

    private fun calculateSma(values: List<Double>, period: Int): List<Double?> {
        val result = MutableList<Double?>(values.size) { null }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) {
                sum -= values[i - period]
            }
            if (i >= period - 1) {
                result[i] = sum / period
            }
        }
        return result
    }

    private fun formatPrice(v: Double): String =
        if (v >= 1000) String.format("%,.0f", v) else String.format("%.2f", v)

    private fun formatRatio(v: Double): String = String.format("%.2f", v)
}
