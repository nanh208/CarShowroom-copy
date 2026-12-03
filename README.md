# ARES Toys — Cửa hàng Xe Mô Hình & RC Đa Kênh

Website thương mại điện tử và điều hành bán lẻ **xe đồ chơi**: xe mô hình die-cast, xe RC, xe trưng bày, bộ kit và phụ kiện RC (pin, tay khiển, bánh xe), kèm **đấu giá hàng hiếm**, **thanh toán qua cổng Sandbox / VietQR đối soát thật**, **đăng nhập Google / Facebook**, **thông báo Email HTML qua Gmail SMTP**, và **Bot Đa Kênh (Zalo cá nhân QR · Telegram · Discord)**.

> **Repository:** https://github.com/nanh208/CarShowroom-copy (nhánh chính `manh` · nhánh phát triển `feature/model-car-shop`)

---

## 1. Cấu trúc dự án

| Thư mục / Tệp | Công nghệ | Vai trò |
|---|---|---|
| `backend/` | Java 21, Spring Boot 3.3, Spring Security + JWT, Spring Data JPA, SQL Server / H2 / MySQL | REST API, cổng thanh toán & đối soát, OAuth2, Gmail SMTP, cache catalog, Bot Hub (`BotCommandRouter` + `OmnichannelDispatcher`) |
| `frontend/` | Vue 3, Vite, Vue Router, Pinia, Axios | Giao diện cửa hàng (v1/v2 + chủ đề lễ hội) & khu quản trị `/admin` (`ADMIN` / `STAFF`) |
| `zalo-qr-bridge/` | Node 18+, `zca-js` | Cầu nối đăng nhập Zalo cá nhân bằng mã QR (`127.0.0.1:8787`) cho Bot Hub |
| `database/` | SQL Server (`05_schema_mssql.sql`, `06_seed_mssql.sql`) | Schema & dữ liệu seed cho Microsoft SQL Server |
| `scripts/` | PowerShell | `Start-PaymentSandbox.ps1`, `Backup-Mssql.ps1`, `Restart-Mssql.ps1` |
| `RUN_ALL.bat`, `RUN_BACKEND.bat`, `RUN_FRONTEND.bat` | Windows Batch | Khởi động nhanh backend (`8080`) và frontend (`5173`) |
| `docs/` | Markdown | Hướng dẫn chi tiết Payment Sandbox, OAuth/Gmail và Bot Đa Kênh |

---

## 2. Chuẩn bị file cấu hình & Khởi chạy hệ thống

Yêu cầu: **JDK 21**, **Maven 3.9+**, **Node 18+**.

### Bước 1: Tạo các tệp `.env.*` (không commit lên Git)
Trong thư mục gốc repo, sao chép từ các file `.example`:
- **Database SQL Server**: chép `.env.mssql.example` → `.env.mssql`, điền `MSSQL_URL`, `MSSQL_USERNAME`, `MSSQL_PASSWORD`.
- **Google, Facebook, Gmail SMTP & Bot**: chép `.env.integrations.example` → `.env.integrations`.
- **Cổng thanh toán Sandbox**: chép `.env.payment.sandbox.example` → `.env.payment.sandbox`.

### Bước 2: Chạy các dịch vụ

#### Cách A — Chạy nhanh trên Windows
- Chạy `RUN_ALL.bat` (mở đồng thời backend `http://localhost:8080` và frontend `http://localhost:5173`), **hoặc** chạy cùng kiểm tra thanh toán bằng `powershell -File scripts/Start-PaymentSandbox.ps1`.
- Nếu dùng **Bot Zalo bằng tài khoản Zalo cá nhân QR**, mở thêm terminal chạy cầu nối QR:
```bash
cd zalo-qr-bridge
npm install
npm start
```

#### Cách B — Chạy thủ công từng phần
```bash
# 1. Backend (http://localhost:8080)
cd backend
mvn spring-boot:run

# 2. Frontend (http://localhost:5173 — Vite proxy /api và /uploads -> 8080)
cd frontend
npm install
npm run dev

# 3. Zalo QR Bridge (127.0.0.1:8787 — tuỳ chọn cho Bot Zalo QR)
cd zalo-qr-bridge
npm install
npm start
```

