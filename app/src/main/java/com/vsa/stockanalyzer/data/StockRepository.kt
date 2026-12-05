package com.vsa.stockanalyzer.data

import com.vsa.stockanalyzer.domain.model.Candle
import com.vsa.stockanalyzer.domain.model.VsaAnalysisResult
import com.vsa.stockanalyzer.domain.vsa.VsaAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

class StockRepository {

    private val popularVnSymbols = setOf(
        "HPG", "VCB", "FPT", "MWG", "SSI", "VHM", "VIC", "TCB", "MBB",
        "ACB", "VPB", "STB", "VNM", "MSN", "GAS", "PNJ", "REE", "VND", "HCM", "DIG"
    )

    suspend fun fetchAndAnalyze(rawSymbol: String): VsaAnalysisResult = withContext(Dispatchers.IO) {
        val cleanSymbol = rawSymbol.trim().uppercase(Locale.ROOT)
        val querySymbol = if (!cleanSymbol.contains(".") && cleanSymbol in popularVnSymbols) {
            "$cleanSymbol.VN"
        } else {
            cleanSymbol
        }

        val liveCandles = runCatching { fetchYahooFinance(querySymbol) }.getOrNull()
        if (!liveCandles.isNullOrEmpty() && liveCandles.size >= 30) {
            return@withContext VsaAnalyzer.analyze(
                symbol = cleanSymbol,
                candles = liveCandles,
                isLiveData = true,
                dataSourceNote = "Dữ liệu thực tế 6 tháng ($querySymbol)"
            )
        }

        // Fallback dữ liệu mẫu chuẩn VSA để luôn trải nghiệm được khi offline
        val sampleCandles = generateRealisticSampleCandles(cleanSymbol)
        return@withContext VsaAnalyzer.analyze(
            symbol = cleanSymbol,
            candles = sampleCandles,
            isLiveData = false,
            dataSourceNote = "Chế độ dữ liệu mô phỏng (Offline / Không lấy được API)"
        )
    }

    private fun fetchYahooFinance(symbol: String): List<Candle> {
        val urlString = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?range=6mo&interval=1d"
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }

        val code = conn.responseCode
        if (code != HttpURLConnection.HTTP_OK) {
            throw IllegalStateException("HTTP $code")
        }

        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(body)
        val result = root.getJSONObject("chart")
            .getJSONArray("result")
            .getJSONObject(0)

        val timestamps = result.getJSONArray("timestamp")
        val quote = result.getJSONObject("indicators")
            .getJSONArray("quote")
            .getJSONObject(0)

        val opens = quote.getJSONArray("open")
        val highs = quote.getJSONArray("high")
        val lows = quote.getJSONArray("low")
        val closes = quote.getJSONArray("close")
        val volumes = quote.getJSONArray("volume")

        val dateFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
        val candles = mutableListOf<Candle>()

        for (i in 0 until timestamps.length()) {
            if (opens.isNull(i) || highs.isNull(i) || lows.isNull(i) || closes.isNull(i) || volumes.isNull(i)) {
                continue
            }
            val ts = timestamps.getLong(i) * 1000L
            val dateStr = dateFormat.format(Date(ts))
            val o = opens.getDouble(i)
            val h = highs.getDouble(i)
            val l = lows.getDouble(i)
            val c = closes.getDouble(i)
            val v = volumes.getLong(i)
            if (v > 0 && h >= l) {
                candles.add(Candle(dateStr, o, h, l, c, v))
            }
        }
        return candles
    }

    private fun generateRealisticSampleCandles(symbol: String): List<Candle> {
        val basePrice = when (symbol) {
            "FPT" -> 132000.0
            "VCB" -> 91000.0
            "HPG" -> 26500.0
            "MWG" -> 61000.0
            "SSI" -> 25800.0
            "AAPL" -> 225.0
            else -> 32000.0
        }
        val baseVol = if (basePrice > 1000) 8_500_000L else 35_000_000L
        val candles = mutableListOf<Candle>()
        var price = basePrice * 0.92
        val dateFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        for (i in 0 until 90) {
            val ts = now - (90 - i) * dayMs
            val dateStr = dateFormat.format(Date(ts))
            val wave = sin(i * 0.18) * 0.015
            var changePct = wave + ((i % 5) - 2) * 0.004
            var volMult = 0.85 + abs(sin(i * 0.7)) * 0.45
            var wickDown = 0.005
            var wickUp = 0.005

            // Chèn các mẫu hình VSA điển hình để minh họa rõ ràng
            when (i) {
                32 -> { // Stopping Volume
                    changePct = -0.018
                    volMult = 1.95
                    wickDown = 0.024
                }
                38 -> { // Spring
                    changePct = 0.012
                    volMult = 1.45
                    wickDown = 0.028
                }
                44 -> { // Sign of Strength (SOS)
                    changePct = 0.036
                    volMult = 2.1
                }
                52 -> { // No Supply
                    changePct = -0.004
                    volMult = 0.48
                }
                65 -> { // Upthrust
                    changePct = -0.014
                    volMult = 1.75
                    wickUp = 0.026
                }
                78 -> { // Test Supply
                    changePct = 0.006
                    volMult = 0.52
                    wickDown = 0.016
                }
                84 -> { // SOS Break
                    changePct = 0.032
                    volMult = 1.85
                }
            }

            val open = price
            val close = (open * (1.0 + changePct)).coerceAtLeast(1.0)
            val high = maxOf(open, close) * (1.0 + wickUp)
            val low = minOf(open, close) * (1.0 - wickDown)
            val volume = (baseVol * volMult).toLong()

            candles.add(Candle(dateStr, open, high, low, close, volume))
            price = close
        }
        return candles
    }
}
