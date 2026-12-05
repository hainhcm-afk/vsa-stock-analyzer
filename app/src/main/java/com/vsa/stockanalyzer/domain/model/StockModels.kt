package com.vsa.stockanalyzer.domain.model

data class Candle(
    val date: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
) {
    val spread: Double get() = (high - low).coerceAtLeast(0.0001)
    val closePosition: Double get() = ((close - low) / spread).coerceIn(0.0, 1.0)
    val isUpBar: Boolean get() = close >= open
    val upperWickRatio: Double get() = (high - maxOf(open, close)) / spread
    val lowerWickRatio: Double get() = (minOf(open, close) - low) / spread
}

enum class VsaSignalType(
    val shortCode: String,
    val displayName: String,
    val isBullish: Boolean,
    val handbookSummary: String
) {
    SPRING(
        shortCode = "SP",
        displayName = "Spring / Shakeout",
        isBullish = true,
        handbookSummary = "Giá xuyên thủng vùng hỗ trợ trước đó rồi rút chân đóng cửa ở nửa trên. Cho thấy Smart Money rũ bỏ nhỏ lẻ và hấp thụ hết lực cung."
    ),
    STOPPING_VOLUME(
        shortCode = "SV",
        displayName = "Stopping Volume",
        isBullish = true,
        handbookSummary = "Xuất hiện trong xu hướng giảm với khối lượng đột biến, biên độ hẹp/trung bình và bóng dưới dài. Dòng tiền lớn bắt đầu đỡ giá."
    ),
    NO_SUPPLY(
        shortCode = "NS",
        displayName = "No Supply (Cạn cung)",
        isBullish = true,
        handbookSummary = "Nến giảm nhẹ, spread hẹp, khối lượng thấp hơn 2 phiên trước đó. Áp lực bán đã cạn kiệt, dễ xuất hiện nhịp tăng nếu phiên sau xác nhận."
    ),
    TEST_FOR_SUPPLY(
        shortCode = "TS",
        displayName = "Test Supply",
        isBullish = true,
        handbookSummary = "Giá nhúng xuống kiểm tra vùng đáy/hỗ trợ với khối lượng thấp và rút chân lên. Xác nhận không còn lực bán lớn."
    ),
    SIGN_OF_STRENGTH(
        shortCode = "SOS",
        displayName = "Sign of Strength (SOS)",
        isBullish = true,
        handbookSummary = "Nến tăng mạnh, spread rộng, đóng cửa gần đỉnh kèm khối lượng vượt trội. Dấu hiệu cầu chủ động áp đảo hoàn toàn."
    ),
    SELLING_CLIMAX(
        shortCode = "SC",
        displayName = "Selling Climax",
        isBullish = true,
        handbookSummary = "Cao trào bán hoảng loạn với biên độ rất rộng và khối lượng cực đại sau nhịp giảm sâu, bóng dưới dài. Thường đánh dấu vùng tạo đáy."
    ),
    UPTHRUST(
        shortCode = "UT",
        displayName = "Upthrust (Bẫy tăng giá)",
        isBullish = false,
        handbookSummary = "Giá vượt đỉnh cũ trong phiên nhưng bị bán ngược đóng cửa gần đáy với khối lượng cao. Dấu hiệu phân phối / bẫy tăng giá."
    ),
    NO_DEMAND(
        shortCode = "ND",
        displayName = "No Demand (Cạn cầu)",
        isBullish = false,
        handbookSummary = "Nến tăng yếu, spread hẹp, khối lượng thấp hơn 2 phiên liền trước. Smart Money không còn hứng thú đẩy giá lên."
    ),
    BUYING_CLIMAX(
        shortCode = "BC",
        displayName = "Buying Climax",
        isBullish = false,
        handbookSummary = "Cao trào mua hưng phấn vùng đỉnh với khối lượng cực đại nhưng giá tạo râu trên dài hoặc chững lại. Nguy cơ đảo chiều giảm."
    ),
    SIGN_OF_WEAKNESS(
        shortCode = "SOW",
        displayName = "Sign of Weakness (SOW)",
        isBullish = false,
        handbookSummary = "Nến giảm mạnh, spread rộng, đóng cửa sát đáy kèm khối lượng lớn. Cung áp đảo hoàn toàn cầu, cảnh báo xu hướng giảm."
    )
}

data class VsaSignal(
    val index: Int,
    val date: String,
    val type: VsaSignalType,
    val price: Double,
    val volumeRatio: Double,
    val spreadRatio: Double,
    val closePosition: Double,
    val detailReason: String,
    val strength: Int // 1..5
)

enum class WyckoffPhase(val title: String, val description: String) {
    ACCUMULATION(
        "Tích lũy (Accumulation)",
        "Dòng tiền lớn đang gom hàng ở vùng giá thấp. Xuất hiện các tín hiệu Stopping Volume, Spring, Test Supply."
    ),
    MARKUP(
        "Đẩy giá (Markup)",
        "Xu hướng tăng được xác nhận bởi cầu chủ động (SOS) và các nhịp nghỉ cạn cung (No Supply)."
    ),
    DISTRIBUTION(
        "Phân phối (Distribution)",
        "Smart Money có dấu hiệu chốt lời vùng đỉnh qua các phiên Upthrust, Buying Climax hoặc No Demand."
    ),
    MARKDOWN(
        "Đè giá (Markdown)",
        "Áp lực cung áp đảo (SOW), giá nằm dưới trung bình động với các nhịp hồi thiếu cầu (No Demand)."
    ),
    SIDEWAY(
        "Đi ngang (Sideway)",
        "Cung và cầu đang cân bằng, chưa có tín hiệu bứt phá rõ rệt theo VSA."
    )
}

data class VsaAnalysisResult(
    val symbol: String,
    val isLiveData: Boolean,
    val dataSourceNote: String,
    val candles: List<Candle>,
    val sma20: List<Double?>,
    val volumeMa20: List<Double?>,
    val signals: List<VsaSignal>,
    val currentPhase: WyckoffPhase,
    val overallScore: Int,
    val recommendation: String
)