> **Chạy bằng MySQL (tuỳ chọn):**
> ```bash
> cd backend
> DB_URL="jdbc:mysql://localhost:3306/modelshop?createDatabaseIfNotExist=true" DB_USER=root DB_PASS=secret \
>   mvn spring-boot:run -Dspring-boot.run.profiles=mysql
> ```
> **Chạy qua Docker:** dùng `docker-compose.yml` ở thư mục gốc.

---

## 3. Tài khoản đăng nhập & Dữ liệu thử sẵn có

### Tài khoản mặc định (tạo tự động khi DB trống trong `DataSeeder`)

| Vai trò | Email | Mật khẩu | Ghi chú sử dụng |
|---|---|---|---|
| **Quản trị viên (`ADMIN`)** | `admin@ares.vn` | `admin123` | Vào toàn bộ `/admin`, cấu hình Bot Hub (`/admin/bots`), test Gmail (`/admin/emails`), xuất báo cáo CSV, phân quyền nhân viên |
| **Nhân viên (`STAFF`)** | `staff@ares.vn` | `staff123` | Vào POS (`/admin/pos`), xử lý đơn hàng/kho/CSKH theo ma trận phân quyền |
| **Khách hàng 1 (`USER`)** | `khach@ares.vn` | `123456` | Tài khoản khách có sẵn điểm thưởng & đơn hàng mẫu để test mua hàng / đổi trả / đấu giá |
| **Khách hàng 2 (`USER`)** | `tran.binh@ares.vn` | `123456` | Tài khoản khách phụ để test đặt giá đấu giá đối kháng |

> **Lưu ý bảo mật đăng nhập:** Tài khoản `ADMIN`, `STAFF` và tài khoản đã bật **2FA (TOTP)** luôn đăng nhập bằng Email + Mật khẩu. Tài khoản khách (`USER`) có thể đăng nhập bằng Email hoặc **Google / Facebook OAuth2** tại `http://localhost:5173/login`.

### Mã giảm giá (Voucher) mẫu & Chính sách đơn hàng
- `CHAOBAN`: giảm 10%, tối đa `100.000đ`.
- `GIAM50K`: giảm `50.000đ` cho đơn từ `500.000đ`.
- `FREESHIP`: miễn phí vận chuyển (hệ thống cũng tự miễn phí ship cho đơn sau giảm giá từ `500.000đ`).
- `RCFAN`: ưu đãi dành cho xe RC.
- **Trả góp 0%**: áp dụng cho đơn từ `3.000.000đ` (kỳ hạn 3 / 6 / 12 tháng).

---

## 4. Hướng dẫn cấu hình & chạy thử Thanh toán chi tiết

Mọi giao dịch trực tuyến chuyển hướng sang trang của cổng thanh toán bên thứ 3 và chỉ chuyển đơn sang **`PAID`** khi xác thực chữ ký / truy vấn giao dịch server-to-server thành công (xem thêm `docs/PAYMENT-SANDBOX-SETUP.md` và `docs/PAYMENT-SANDBOX.md`).

### 4.1. ZaloPay Sandbox (Chạy ngay trên `localhost` không cần domain)
- **Môi trường mặc định trong code** (`ZaloPaySandboxService.java`):
  - Endpoint: `https://sb-openapi.zalopay.vn`
  - Merchant thử nghiệm công bố của ZaloPay: `APP_ID=2554`, bật sẵn với `PAYMENT_ZALOPAY_SANDBOX_ENABLED=true`.
  - Hỗ trợ đủ 5 kênh: `vietqr`, `domestic_card`, `international_card`, `zalopay_wallet`, `bnpl`.
