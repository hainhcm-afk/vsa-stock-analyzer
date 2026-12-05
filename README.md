# VSA Stock Analyzer (Android - Kotlin & Jetpack Compose)

Ứng dụng Android phân tích cổ phiếu theo phương pháp **VSA (Volume Spread Analysis)** & **Wyckoff**, hỗ trợ cổ phiếu Việt Nam (HOSE/HNX/UPCOM qua hậu tố `.VN` trên Yahoo Finance hoặc mã trực tiếp như `HPG`, `FPT`, `VCB`, `SSI`, `MWG`) và cổ phiếu quốc tế (`AAPL`, `NVDA`, `TSLA`).

## Tính năng chính
- **VSA Engine chuẩn (`VsaAnalyzer.kt`)**:
  - Tự động tính **Spread** (`High - Low`), **Close Location Value (CLV)**, **Volume MA20**, **Spread MA20**.
  - Nhận diện 10 tín hiệu VSA kinh điển:
    - *Tích cực (Bullish)*: **Spring / Shakeout**, **Stopping Volume**, **No Supply**, **Test for Supply**, **Sign of Strength (SOS)**, **Selling Climax (SC)**.
    - *Tiêu cực (Bearish)*: **Upthrust (UT)**, **No Demand (ND)**, **Buying Climax (BC)**, **Sign of Weakness (SOW)**.
  - Xác định **Giai đoạn Wyckoff** (Tích lũy, Đẩy giá, Phân phối, Đè giá, Đi ngang) và **Điểm sức mạnh VSA (0–100)**.
- **Biểu đồ Nến + Khối lượng tương tác (`VsaCandlestickChart.kt`)**:
  - Vẽ bằng Jetpack Compose `Canvas`, hiển thị nến OHLC, đường SMA20, cột Volume + Vol MA20 và nhãn tín hiệu VSA trực tiếp trên nến.
  - Hỗ trợ vuốt ngang xem lịch sử và chạm vào từng phiên để xem chi tiết OHLCV & tín hiệu.
- **Dữ liệu thực tế + Chế độ Offline**:
  - Lấy dữ liệu lịch sử 6 tháng từ Yahoo Finance Chart API (không cần API key).
  - Tích hợp sẵn dữ liệu mẫu thực tế cho `HPG`, `FPT`, `VCB`, `SSI`, `MWG` khi mất mạng hoặc chạy thử nghiệm.
- **Cẩm nang VSA tích hợp**: Giải thích chi tiết từng mẫu hình nến & khối lượng ngay trong app.

## Cách mở và chạy trên Android Studio
1. Giải nén file `VSAStockAnalyzer_Android.zip`.
2. Mở **Android Studio** (khuyến nghị bản Iguana / Jellyfish / Ladybug trở lên).
3. Chọn **File -> Open** và trỏ tới thư mục `VSAStockAnalyzer`.
4. Chờ Gradle Sync tải dependencies (cần kết nối Internet lần đầu).
5. Nhấn **Run (Shift + F10)** trên máy ảo (Emulator) hoặc điện thoại Android (Android 8.0+ / API 26+).
