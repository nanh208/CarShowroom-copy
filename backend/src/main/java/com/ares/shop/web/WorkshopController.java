package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Xưởng dịch vụ bảo dưỡng/độ xe RC & Chứng nhận chính hãng điện tử QR cho đơn hàng. */
@RestController
public class WorkshopController {
    private static final List<Map<String, Object>> SERVICES = List.of(
            Map.of("code", "MAINTENANCE", "name", "Bảo dưỡng & Cân chỉnh gầm RC", "price", 250_000L, "duration", "2 - 4 giờ", "desc", "Vệ sinh truyền động, tra dầu vi sai, cân chỉnh độ chụm bánh và kiểm tra pin LiPo."),
            Map.of("code", "UPGRADE_BRUSHLESS", "name", "Độ combo Brushless & ESC tốc độ cao", "price", 450_000L, "duration", "1 ngày", "desc", "Lắp đặt động cơ không chổi than, hàn jack XT60/T-Plug, cài đặt thông số ESC & test đường chạy."),
            Map.of("code", "CUSTOM_PAINT", "name", "Sơn Body & Lên tem đấu tuỳ chỉnh", "price", 650_000L, "duration", "3 - 5 ngày", "desc", "Sơn Polycarbonate chuyên dụng hoặc sơn phủ bóng bảo vệ Diecast 1:18 kèm bộ decal thiết kế riêng."),
            Map.of("code", "REPAIR", "name", "Sửa chữa bo mạch, Servo & Hộp số", "price", 200_000L, "duration", "1 - 2 ngày", "desc", "Kiểm tra miễn phí lỗi mất sóng TX/RX, thay nhông visai, thay servo đánh lái kim loại."),
            Map.of("code", "AUTHENTICATION", "name", "Giám định chính hãng & Niêm phong hộp", "price", 150_000L, "duration", "1 giờ", "desc", "Kiểm tra bản quyền tem hãng, tình trạng sơn zin & cấp chứng nhận sưu tầm ARES Certified.")
    );

    private static final Set<String> VALID_STATUS = Set.of("BOOKED", "INSPECTING", "REPAIRING", "READY", "COMPLETED", "CANCELLED");

    private final WorkshopBookingRepo bookings;
    private final OrderRepo orders;
    private final ProductRepo products;
    private final NotificationRepo notifications;
    private final UserRepo users;

    public WorkshopController(WorkshopBookingRepo bookings, OrderRepo orders, ProductRepo products, NotificationRepo notifications, UserRepo users) {
        this.bookings = bookings;
        this.orders = orders;
        this.products = products;
        this.notifications = notifications;
        this.users = users;
    }

    @GetMapping("/api/public/workshop/services")
    public List<Map<String, Object>> services() {
        return SERVICES;
    }

    public record BookingReq(String customerName, String phone, String modelName, String serviceType,
                             LocalDate preferredDate, String preferredSlot, String notes) {}

    @PostMapping("/api/public/workshop/bookings")
    @Transactional
    public WorkshopBooking book(@RequestBody BookingReq r) {
        User u = Current.userOrNull();
        String name = r.customerName() != null && !r.customerName().isBlank() ? r.customerName().trim() : (u != null ? u.fullName : null);
        String phone = r.phone() != null && !r.phone().isBlank() ? r.phone().trim() : (u != null ? u.phone : null);
        if (name == null || name.isBlank() || phone == null || phone.isBlank()) throw ApiException.bad("Vui lòng nhập họ tên và số điện thoại liên hệ");
        if (r.modelName() == null || r.modelName().isBlank()) throw ApiException.bad("Vui lòng nhập tên xe / mẫu mô hình cần làm dịch vụ");

        String st = r.serviceType() != null ? r.serviceType().trim().toUpperCase() : "MAINTENANCE";
        Map<String, Object> svc = SERVICES.stream().filter(s -> s.get("code").equals(st)).findFirst().orElse(SERVICES.get(0));

        WorkshopBooking b = new WorkshopBooking();
        b.code = "WS-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        b.userId = u != null ? u.id : null;
        b.customerName = name;
        b.phone = phone;
        b.modelName = r.modelName().trim();
        b.serviceType = (String) svc.get("code");
        b.preferredDate = r.preferredDate() != null ? r.preferredDate() : LocalDate.now().plusDays(1);
        b.preferredSlot = r.preferredSlot() != null && !r.preferredSlot().isBlank() ? r.preferredSlot().trim() : "09:00 - 11:30";
        b.notes = Objects.toString(r.notes(), "").trim();
        b.estimatedCost = ((Number) svc.get("price")).longValue();
        b.finalCost = b.estimatedCost;
        return bookings.save(b);
    }