- **Cách test từ đầu đến cuối:**
  1. Đăng nhập khách hàng (`khach@ares.vn` / `123456`), thêm sản phẩm vào giỏ → vào `/checkout`.
  2. Chọn phương thức thanh toán **ZaloPay**, bấm đặt hàng → hệ thống gọi `/v2/create` và chuyển sang cổng `qcgateway.zalopay.vn` / `sbgateway.zalopay.vn`.
  3. Hoàn tất bước thanh toán thử trên trang Sandbox của ZaloPay.
  4. Khi quay về `/api/payment/zalopay/return` (hoặc bấm **Kiểm tra trạng thái từ cổng** trên trang đơn hàng `/orders/{code}` / vào `/account?tab=orders`), backend gọi trực tiếp ZaloPay `/v2/query` (`GatewayReconciliationService`) → xác nhận tiền vào (`PAID`) và chuyển đơn sang `CONFIRMED`, đồng thời bắn Email HTML + thông báo Bot.

### 4.2. OnePAY Sandbox (Chạy ngay trên `localhost` không cần domain)
- **Môi trường mặc định trong code** (`OnePaySandboxService.java`):
  - Cổng thanh toán: `https://mtf.onepay.vn/paygate/vpcpay.op`
  - Merchant thử nghiệm công bố của OnePAY: `MERCHANT=TESTONEPAY`, `ACCESS_CODE=6BEB2546`, bật sẵn với `PAYMENT_ONEPAY_SANDBOX_ENABLED=true`.
  - Hỗ trợ 3 kênh: `DOMESTIC` (ATM nội địa), `INTERNATIONAL` (Visa/Mastercard/JCB/Amex), `QR`.
- **Cách test:** Chọn **OnePAY** ở bước `/checkout` → nhập thẻ test thử nghiệm trên trang `mtf.onepay.vn` → OnePAY chuyển về `/api/payment/onepay/return` → backend kiểm tra chữ ký `vpc_SecureHash` (`HMAC-SHA256`) và hỗ trợ truy vấn đối chiếu lại qua `QueryDR` (`/api/payment/onepay/verify/{code}`).

### 4.3. VNPAY Sandbox & MoMo Sandbox
1. Điền khoá merchant thử nghiệm trong `.env.payment.sandbox`:
   - **VNPAY**: `PAYMENT_VNPAY_ENABLED=true`, `VNPAY_PAY_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html`, `VNPAY_TMN_CODE=<mã TMN>`, `VNPAY_HASH_SECRET=<hash secret>`.
   - **MoMo**: `PAYMENT_MOMO_ENABLED=true`, `MOMO_ENDPOINT=https://test-payment.momo.vn`, `MOMO_PARTNER_CODE`, `MOMO_ACCESS_KEY`, `MOMO_SECRET_KEY`.
2. Đặt `PAYMENT_PUBLIC_BASE_URL=https://<domain-hoặc-ngrok-của-bạn>` để nhà cung cấp gọi được IPN về máy local:
   - VNPAY IPN: `GET {PAYMENT_PUBLIC_BASE_URL}/api/payment/vnpay/ipn` · Return: `{PAYMENT_PUBLIC_BASE_URL}/api/payment/vnpay/return`
   - MoMo IPN: `POST {PAYMENT_PUBLIC_BASE_URL}/api/payment/momo/ipn` · Return: `{PAYMENT_PUBLIC_BASE_URL}/api/payment/momo/return`
3. Đơn chỉ chuyển `PAID` khi backend nhận được IPN có chữ ký hợp lệ và số tiền khớp đúng số còn phải trả.

### 4.4. Chuyển khoản VietQR (SePay / payOS / Casso)
1. Bật trong `.env.payment.sandbox`: `PAYMENT_BANK_QR_ENABLED=true`, cấu hình `BANK_BIN` (mặc định `970415` VietinBank), `BANK_NAME`, `BANK_ACCOUNT_NO`, `BANK_ACCOUNT_NAME`.
2. Cấu hình nhà cung cấp webhook tương ứng:
   - **SePay**: `PAYMENT_SEPAY_ENABLED=true`, `SEPAY_API_KEY=...` → trỏ webhook về `POST {base}/api/payment/webhook/sepay`.
   - **payOS**: `PAYMENT_PAYOS_ENABLED=true`, `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY` → `POST {base}/api/payment/webhook/payos`.
   - **Casso**: `PAYMENT_CASSO_ENABLED=true`, `CASSO_CHECKSUM_KEY` (V2) / `CASSO_SECURE_TOKEN` (V1) → `POST {base}/api/payment/webhook/casso`.
