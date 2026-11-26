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
