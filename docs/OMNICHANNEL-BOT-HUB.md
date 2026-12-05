# Bot Đa Kênh ARES Toys (Zalo · Telegram · Discord)

Hệ thống **Omnichannel Role-Based Bot Hub** cho phép dùng **1 bot duy nhất trên mỗi nền tảng** (Zalo, Telegram, Discord) để phục vụ đồng thời **Khách hàng** và **Admin / Nhân viên** qua cùng 1 bộ xử lý trung tâm (`BotCommandRouter` + `OmnichannelDispatcher` + `BotOutboxJob`).

---

## 1. Kiến trúc & Phân quyền (1 Bộ não — 3 Kênh — 2 Vai trò)

| Vai trò | Điều kiện kích hoạt | Quyền & Tính năng |
|---|---|---|
| **Khách hàng** | Mặc định cho mọi người nhắn tin tới bot, hoặc tài khoản `USER` đã `/link <mã>` | - `/tra <mã đơn>` (nhập kèm SĐT hoặc `/link` để xem chi tiết sản phẩm & tổng tiền)<br>- `/don`: xem 5 đơn hàng gần nhất<br>- `/hotro <nội dung>`: tạo phiếu hỗ trợ (Ticket) trực tiếp tới CSKH<br>- `/voucher`: xem mã giảm giá công khai<br>- Nhắn tự do hoặc `/xe <từ khoá>`: AI gợi ý mẫu xe từ `AiConsultantService` (kèm ảnh minh hoạ khi có)<br>- Nhận tự động tiến độ đơn hàng, thông báo bị vượt giá / thắng đấu giá (`AuctionOutbid`/`AuctionWon`), và cảnh báo hàng về / giảm giá (`CustomerWatchAlert`) với bộ lọc tùy chọn theo từng liên kết trong `/account` |
| **Admin / Nhân viên** | Gửi từ `Admin Chat / Channel ID` đã cấu hình trong `/admin/bots`, **hoặc** đã `/link` bằng tài khoản `ADMIN` / `STAFF` | - Nhận thông báo đơn mới (`PENDING`), tiền đã vào (`PAID`), yêu cầu đổi trả mới, ticket mới, cảnh báo tồn kho thấp (`<= 5`), báo cáo tổng kết ngày theo giờ cấu hình, và cảnh báo mất phiên Zalo QR<br>- Đơn hàng: `/doncho`, `/duyet <mã>`, `/giao <mã>`, `/hoanthanh <mã>`, `/paid <mã>`, `/huy <mã> [lý do]` + nút bấm duyệt nhanh (có khóa đồng thời từng đơn & ghi `AuditLog`)<br>- Đổi trả: `/doitra`, `/duyetdoitra <id>`, `/tuchoidoitra <id> [lý do]`, `/hoantien <id>` + nút `RET:*`<br>- CSKH & Kho: `/ticket`, `/traloi <mã> <nội dung>`, `/kho`, `/nhapkho <SKU> +<SL>`<br>- Thống kê: `/stats` & báo cáo tổng kết cuối ngày |

Khi Admin duyệt đơn, xử lý đổi trả, nhập kho hoặc trả lời ticket qua bot, hệ thống cập nhật trực tiếp DB, ghi `StockMovement` / `AuditLog`, đồng bộ thông báo chuông web, gửi Gmail và đẩy phản hồi về bot của khách hàng.

---

## 2. Cơ chế kết nối từng nền tảng (chạy được ngay trên localhost)

| Nền tảng | Lớp vận chuyển | Tính năng nổi bật |
|---|---|---|
| **Telegram** (`TelegramBotClient`) | Long-Polling (`getUpdates`) + Webhook `/api/public/bots/telegram/webhook` | Tự đăng ký menu lệnh (`setMyCommands`) riêng cho Khách & Admin; hỗ trợ `sendPhoto` (kèm fallback text nếu URL/caption vượt giới hạn) và nút bấm Inline Keyboard sửa thẻ tại chỗ. |
| **Discord** (`DiscordBotClient`) | Gateway WebSocket v10 + REST | Tự đăng ký Slash Commands (`/help`, `/tra`, `/hotro`, `/doncho`, `/doitra`, `/ticket`, `/kho`, `/stats`), xử lý cả `APPLICATION_COMMAND` (`type == 2`) và nút bấm (`type == 3`), hiển thị bằng Embeds có màu trạng thái & thumbnail. |
| **Zalo** (`ZaloBotClient` + `zalo-qr-bridge`) | **1) Tài khoản Zalo cá nhân QR (`PERSONAL_QR`, mặc định)** hoặc **2) Zalo Bot Platform (`BOT_API`)** | Chế độ `PERSONAL_QR` chạy dịch vụ Node `zalo-qr-bridge` (cổng `127.0.0.1:8787`, `zca-js`) có hàng đợi FIFO giãn cách tối thiểu `1500ms` chống khóa spam, hỗ trợ gửi ảnh đính kèm tạm (tự fallback text) và tự động giám sát mất phiên QR. |

---

## 3. Độ tin cậy & Outbox Retry

Mọi thông báo chủ động gửi qua `OmnichannelDispatcher` đều được lưu vào bảng `bot_outbox_jobs` (`PENDING` → `SENT` / `FAILED`) và thử lại tự động theo lịch backoff **10s → 30s → 2 phút** (tối đa 3 lần), có nút **Gửi lại** thủ công ngay trong trang quản trị `/admin/bots`.

---

## 4. Chạy dịch vụ Zalo QR Bridge cùng Backend & Frontend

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

---

## 5. Trang quản trị & API chính

- **Admin UI**: `/admin/bots` ([AdminBots.vue](file:///d:/backup/CarShowroom/frontend/src/views/admin/AdminBots.vue)) — cấu hình 3 bot, quét QR Zalo, bật/tắt thông báo & giờ gửi báo cáo ngày, Simulator 2 vai trò (có ảnh gợi ý), hàng đợi Outbox & Retry, lọc nhật ký 100 tin nhắn gần nhất theo kênh / vai trò / từ khóa.
- **Tự liên kết `/link`**: `/account` → tab **Cài đặt** ([Account.vue](file:///d:/backup/CarShowroom/frontend/src/views/Account.vue)) — lấy mã 6 ký tự và tùy chọn nhận thông báo (`Tiến độ đơn`, `Đấu giá`, `Hàng về / Giảm giá`) cho từng liên kết.

| Method | Endpoint | Quyền |
|---|---|---|
| GET / PUT | `/api/admin/bots/config` | ADMIN |
| GET | `/api/admin/bots/status`, `/links`, `/logs?platform=&role=&q=`, `/outbox` | ADMIN |
| POST | `/api/admin/bots/test`, `/simulate`, `/outbox/{id}/retry`, `/digest/send` | ADMIN |
| GET / POST | `/api/admin/bots/zalo/qr/status`, `/qr/start`, `/qr/logout` | ADMIN |
| GET / POST / PUT / DELETE | `/api/account/bot-links`, `/bot-links/code`, `/bot-links/{id}/prefs`, `/bot-links/{id}` | Authenticated |
| POST | `/api/public/bots/{telegram\|zalo}/webhook`, `/zalo/personal-event` | Public + Secret header |