3. Khách chuyển khoản theo ảnh VietQR có kèm mã đơn (`TS…` / `AU…` 14 số hoặc `POS…` 12 số) trong nội dung → `PaymentConfirmationService` tự khớp đơn và khoá giao dịch idempotent qua bảng `payment_transactions`.

### 4.5. Thanh toán COD & Trả góp 0%
- **COD**: đặt đơn trạng thái `PENDING`, giao xong Admin bấm thu tiền (`POST /api/admin/orders/{id}/mark-paid` hoặc `/paid <mã đơn>` trên bot).
- **Trả góp**: hỗ trợ đóng theo kỳ (`monthlyInstallment`), tự cộng dồn `paidAmount` đến khi đủ tổng đơn.

### 4.6. Bảng thẻ & tài khoản test nhập nhanh (mỗi loại 1 mẫu)

> Chỉ dùng cho môi trường Sandbox thử nghiệm. Chi tiết đầy đủ xem tại [docs/PAYMENT-SANDBOX-SETUP.md](docs/PAYMENT-SANDBOX-SETUP.md).

| Cổng / Loại | Số thẻ / Mã nhập | Chủ thẻ / Mật khẩu | Phát hành / Hết hạn | CVV / OTP |
|---|---|---|---|---|
| **ZaloPay Sandbox (Visa/Master)** | `4111111111111111` | `NGUYEN VAN A` | `12/28` | CVV: `123` |
| **ZaloPay Sandbox (ATM nội địa)** | `9704540000000062` | `NGUYEN VAN A` | `10/18` | OTP: `123456` |
| **OnePAY Sandbox (Visa)** | `4000000000000002` | `NGUYEN VAN A` | `12/28` | CVV: `123` / OTP: `123456` |
| **OnePAY Sandbox (Mastercard)** | `5123450000000008` | `NGUYEN VAN A` | `12/28` | CVV: `123` / OTP: `123456` |
| **OnePAY Sandbox (ATM ABBANK)** | `9704250000000001` | `NGUYEN VAN A` | `01/13` | OTP: `123456` |
| **VNPAY Sandbox (ATM NCB)** | `9704198526191432198` | `NGUYEN VAN A` | `07/15` | OTP: `123456` |
| **MoMo Sandbox (Visa)** | `4111111111111111` | `NGUYEN VAN A` | `12/28` | CVV: `123` / OTP: `123456` |
| **VietQR (SePay / payOS / Casso)** | Theo `BANK_BIN` (`970415`) & `BANK_ACCOUNT_NO` | Theo `BANK_ACCOUNT_NAME` | — | Chuyển khoản kèm mã đơn (`TS…`/`AU…`) |
| **Admin / Staff / User (Web)** | `admin@ares.vn` / `staff@ares.vn` / `khach@ares.vn` | `admin123` / `staff123` / `123456` | — | Đăng nhập tại `/login` |
| **Voucher nhập giỏ hàng** | `CHAOBAN` / `GIAM50K` / `FREESHIP` / `RCFAN` | — | — | Áp trực tiếp ở `/cart` & `/checkout` |

**Link tổng dự án & tài liệu GitHub:**
- Repo tổng (`CarShowroom-copy`): https://github.com/nanh208/CarShowroom-copy
- Tài liệu thẻ & Sandbox: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/PAYMENT-SANDBOX-SETUP.md
- Tài liệu Bot Đa Kênh: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/OMNICHANNEL-BOT-HUB.md
- Tài liệu OAuth2 & Gmail: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/SOCIAL-LOGIN-AND-EMAIL.md

---

## 5. Hướng dẫn Google / Facebook OAuth2, Gmail SMTP & Bot Đa Kênh

