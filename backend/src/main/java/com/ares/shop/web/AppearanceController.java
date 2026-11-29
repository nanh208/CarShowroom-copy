package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.SettingRepo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** Giao diện toàn site do admin cấu hình (áp dụng cho mọi khách): theme 2.0/1.0, sáng/tối, ngày lễ & hiệu ứng đặc trưng, ảnh nền. */
@RestController
public class AppearanceController {
    public static final Set<String> HOLIDAYS = Set.of("none", "christmas", "tet", "spring", "valentine", "midautumn", "halloween", "national", "blackfriday", "kitty");
    static final Map<String, Object> DEFAULTS;
    static {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("theme", "v1"); d.put("mode", "light"); d.put("fontScale", 1.0); d.put("contrast", false); d.put("density", "comfy");
        d.put("bgImage", ""); d.put("bgOverlay", 0.78); d.put("bgBlur", 0); d.put("bgFit", "cover"); d.put("bgAttach", "fixed"); d.put("bgPages", "all");
        d.put("holiday", "none"); d.put("holidayEffect", true); d.put("holidayIntensity", "medium"); d.put("holidayBanner", ""); d.put("holidayAuto", false);
        d.put("holidayDecor", true); d.put("holidayCursor", true); d.put("assistant3d", true);
        DEFAULTS = Collections.unmodifiableMap(d);
    }
    private final SettingRepo settings; private final ObjectMapper json = new ObjectMapper();
    @org.springframework.beans.factory.annotation.Autowired(required = false) private com.ares.shop.service.PublicCatalogCacheService cache;
    public AppearanceController(SettingRepo settings) { this.settings = settings; }

    public static String resolveEffectiveHoliday(String holiday, boolean auto) {
        if (holiday != null && !"none".equals(holiday) && HOLIDAYS.contains(holiday)) return holiday;
        if (auto) {
            java.time.LocalDate today = java.time.LocalDate.now();
            int m = today.getMonthValue(), day = today.getDayOfMonth();
            if (m == 12 && day <= 26) return "christmas";
            if ((m == 1 && day >= 15) || (m == 2 && day <= 10)) return "tet";
            if (m == 2 && day >= 11 && day <= 15) return "valentine";
            if ((m == 2 && day >= 16) || (m == 3 && day <= 15)) return "spring";
            if ((m == 4 && day >= 27) || (m == 5 && day <= 2) || (m == 8 && day >= 28) || (m == 9 && day <= 4)) return "national";
            if (m == 9 && day >= 10) return "midautumn";
            if (m == 10 && day >= 20) return "halloween";
            if (m == 11 && day >= 20) return "blackfriday";
        }
        return "none";
    }

    @GetMapping("/api/public/appearance")
    public Map<String, Object> get() {
        java.util.function.Supplier<Map<String, Object>> loader = () -> {
            Map<String, Object> m = new LinkedHashMap<>(DEFAULTS);
            settings.findById("appearance").ifPresent(s -> { try { m.putAll(json.readValue(s.v, Map.class)); } catch (Exception ignored) {} });
            m.keySet().retainAll(DEFAULTS.keySet());
            m.put("effectiveHoliday", resolveEffectiveHoliday(String.valueOf(m.get("holiday")), Boolean.TRUE.equals(m.get("holidayAuto"))));
            return m;
        };
        return cache == null ? loader.get() : cache.getOrLoad("public:appearance", java.time.Duration.ofSeconds(60), loader);
    }

    @PutMapping("/api/admin/appearance")
    public Map<String, Object> save(@RequestBody Map<String, Object> b) throws Exception {
        if (Current.user().role != Enums.Role.ADMIN) throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "Chỉ quản trị viên được đổi giao diện");
        Map<String, Object> m = new LinkedHashMap<>(get());
        m.remove("effectiveHoliday");
        pick(b, m, "theme", Set.of("v2", "v1")); pick(b, m, "mode", Set.of("light", "dark")); pick(b, m, "density", Set.of("comfy", "compact"));
        pick(b, m, "bgFit", Set.of("cover", "contain", "repeat")); pick(b, m, "bgAttach", Set.of("fixed", "scroll")); pick(b, m, "bgPages", Set.of("all", "home"));
        pick(b, m, "holiday", HOLIDAYS); pick(b, m, "holidayIntensity", Set.of("low", "medium", "high"));
        if (b.get("fontScale") instanceof Number n) { double v = n.doubleValue(); if (!List.of(0.9, 1.0, 1.125, 1.25).contains(v)) throw ApiException.bad("Cỡ chữ không hợp lệ"); m.put("fontScale", v); }
        if (b.containsKey("contrast")) m.put("contrast", Boolean.TRUE.equals(b.get("contrast")));
        if (b.containsKey("holidayEffect")) m.put("holidayEffect", Boolean.TRUE.equals(b.get("holidayEffect")));
        if (b.containsKey("holidayAuto")) m.put("holidayAuto", Boolean.TRUE.equals(b.get("holidayAuto")));
        if (b.containsKey("holidayDecor")) m.put("holidayDecor", Boolean.TRUE.equals(b.get("holidayDecor")));
        if (b.containsKey("holidayCursor")) m.put("holidayCursor", Boolean.TRUE.equals(b.get("holidayCursor")));
        if (b.containsKey("assistant3d")) m.put("assistant3d", Boolean.TRUE.equals(b.get("assistant3d")));
        if (b.containsKey("holidayBanner")) {
            String hb = Optional.ofNullable(b.get("holidayBanner")).map(Object::toString).orElse("").trim();
            if (hb.length() > 180) throw ApiException.bad("Thông điệp lễ hội tối đa 180 ký tự");
            m.put("holidayBanner", hb);
        }
        if (b.get("bgOverlay") instanceof Number n) m.put("bgOverlay", Math.max(0.3, Math.min(0.95, n.doubleValue()))); // tối thiểu 30% để chữ luôn đọc được
        if (b.get("bgBlur") instanceof Number n) m.put("bgBlur", Math.max(0, Math.min(20, n.intValue())));
        if (b.containsKey("bgImage")) {
            String u = Optional.ofNullable(b.get("bgImage")).map(Object::toString).orElse("").trim();
            if (!u.isEmpty() && !(u.startsWith("/uploads/") || u.startsWith("/images/") || u.matches("^https://[^\\s\"'()<>]+$"))) throw ApiException.bad("Ảnh nền phải là ảnh đã tải lên hoặc URL https");
            if (u.length() > 500) throw ApiException.bad("URL quá dài");
            m.put("bgImage", u);
        }
        AppSetting s = new AppSetting(); s.k = "appearance"; s.v = json.writeValueAsString(m); settings.save(s);
        if (cache != null) cache.evictPrefix("public:appearance");
        Map<String, Object> out = new LinkedHashMap<>(m);
        out.put("effectiveHoliday", resolveEffectiveHoliday(String.valueOf(out.get("holiday")), Boolean.TRUE.equals(out.get("holidayAuto"))));
        return out;
    }
    @DeleteMapping("/api/admin/appearance")
    public Map<String, Object> reset() {
        if (Current.user().role != Enums.Role.ADMIN) throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "Chỉ quản trị viên được đổi giao diện");
        settings.deleteById("appearance");
        if (cache != null) cache.evictPrefix("public:appearance");
        return get();
    }
    private static void pick(Map<String, Object> b, Map<String, Object> m, String k, Set<String> ok) {
        if (!b.containsKey(k)) return; Object v = b.get(k); if (v == null || !ok.contains(v.toString())) throw ApiException.bad("Giá trị không hợp lệ: " + k); m.put(k, v.toString());
    }
}
