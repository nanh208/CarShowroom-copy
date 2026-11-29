# Đăng nhập mạng xã hội và email ARES

Hai giao diện dùng chung backend ở cổng 8080. Chép `.env.integrations.example` thành `.env.integrations` trong thư mục `D:\CarShowroom`, thêm cấu hình rồi khởi động lại backend từ thư mục `backend`. Khi triển khai, có thể đặt các biến này trong cấu hình riêng của máy chủ.

## Google

Tạo OAuth client loại **Web application** trong [Google Auth Platform](https://console.cloud.google.com/auth/clients). Thêm chính xác callback `http://localhost:8080/api/auth/oauth/google/callback` vào **Authorized redirect URIs**. Đặt `GOOGLE_CLIENT_ID` và `GOOGLE_CLIENT_SECRET` trong cấu hình máy chủ. Nếu ứng dụng ở chế độ thử, chọn tài khoản thử phù hợp trong màn hình Audience.

Kiểm thử cả cổng 5173 và 5174 bằng tài khoản khách. Sau khi đồng ý, trình duyệt quay lại trang đã mở luồng đăng nhập. Tài khoản quản trị, nhân viên và tài khoản ARES đã bật 2FA dùng luồng email và mật khẩu để giữ yêu cầu xác thực hiện hành.

## Facebook

Tạo app có Facebook Login trong [Meta for Developers](https://developers.facebook.com/apps/). Với môi trường local, đặt `OAUTH_REDIRECT_BASE=http://localhost:8080`, điền `FACEBOOK_CLIENT_ID`, `FACEBOOK_CLIENT_SECRET`, và `FACEBOOK_GRAPH_VERSION=v27.0` (hoặc phiên bản khớp dashboard Meta), đồng thời thêm `http://localhost:8080/api/auth/oauth/facebook/callback` vào **Valid OAuth Redirect URIs** trong sản phẩm Facebook Login. Callback phía backend dùng `URI.create(...)` để tránh `RestClient` mã hoá kép tham số `redirect_uri`/`code`. Đăng nhập thử bằng tài khoản có vai trò trong app khi app còn ở Development mode.

## Email

Dùng hộp thư cửa hàng. Với Gmail SMTP, đặt `ARES_SMTP_HOST=smtp.gmail.com`, `ARES_SMTP_PORT=587`, `ARES_SMTP_AUTH=true`, `ARES_SMTP_STARTTLS=true`, `ARES_SMTP_USERNAME=<gmail>`, `ARES_MAIL_FROM=<gmail>`, và `ARES_SMTP_PASSWORD=<mật khẩu ứng dụng 16 ký tự>` (xem [hướng dẫn App Password của Google](https://support.google.com/accounts/answer/185833?hl=vi)). Không commit `.env.integrations` lên Git.

Hệ thống gửi HTML `MimeMessage` (kèm bản plain-text dự phòng) bất đồng bộ qua `ExecutorService` (`ares.mail.async=true`) cho các sự kiện: xác nhận đơn hàng (`INVOICE`), xác nhận thanh toán (`PAYMENT_CONFIRMED`), tiến độ & huỷ đơn (`ORDER_STATUS`: `CONFIRMED`, `SHIPPING`, `COMPLETED`, `CANCELLED`), hoàn tiền và đặt trước.

Trang **Hộp thư đi** (`/admin/emails`) hiển thị trạng thái gửi (`SENT`, `FAILED`, `PENDING`, `OUTBOX`), lọc theo loại thư và cho phép bấm **Gửi email test** (`POST /api/admin/emails/test`) để kiểm tra kết nối Gmail SMTP trực tiếp. Các email nhắc giỏ và nhắc đánh giá yêu cầu bật riêng `ARES_MAIL_REMINDERS_ENABLED=true`.

## Kiểm tra & Tài liệu liên quan

- `GET /api/auth/oauth/providers` báo Google/Facebook đã cấu hình hay chưa (`{"google":true,"facebook":true}`).
- **Hộp thư đi** (`/admin/emails`) kiểm tra được cấu hình SMTP, gửi thử email thật và xem trạng thái từng thư.
- Thanh toán sandbox VNPay / MoMo / ZaloPay / OnePAY: xem [PAYMENT-SANDBOX-SETUP.md](./PAYMENT-SANDBOX-SETUP.md).
- Bot đa kênh Zalo QR · Telegram · Discord: xem [OMNICHANNEL-BOT-HUB.md](./OMNICHANNEL-BOT-HUB.md).