### 5.1. Đăng nhập Google & Facebook
Điền vào `.env.integrations` (chi tiết trong `docs/SOCIAL-LOGIN-AND-EMAIL.md`):
- **Google**: Callback URI `http://localhost:8080/api/auth/oauth/google/callback` → điền `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`.
- **Facebook**: Valid OAuth Redirect URI `http://localhost:8080/api/auth/oauth/facebook/callback` → điền `FACEBOOK_CLIENT_ID`, `FACEBOOK_CLIENT_SECRET`, `FACEBOOK_GRAPH_VERSION=v27.0`.

### 5.2. Gửi Email thông báo về Gmail (`MailService`)
Điền vào `.env.integrations`:
```dotenv
ARES_SMTP_HOST=smtp.gmail.com
ARES_SMTP_PORT=587
ARES_SMTP_USERNAME=<địa-chỉ-gmail-của-shop>
ARES_SMTP_PASSWORD=<mật-khẩu-ứng-dụng-16-ký-tự>
ARES_SMTP_AUTH=true
ARES_SMTP_STARTTLS=true
ARES_MAIL_FROM=<địa-chỉ-gmail-của-shop>
```
- Tạo App Password 16 ký tự tại: `https://myaccount.google.com/apppasswords` (yêu cầu bật xác minh 2 bước).
- Hệ thống tự gửi HTML `MimeMessage` bất đồng bộ khi: tạo đơn (`INVOICE`), xác nhận tiền vào (`PAYMENT_CONFIRMED`), cập nhật/huỷ đơn (`ORDER_STATUS`). Kiểm tra và test gửi mail trực tiếp tại **`http://localhost:5173/admin/emails`**.

### 5.3. Bot Đa Kênh (Zalo cá nhân QR · Telegram · Discord)
Quản lý toàn bộ tại **`http://localhost:5173/admin/bots`** (xem thêm `docs/OMNICHANNEL-BOT-HUB.md`):
- **Zalo tài khoản cá nhân QR (`PERSONAL_QR`, mặc định)**: chạy `zalo-qr-bridge` (cổng `8787`), bấm **Tạo mã QR đăng nhập Zalo** trên `/admin/bots` và quét bằng app Zalo (nên dùng nick Zalo phụ của shop). Bot dùng chính tài khoản Zalo đó để trả lời khách & gửi thông báo.
- **Telegram**: tạo bot từ `@BotFather`, dán Bot Token vào `/admin/bots`, nhắn `/id` để lấy `chatId`.
- **Discord**: tạo Bot trên Discord Developer Portal (khuyên bật *Message Content Intent*), dán Token + Channel ID kênh quản trị vào `/admin/bots`.
- **Liên kết `/link` theo tài khoản web**: Khách hàng & Admin vào `http://localhost:5173/account?tab=settings` bấm **Tạo mã liên kết `/link`**, sau đó nhắn `/link <MÃ>` cho bot bất kỳ.
  - **Khách hàng**: `/tra <mã đơn>`, `/don`, `/voucher`, hỏi tự do / `/xe <tên xe>`, nhận tự động tiến độ đơn.
  - **Admin / Nhân viên**: nhận thông báo đơn mới/thanh toán/tồn kho thấp và gõ `/doncho`, `/duyet <mã>`, `/giao <mã>`, `/hoanthanh <mã>`, `/paid <mã>`, `/huy <mã>`, `/stats` (hoặc bấm nút duyệt trực tiếp trên Telegram/Discord).

---

## 6. Kiểm thử & Tối ưu

- **Cache hiệu năng (`PublicCatalogCacheService`)**: cache TTL danh mục, banner, bộ sưu tập, sản phẩm công khai và tự xoá cache khi Admin cập nhật hoặc khi phát sinh đơn hàng mới.
- **Lệnh kiểm thử**:
```bash
# Backend (JUnit 5 + Spring Boot Test trên H2)
cd backend
mvn test

# Frontend (Vite production build + Vitest)
cd frontend
npm run build
npm test
```
