# Thanh toán Sandbox bên thứ 3 — ARES Toys

Mọi giao dịch thanh toán trực tuyến trên ARES Toys đều chuyển hướng thẳng sang trang thanh toán bảo mật do nhà cung cấp bên thứ 3 vận hành (không dùng giao diện thanh toán tự code hoặc nút giả lập).

## Các cổng Sandbox đã tích hợp đầy đủ cho đơn hàng & thẻ quà tặng

1. **ZaloPay Sandbox (`sb-openapi.zalopay.vn`)**:
   - Bật mặc định (`PAYMENT_ZALOPAY_SANDBOX_ENABLED=true`) bằng thông tin merchant thử nghiệm chính thức của ZaloPay (`APP_ID=2554`).
   - Hỗ trợ đủ 5 kênh: QR ngân hàng (VietQR), Thẻ ATM nội địa, Thẻ quốc tế, Ví ZaloPay, Tài khoản trả sau.
   - Khi đặt hàng hoặc mua thẻ quà, hệ thống gọi `/v2/create` và chuyển khách hàng thẳng sang URL thanh toán của ZaloPay (`sbgateway.zalopay.vn` / `qcgateway.zalopay.vn`).
   - Khi quay lại (`/api/payment/zalopay/return`) hoặc bấm **Kiểm tra trạng thái từ cổng**, backend truy vấn trực tiếp `/v2/query` của ZaloPay để xác nhận và cập nhật đơn `PAID` (hoặc qua IPN `/api/payment/zalopay/ipn` ký bằng `key2`).

2. **OnePAY Sandbox (`mtf.onepay.vn`)**:
   - Bật mặc định (`PAYMENT_ONEPAY_SANDBOX_ENABLED=true`) bằng thông tin merchant thử nghiệm công bố (`TESTONEPAY`).
   - Hỗ trợ ATM nội địa, Thẻ quốc tế (Visa/Mastercard/JCB/Amex) và QR.
   - Khi đặt hàng hoặc mua thẻ quà, hệ thống ký `HMAC-SHA256` và chuyển thẳng sang `https://mtf.onepay.vn/paygate/vpcpay.op`.
   - Khi OnePAY chuyển về `/api/payment/onepay/return`, backend xác thực chữ ký `vpc_SecureHash`, đối chiếu `vpc_TxnResponseCode=0` và số tiền trước khi chuyển đơn sang `PAID`; đồng thời hỗ trợ truy vấn lại bằng `QueryDR` (`/api/payment/onepay/verify/{code}`).

3. **VNPAY Sandbox & MoMo Sandbox**:
   - Điền khóa merchant thử nghiệm của bạn vào `.env.payment.sandbox` (`VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET` hoặc `MOMO_PARTNER_CODE`/`MOMO_ACCESS_KEY`/`MOMO_SECRET_KEY`).
   - Return URL chỉ hiển thị trạng thái; đơn chỉ chuyển `PAID` khi nhận IPN có chữ ký hợp lệ (`/api/payment/vnpay/ipn`, `/api/payment/momo/ipn`).

## Chạy và kiểm thử

- Backend mặc định: cổng `8080` (chạy `RUN_BACKEND.bat` hoặc `powershell -File scripts/Start-PaymentSandbox.ps1`).
- Frontend bản chính: `http://localhost:5173` (`RUN_FRONTEND.bat`).
- Frontend bản copy: `http://localhost:5174` (`RUN_SHARED_PREVIEW.ps1` trong `CarShowroom-copy`, tự quay về đúng origin `5174` sau khi thanh toán xong).

---

## Thông tin thẻ & tài khoản test nhập được (mỗi loại 1 mẫu)

> Chỉ dùng trên môi trường Sandbox / thử nghiệm (`localhost`), **không dùng cho giao dịch thật**.

### 1. Thẻ & thông tin nhập theo từng cổng thanh toán

