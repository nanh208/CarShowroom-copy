package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** Trình lắp ráp & cấu hình xe RC tuỳ biến (RC Custom Builder) kèm kiểm tra tương thích. */
@RestController
public class RcBuilderController {
    private final ProductRepo products;
    private final RcCustomBuildRepo builds;

    public RcBuilderController(ProductRepo products, RcCustomBuildRepo builds) {
        this.products = products;
        this.builds = builds;
    }

    @GetMapping("/api/public/rc-builder/parts")
    public Map<String, Object> partsAndShowcase() {
        List<Product> all = products.findAll().stream().filter(p -> p.active && p.stock > 0).toList();
        Map<String, Object> slots = new LinkedHashMap<>();
        slots.put("chassis", all.stream().filter(p -> "RC".equals(p.type) || "KIT".equals(p.type)).map(this::toPartDto).toList());
        slots.put("batteries", all.stream().filter(p -> "BATTERY".equals(p.type)).map(this::toPartDto).toList());
        slots.put("remotes", all.stream().filter(p -> "REMOTE".equals(p.type)).map(this::toPartDto).toList());
        slots.put("wheels", all.stream().filter(p -> "WHEEL".equals(p.type)).map(this::toPartDto).toList());
        slots.put("parts", all.stream().filter(p -> "PART".equals(p.type)).map(this::toPartDto).toList());

        List<Map<String, Object>> communityBuilds = builds.findByIsPublicTrueOrderByCreatedAtDesc().stream()
                .limit(12)
                .map(this::toBuildDto)
                .toList();
        return Map.of("slots", slots, "communityBuilds", communityBuilds);
    }

    public record BuildReq(String title, Long chassisProductId, Long batteryProductId, Long remoteProductId,
                           Long wheelProductId, Long partProductId, Boolean isPublic) {}

    @PostMapping("/api/public/rc-builder/evaluate")
    public Map<String, Object> evaluate(@RequestBody BuildReq r) {
        return computeBuild(r);
    }

    @GetMapping("/api/public/rc-builder/share/{code}")
    public Map<String, Object> loadShared(@PathVariable String code) {
        RcCustomBuild b = builds.findByShareCodeIgnoreCase(code.trim())
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy cấu hình RC chia sẻ"));
        if (!Boolean.TRUE.equals(b.isPublic)) {
            User me = Current.userOrNull();
            boolean canView = me != null && (me.role == Enums.Role.ADMIN || Objects.equals(b.userId, me.id));
            if (!canView) throw ApiException.notFound("Không tìm thấy cấu hình RC chia sẻ");
        }
        BuildReq req = new BuildReq(b.title, b.chassisProductId, b.batteryProductId, b.remoteProductId, b.wheelProductId, b.partProductId, b.isPublic);
        Map<String, Object> res = new LinkedHashMap<>(computeBuild(req));
        res.put("saved", toBuildDto(b));
        return res;
    }

    @GetMapping("/api/rc-builds/mine")
    public List<Map<String, Object>> myBuilds() {
        User me = Current.user();
        return builds.findByUserIdOrderByCreatedAtDesc(me.id).stream().map(this::toBuildDto).toList();
    }

    @PostMapping("/api/rc-builds")
    @Transactional
    public Map<String, Object> saveBuild(@RequestBody BuildReq r) {
        User me = Current.user();
        Map<String, Object> eval = computeBuild(r);
        if (((List<?>) eval.get("items")).isEmpty()) throw ApiException.bad("Hãy chọn ít nhất 1 linh kiện để lưu cấu hình");
        String title = r.title() != null && !r.title().isBlank() ? r.title().trim() : "Cấu hình RC của " + me.fullName;

        RcCustomBuild b = new RcCustomBuild();
        b.shareCode = "RCB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        b.userId = me.id;
        b.authorName = me.fullName;
        b.title = title;
        b.chassisProductId = r.chassisProductId();
        b.batteryProductId = r.batteryProductId();
        b.remoteProductId = r.remoteProductId();
        b.wheelProductId = r.wheelProductId();
        b.partProductId = r.partProductId();
        b.totalPrice = ((Number) eval.get("finalPrice")).longValue();
        b.bundleDiscount = ((Number) eval.get("bundleDiscount")).longValue();
        b.estimatedTopSpeedKmh = ((Number) eval.get("estimatedTopSpeedKmh")).intValue();
        b.powerRating = (String) eval.get("powerRating");
        b.compatibilitySummary = (String) eval.get("summaryText");
        b.isPublic = r.isPublic() == null || r.isPublic();
        return toBuildDto(builds.save(b));
    }

    @PostMapping("/api/public/rc-builder/{id}/like")
    @Transactional
    public Map<String, Object> likeBuild(@PathVariable Long id) {
        RcCustomBuild b = builds.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy cấu hình"));
        b.likesCount += 1;
        builds.save(b);
        return Map.of("likesCount", b.likesCount);
    }

    @DeleteMapping("/api/rc-builds/{id}")
    @Transactional
    public Map<String, Object> deleteBuild(@PathVariable Long id) {
        User me = Current.user();
        RcCustomBuild b = builds.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy cấu hình"));
        if (!Objects.equals(b.userId, me.id) && me.role != Enums.Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Không có quyền xoá cấu hình này");
        }
        builds.delete(b);
        return Map.of("ok", true);
    }

