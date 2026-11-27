# VNPAY Sandbox — ARES Toys

Ứng dụng chuyển khách sang trang thanh toán do VNPAY cung cấp. Không có mã QR giả, nút tự xác nhận hoặc fallback đánh dấu đã thanh toán.

Hai UI 1.0 / 2.0 và hai cổng frontend 5173 / 5174 dùng API bản chính ở 8080. Cơ sở dữ liệu chuẩn: `D:/CarShowroom/backend/data/modelshop.mv.db`. Không chạy backend copy ở 8081 để phục vụ hai giao diện này; file dữ liệu copy vẫn được giữ lại.

Khi có URL HTTPS cho backend, cấu hình biến môi trường rồi khởi động lại backend:

```powershell
$env:PAYMENT_VNPAY_ENABLED='true'
$env:VNPAY_PAY_URL='https://sandbox.vnpayment.vn/paymentv2/vpcpay.html'
$env:VNPAY_TMN_CODE='<mã merchant sandbox của bạn>'
$env:VNPAY_HASH_SECRET='<khóa sandbox của bạn>'
$env:PAYMENT_PUBLIC_BASE_URL='https://<backend-cua-ban>'
$env:FRONTEND_URL='http://localhost:5173'
```

Giữ khóa ở môi trường backend; không đưa khóa vào frontend hoặc Git. Sử dụng khóa merchant sandbox của chính bạn. Xem PAYMENT-SANDBOX-SETUP.md để cấu hình thêm MoMo và QR.

Trong cổng quản trị merchant VNPAY, đăng ký:

- IPN URL: `https://<backend-cua-ban>/api/payment/vnpay/ipn`
- Return URL: `https://<backend-cua-ban>/api/payment/vnpay/return`

Return URL chỉ hiển thị kết quả. Đơn chuyển sang PAID khi backend nhận IPN có chữ ký hợp lệ, đúng merchant, đúng số tiền và mã giao dịch; giao dịch lặp không cộng tiền lần nữa.

Kiểm tra với tài khoản khách đăng nhập: thêm sản phẩm còn hàng → thanh toán → VNPAY → trang của VNPAY → quay về → chờ IPN → kiểm tra đơn. Khi chưa có URL HTTPS, chỉ kiểm tra được bước chuyển hướng; localhost không nhận được thông báo từ máy chủ VNPAY.

Tài liệu chính thức:
- https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html
- https://sandbox.vnpayment.vn/apis/docs/faqs/