| Cổng / Kênh | Hình thức | Số thẻ / Thông tin nhập | Chủ thẻ / Tên | Phát hành / Hết hạn | CVV / OTP | Ghi chú |
|---|---|---|---|---|---|---|
| **ZaloPay Sandbox** | Thẻ quốc tế (Visa/Master/JCB) | `4111111111111111` | `NGUYEN VAN A` | `12/28` | CVV: `123` | Bật sẵn (`APP_ID=2554`) |
| **ZaloPay Sandbox** | Thẻ ATM nội địa (SBI/Napas) | `9704540000000062` | `NGUYEN VAN A` | `10/18` | OTP: `123456` | Bấm *Kiểm tra trạng thái từ cổng* sau khi thanh toán nếu chạy `localhost` |
| **ZaloPay Sandbox** | Test lỗi (tuỳ chọn) | `9704540000000047` *(hết tiền)* / `9704540000000013` *(mất thẻ)* | `NGUYEN VAN A` | `10/18` | OTP: `123456` | Chỉ dùng khi muốn test kịch bản thất bại |
| **OnePAY Sandbox** | Thẻ quốc tế (Visa) | `4000000000000002` | `NGUYEN VAN A` | `12/28` | CVV: `123` / OTP: `123456` | Bật sẵn (`MERCHANT=TESTONEPAY`, `ACCESS_CODE=6BEB2546`) |
| **OnePAY Sandbox** | Thẻ quốc tế (Mastercard) | `5123450000000008` | `NGUYEN VAN A` | `12/28` | CVV: `123` / OTP: `123456` | Có thể test 3DS nếu cổng hỏi |
| **OnePAY Sandbox** | Thẻ ATM nội địa (ABBANK) | `9704250000000001` | `NGUYEN VAN A` | `01/13` | OTP: `123456` | Hỗ trợ QueryDR `/api/payment/onepay/verify/{code}` |
| **VNPAY Sandbox** | Thẻ ATM nội địa (NCB) | `9704198526191432198` | `NGUYEN VAN A` | `07/15` | OTP: `123456` | Cần tự điền `VNPAY_TMN_CODE` & `VNPAY_HASH_SECRET` + URL public IPN |
| **MoMo Sandbox** | Thẻ quốc tế (Visa) | `4111111111111111` | `NGUYEN VAN A` | `12/28` | CVV: `123` / OTP: `123456` | Merchant mặc định `MOMO`; nếu `test-payment.momo.vn` trả HTTP `403`, đổi sang ZaloPay/OnePAY/COD |
| **VietQR (`BANK_QR`)** | Chuyển khoản ngân hàng (SePay / payOS / Casso) | Theo `BANK_BIN` (`970415`) & `BANK_ACCOUNT_NO` | Theo `BANK_ACCOUNT_NAME` | — | Nội dung chứa mã đơn (`TS…`/`AU…`/`POS…`) | **Không có thẻ giả lập** — tiền thật đối soát qua webhook có chữ ký |
| **COD / Trả góp 0%** | Thanh toán khi nhận / Trả góp | Không cần nhập thẻ | Tài khoản khách | Kỳ hạn: `3 / 6 / 12 tháng` | Xác nhận thu tiền bởi Admin (`/admin/orders`) | Trả góp 0% áp dụng đơn từ `3.000.000đ` |

### 2. Tài khoản web & mã giảm giá nhập thử (mỗi vai trò 1 tài khoản)

| Loại | Vai trò / Kênh | Tài khoản / Mã nhập | Mật khẩu / Ghi chú |
|---|---|---|---|
| **Admin** | Quản trị toàn hệ thống (`/admin`) | `admin@ares.vn` | `admin123` *(đăng nhập Email + Mật khẩu)* |
| **Nhân viên** | Bán hàng POS & vận hành (`/admin/pos`) | `staff@ares.vn` | `staff123` |
| **Khách hàng** | Đặt hàng, thanh toán, đấu giá, bot | `khach@ares.vn` | `123456` *(SĐT: `0901234567`)* |
| **Voucher giảm %** | Áp tại `/cart` / `/checkout` | `CHAOBAN` | Giảm 10%, tối đa `100.000đ` |
| **Voucher giảm tiền** | Áp tại `/cart` / `/checkout` | `GIAM50K` | Giảm `50.000đ` cho đơn từ `500.000đ` |
| **Voucher Freeship** | Áp tại `/cart` / `/checkout` | `FREESHIP` | Miễn phí ship cho đơn từ `199.000đ` |
| **Voucher xe RC** | Áp tại `/cart` / `/checkout` | `RCFAN` | Giảm 8% đơn từ `3.000.000đ`, tối đa `1.000.000đ` |

### 3. Tài liệu & Link tổng dự án

- **Repository GitHub chính thức (`CarShowroom-copy`)**: https://github.com/nanh208/CarShowroom-copy
- **README tổng quan dự án**: https://github.com/nanh208/CarShowroom-copy/blob/manh/README.md
- **Hướng dẫn Payment Sandbox chi tiết**: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/PAYMENT-SANDBOX-SETUP.md
- **Cấu hình VNPAY Sandbox riêng**: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/PAYMENT-SANDBOX.md
- **Hướng dẫn Bot Đa Kênh (Zalo · Telegram · Discord)**: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/OMNICHANNEL-BOT-HUB.md
- **Hướng dẫn OAuth2 (Google/Facebook) & Gmail SMTP**: https://github.com/nanh208/CarShowroom-copy/blob/manh/docs/SOCIAL-LOGIN-AND-EMAIL.md