    @GetMapping("/api/public/workshop/track/{code}")
    public WorkshopBooking track(@PathVariable String code) {
        return bookings.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy phiếu xưởng " + code));
    }

    @GetMapping("/api/workshop/mine")
    public List<WorkshopBooking> mine() {
        return bookings.findByUserIdOrderByCreatedAtDesc(Current.user().id);
    }

    @GetMapping("/api/admin/workshop")
    public List<WorkshopBooking> adminAll() {
        return bookings.findAllByOrderByCreatedAtDesc();
    }

    public record AdminUpdateBookingReq(String status, Long finalCost, String technicianNote) {}

    @PatchMapping("/api/admin/workshop/{id}")
    @Transactional
    public WorkshopBooking adminUpdate(@PathVariable Long id, @RequestBody AdminUpdateBookingReq r) {
        WorkshopBooking b = bookings.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy lịch hẹn"));
        if (r.status() != null && VALID_STATUS.contains(r.status().toUpperCase())) b.status = r.status().toUpperCase();
        if (r.finalCost() != null && r.finalCost() >= 0) b.finalCost = r.finalCost();
        if (r.technicianNote() != null) b.technicianNote = r.technicianNote().trim();
        b.updatedAt = LocalDateTime.now();
        WorkshopBooking saved = bookings.save(b);
        if (b.userId != null) {
            users.findById(b.userId).ifPresent(u -> {
                Notification n = new Notification();
                n.user = u;
                n.kind = "SYSTEM";
                n.title = "Cập nhật xưởng RC · " + b.code;
                n.body = "Xe \"" + b.modelName + "\" chuyển trạng thái: " + b.status;
                n.link = "/workshop";
                notifications.save(n);
            });
        }
        return saved;
    }

    // ===== Digital E-Certificate & QR Verification =====
    @GetMapping("/api/public/certificate/{orderCode}")
    public Map<String, Object> digitalCertificate(@PathVariable String orderCode) {
        CustomerOrder o = orders.findByCode(orderCode.trim())
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng " + orderCode));
        boolean eligible = o.paymentStatus == Enums.PaymentStatus.PAID || o.status == Enums.OrderStatus.COMPLETED;
        List<Map<String, Object>> verifiedItems = new ArrayList<>();
        LocalDate baseDate = (o.paidAt != null ? o.paidAt : o.createdAt).toLocalDate();
        for (OrderItem it : o.items) {
            int months = 6;
            String brandName = "ARES Chính Hãng";
            if (it.productId != null) {
                Product p = products.findById(it.productId).orElse(null);
                if (p != null) {
                    if (p.warrantyMonths > 0) months = p.warrantyMonths;
                    if (p.brand != null) brandName = p.brand.name;
                }
            }
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("productId", it.productId);
            im.put("productName", it.productName);
            im.put("variantName", Objects.toString(it.variantName, ""));
            im.put("quantity", it.quantity);
            im.put("brandName", brandName);
            im.put("warrantyMonths", months);
            im.put("warrantyUntil", baseDate.plusMonths(months).toString());
            im.put("image", Objects.toString(it.image, "/images/logo-mark.png"));
            verifiedItems.add(im);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("certificateId", "ARES-CERT-" + o.code);
        res.put("orderCode", o.code);
        res.put("eligible", eligible);
        res.put("statusLabel", eligible ? "CHỨNG NHẬN CHÍNH HÃNG HỢP LỆ" : "CHỜ XÁC NHẬN THANH TOÁN / HOÀN TẤT");
        res.put("ownerName", maskName(o.buyerName));
        res.put("issuedDate", baseDate.toString());
        res.put("totalValue", o.total);
        res.put("sealHash", sha256Short("ARES-SEAL|" + o.code + "|" + o.total + "|" + baseDate));
        res.put("items", verifiedItems);
        return res;
    }

    private static String maskName(String s) {
        if (s == null || s.isBlank()) return "Khách sưu tầm ARES";
        String[] parts = s.trim().split("\\s+");
        if (parts.length == 1) return parts[0].charAt(0) + "***";
        return parts[0] + " *** " + parts[parts.length - 1];
    }

    private static String sha256Short(String input) {
        try {
            byte[] dig = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(String.format("%02X", dig[i]));
            return sb.toString();
        } catch (Exception e) {
            return "ARES2026SEAL";
        }
    }
}