    private Map<String, Object> computeBuild(BuildReq r) {
        Product chassis = findProd(r.chassisProductId());
        Product battery = findProd(r.batteryProductId());
        Product remote = findProd(r.remoteProductId());
        Product wheel = findProd(r.wheelProductId());
        Product part = findProd(r.partProductId());

        List<Product> picked = new ArrayList<>();
        for (Product p : Arrays.asList(chassis, battery, remote, wheel, part)) {
            if (p != null) picked.add(p);
        }

        long rawPrice = picked.stream().mapToLong(p -> p.price).sum();
        int discountPct = picked.size() >= 4 ? 8 : (picked.size() >= 3 ? 5 : 0);
        long bundleDiscount = Math.round(rawPrice * (discountPct / 100.0));
        long finalPrice = Math.max(0, rawPrice - bundleDiscount);

        int topSpeed = chassis != null ? 42 : 0;
        List<Map<String, String>> checks = new ArrayList<>();
        if (chassis == null) {
            checks.add(Map.of("level", "WARN", "text", "Chưa chọn Khung xe RC / Kit làm nền tảng."));
        } else {
            checks.add(Map.of("level", "OK", "text", "Khung nền: " + chassis.name + (chassis.scale != null ? " (" + chassis.scale + ")" : "")));
            if (chassis.name.toLowerCase().contains("x-maxx") || chassis.name.toLowerCase().contains("slash")) topSpeed += 18;
            if (chassis.name.toLowerCase().contains("drift")) topSpeed += 6;
        }
        if (battery != null) {
            String bn = battery.name.toLowerCase();
            if (bn.contains("3s")) {
                topSpeed += 24;
                checks.add(Map.of("level", "OK", "text", "Pin LiPo 3S tăng tốc mạnh (+24 km/h). Cần ESC hỗ trợ 3S & tản nhiệt tốt."));
            } else if (bn.contains("2s")) {
                topSpeed += 14;
                checks.add(Map.of("level", "OK", "text", "Pin LiPo 2S cân bằng, an toàn cho cả người mới và chạy đường trường."));
            } else {
                topSpeed += 6;
                checks.add(Map.of("level", "OK", "text", "Pin NiMH ổn định, bền bỉ khi chơi trong sân."));
            }
        } else if (chassis != null) {
            checks.add(Map.of("level", "INFO", "text", "Gợi ý: Thêm Pin LiPo 2S/3S để đạt hiệu suất tối đa & nhận giảm giá gói."));
        }
        if (part != null && (part.name.toLowerCase().contains("brushless") || part.name.toLowerCase().contains("motor"))) {
            topSpeed += 22;
            checks.add(Map.of("level", "OK", "text", "Combo nâng cấp Brushless đẩy công suất cực đại."));
        }
        if (wheel != null) {
            topSpeed += 5;
            checks.add(Map.of("level", "OK", "text", "Bộ bánh/lốp tuỳ chỉnh: " + wheel.name));
        }
        if (remote != null) {
            checks.add(Map.of("level", "OK", "text", "Tay điều khiển 2.4GHz phản hồi nhanh: " + remote.name));
        }

        String powerRating = topSpeed >= 80 ? "S (Siêu tốc)" : (topSpeed >= 62 ? "A+ (Hiệu năng cao)" : (topSpeed >= 45 ? "A (Tiêu chuẩn)" : "B (Cơ bản)"));
        String summaryText = picked.size() + " món · " + powerRating + " · Ước tính " + topSpeed + " km/h";

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", picked.stream().map(this::toPartDto).toList());
        out.put("slotsCount", picked.size());
        out.put("rawPrice", rawPrice);
        out.put("discountPercent", discountPct);
        out.put("bundleDiscount", bundleDiscount);
        out.put("finalPrice", finalPrice);
        out.put("estimatedTopSpeedKmh", topSpeed);
        out.put("powerRating", powerRating);
        out.put("checks", checks);
        out.put("summaryText", summaryText);
        return out;
    }

    private Product findProd(Long id) {
        return id == null ? null : products.findById(id).filter(p -> p.active).orElse(null);
    }

    private Map<String, Object> toPartDto(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.id);
        m.put("name", p.name);
        m.put("type", p.type);
        m.put("scale", Objects.toString(p.scale, ""));
        m.put("brandName", p.brand != null ? p.brand.name : "");
        m.put("price", p.price);
        m.put("stock", p.stock);
        m.put("image", !p.images.isEmpty() ? p.images.get(0) : "/images/logo-mark.png");
        return m;
    }

    private Map<String, Object> toBuildDto(RcCustomBuild b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.id);
        m.put("shareCode", b.shareCode);
        m.put("userId", b.userId);
        m.put("authorName", Objects.toString(b.authorName, "ARES Racer"));
        m.put("title", b.title);
        m.put("chassisProductId", b.chassisProductId);
        m.put("batteryProductId", b.batteryProductId);
        m.put("remoteProductId", b.remoteProductId);
        m.put("wheelProductId", b.wheelProductId);
        m.put("partProductId", b.partProductId);
        m.put("totalPrice", b.totalPrice);
        m.put("bundleDiscount", b.bundleDiscount);
        m.put("estimatedTopSpeedKmh", b.estimatedTopSpeedKmh);
        m.put("powerRating", Objects.toString(b.powerRating, "A"));
        m.put("compatibilitySummary", Objects.toString(b.compatibilitySummary, ""));
        m.put("likesCount", b.likesCount);
        m.put("createdAt", b.createdAt);
        return m;
    }
}
