# Đăng nhập mạng xã hội và email ARES

Hai giao diện dùng chung backend ở cổng 8080. Chép `.env.integrations.example` thành `.env.integrations` trong thư mục `D:\CarShowroom`, thêm cấu hình rồi khởi động lại backend từ thư mục `backend`. Khi triển khai, có thể đặt các biến này trong cấu hình riêng của máy chủ.

## Google

Tạo OAuth client loại **Web application** trong [Google Auth Platform](https://console.cloud.google.com/auth/clients). Thêm chính xác callback `http://localhost:8080/api/auth/oauth/google/callback` vào **Authorized redirect URIs**. Đặt `GOOGLE_CLIENT_ID` và `GOOGLE_CLIENT_SECRET` trong cấu hình máy chủ. Nếu ứng dụng ở chế độ thử, chọn tài khoản thử phù hợp trong màn hình Audience.

Kiểm thử cả cổng 5173 và 5174 bằng tài khoản khách. Sau khi đồng ý, trình duyệt quay lại trang đã mở luồng đăng nhập. Tài khoản quản trị, nhân viên và tài khoản ARES đã bật 2FA dùng luồng email và mật khẩu để giữ yêu cầu xác thực hiện hành.

## Facebook

Tạo app có Facebook Login trong [Meta for Developers](https://developers.facebook.com/apps/). Đăng ký callback HTTPS công khai của backend, sau đó đặt `OAUTH_REDIRECT_BASE`, `FACEBOOK_REDIRECT_URI`, `FACEBOOK_CLIENT_ID`, `FACEBOOK_CLIENT_SECRET` và phiên bản Graph API đang dùng từ dashboard. Đăng nhập thử bằng người dùng có vai trò trong ứng dụng trước khi triển khai cho khách.

## Email

Dùng hộp thư cửa hàng. Với Gmail SMTP, đặt `ARES_SMTP_HOST=smtp.gmail.com`, cổng 587, tên người gửi là địa chỉ Gmail, và mật khẩu ứng dụng nếu tài khoản hỗ trợ. Tham khảo [điều kiện tạo mật khẩu ứng dụng của Google](https://support.google.com/accounts/answer/185833?hl=vi). Điền `ARES_MAIL_FROM` bằng địa chỉ được phép gửi của hộp thư.

Trang **Hộp thư đi** hiển thị từng email được lưu, chờ gửi, được SMTP chấp nhận hay gửi thất bại. Chấp nhận ở máy chủ SMTP chưa xác nhận thư đã vào hộp thư đến. Thử gửi hóa đơn từ đơn thử tới hộp thư do cửa hàng kiểm soát. Hệ thống gửi khi giao dịch nghiệp vụ đã được lưu và giữ lịch sử các email cũ. Các email nhắc giỏ và nhắc đánh giá yêu cầu bật riêng `ARES_MAIL_REMINDERS_ENABLED`.

## Kiểm tra

- `GET /api/auth/oauth/providers` báo nhà cung cấp nào đã có cấu hình.
- **Hộp thư đi** kiểm tra được cấu hình SMTP và trạng thái từng thư.
- Quên mật khẩu hiện dẫn tới hỗ trợ. Chưa có quy trình tự đặt lại mật khẩu qua email.
- VNPAY, MoMo và chuyển khoản QR có hướng dẫn riêng trong `PAYMENT-SANDBOX-SETUP.md`.