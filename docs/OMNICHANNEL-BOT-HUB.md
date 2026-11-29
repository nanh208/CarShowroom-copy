# Bot Đa Kênh ARES Toys (Zalo · Telegram · Discord)

Hệ thống **Omnichannel Role-Based Bot Hub** cho phép dùng **1 bot duy nhất trên mỗi nền tảng** (Zalo, Telegram, Discord) để phục vụ đồng thời **Khách hàng** và **Admin / Nhân viên** qua cùng 1 bộ xử lý trung tâm (`BotCommandRouter` + `OmnichannelDispatcher`).

---

## 1. Kiến trúc & Phân quyền (1 Bộ não — 3 Kênh — 2 Vai trò)

| Vai trò | Điều kiện kích hoạt | Quyền & Tính năng |
|---|---|---|
| **Khách hàng** | Mặc định cho mọi người nhắn tin tới bot, hoặc tài khoản `USER` đã `/link <mã>` | - `/tra <mã đơn>` (nhập kèm SĐT hoặc `/link` để xem chi tiết sản phẩm & tổng tiền)<br>- `/don`: xem 5 đơn hàng gần nhất<br>- `/voucher`: xem mã giảm giá công khai<br>- Nhắn tự do hoặc `/xe <từ khoá>`: AI gợi ý mẫu xe từ `AiConsultantService`<br>- Nhận tự động tiến độ đơn hàng & xác nhận thanh toán về bot đã `/link` |
| **Admin / Nhân viên** | Gửi từ `Admin Chat / Channel ID` đã cấu hình trong `/admin/bots`, **hoặc** đã `/link` bằng tài khoản `ADMIN` / `STAFF` | - Nhận thông báo đơn mới (`PENDING`), tiền đã vào (`PAID`), cảnh báo tồn kho thấp (`<= 5`)<br>- `/doncho`: liệt kê 5 đơn chờ duyệt mới nhất<br>- `/duyet <mã>`, `/giao <mã>`, `/hoanthanh <mã>`, `/paid <mã>`, `/huy <mã> [lý do]`<br>- `/stats`: doanh thu hôm nay, số đơn chờ, đổi trả, tồn thấp<br>- Bấm nút phê duyệt trực tiếp dưới tin nhắn (Inline Keyboard trên Telegram, Button Component trên Discord, lệnh nhanh copy trên Zalo) |

Khi Admin duyệt đơn hoặc đánh dấu đã thu tiền qua bot, hệ thống dùng chung luồng nghiệp vụ với `AdminController` / `OrderService`: cập nhật trạng thái DB, trừ/hoàn tồn kho, ghi thông báo chuông web, gửi email Gmail và báo ngược về bot của khách hàng.

---

## 2. Cơ chế kết nối từng nền tảng (chạy được ngay trên localhost)

| Nền tảng | Lớp vận chuyển | Ghi chú |
|---|---|---|
| **Telegram** (`TelegramBotClient`) | Long-Polling (`api.telegram.org/bot<TOKEN>/getUpdates`) + Webhook `/api/public/bots/telegram/webhook` | Tạo bot miễn phí qua `@BotFather`; nhắn `/id` cho bot để lấy `chatId`. Hỗ trợ nút bấm Inline Keyboard đổi trạng thái tại chỗ. |
| **Discord** (`DiscordBotClient`) | Gateway WebSocket v10 (`wss://gateway.discord.gg/?v=10`) + REST | Tự xử lý Heartbeat, `MESSAGE_CREATE` và `INTERACTION_CREATE` (nút bấm). Tự động fallback nếu chưa bật *Message Content Intent* trong Discord Developer Portal. |
| **Zalo** (`ZaloBotClient` + `zalo-qr-bridge`) | Hỗ trợ 2 chế độ: **1) Tài khoản Zalo cá nhân QR (`PERSONAL_QR`, mặc định)** hoặc **2) Zalo Bot Platform (`BOT_API`)** | Chế độ `PERSONAL_QR` chạy dịch vụ Node `zalo-qr-bridge` (cổng `127.0.0.1:8787`, `zca-js`), cho phép quét mã QR đăng nhập tài khoản Zalo trực tiếp ngay trong `/admin/bots`. |

---

## 3. Chạy dịch vụ Zalo QR Bridge cùng Backend & Frontend

```bash
# 1. Zalo QR Bridge (127.0.0.1:8787)
cd zalo-qr-bridge
npm install
npm start

# 2. Backend Spring Boot (http://localhost:8080)
cd ../backend
mvn spring-boot:run

# 3. Frontend Vite (http://localhost:5173)
cd ../frontend
npm install
npm run dev
```

> **Bảo mật phiên & khuyến nghị:**
> - Phiên đăng nhập Zalo (`.zalo-session.json`) và map thread (`.zalo-threads.json`) được lưu cục bộ và đã đưa vào `.gitignore`. **Không** commit lên Git.
> - Cầu nối `zalo-qr-bridge` ↔ Backend xác thực qua header `X-Bridge-Secret` (`BOT_ZALO_BRIDGE_SECRET`).
> - Vì `PERSONAL_QR` dùng giao thức Zalo Web cá nhân (không phải Zalo OA chính thức), nên dùng **tài khoản Zalo phụ của shop** để tránh nguy cơ bị Zalo giới hạn tin nhắn tự động. Trong nhóm Zalo đông người, bot chỉ phản hồi khi có lệnh bắt đầu bằng `/`, `!` hoặc có mã đơn (`TS...`).

---

## 4. Trang quản trị & API chính

- **Admin UI**: `/admin/bots` ([AdminBots.vue](file:///d:/backup/CarShowroom/frontend/src/views/admin/AdminBots.vue)) — nhập token, bật/tắt kênh, quét mã QR Zalo trực tiếp, gửi thử thẻ duyệt đơn, xem danh sách `/link`, log 100 tin nhắn gần nhất và **Simulator 2 vai trò** để test không cần token thật.
- **Tự liên kết `/link`**: Khách hàng & Admin lấy mã OTP 6 ký tự tại `/account` → tab **Cài đặt** ([Account.vue](file:///d:/backup/CarShowroom/frontend/src/views/Account.vue)).

| Method | Endpoint | Quyền |
|---|---|---|
| GET / PUT | `/api/admin/bots/config` | ADMIN |
| GET | `/api/admin/bots/status`, `/links`, `/logs` | ADMIN |
| POST | `/api/admin/bots/test`, `/simulate` | ADMIN |
| GET / POST | `/api/admin/bots/zalo/qr/status`, `/qr/start`, `/qr/logout` | ADMIN |
| GET / POST / DELETE | `/api/account/bot-links`, `/bot-links/code`, `/bot-links/{id}` | Authenticated |
| POST | `/api/public/bots/{telegram\|zalo}/webhook`, `/zalo/personal-event` | Public + Secret header |
