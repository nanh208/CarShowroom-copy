package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.SettingRepo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/** Image presentation only; no product, order or pricing mutations. Shared by both storefront themes. */
@RestController
public class MediaLayoutController {
    private static final String PREFIX = "media.layout.";
    private final SettingRepo settings;
    private final ObjectMapper json = new ObjectMapper();
    @org.springframework.beans.factory.annotation.Autowired(required = false) private com.ares.shop.service.PublicCatalogCacheService cache;
    public MediaLayoutController(SettingRepo settings) { this.settings = settings; }

    @GetMapping("/api/public/media-layout")
    public Map<String, Object> list() {
        java.util.function.Supplier<Map<String, Object>> loader = () -> {
            Map<String, Object> result = new LinkedHashMap<>();
            for (AppSetting s : settings.findAll()) if (s.k.startsWith(PREFIX)) {
                try { result.put(s.k.substring(PREFIX.length()), json.readValue(s.v, Map.class)); } catch (Exception ignored) {}
            }
            return result;
        };
        return cache == null ? loader.get() : cache.getOrLoad("public:media-layout", java.time.Duration.ofSeconds(60), loader);
    }

    @PutMapping("/api/admin/media-layout/{key}")
    public Map<String, Object> save(@PathVariable String key, @RequestBody Map<String, Object> input) throws Exception {
        admin(); validateKey(key);
        String src = Objects.toString(input.get("src"), "").trim();
        if (src.length() > 500 || (!src.isEmpty() && !(src.startsWith("/images/") || src.startsWith("/uploads/") || src.matches("^https://[^\\s\"'()<>]+$")))) throw ApiException.bad("Ảnh phải là URL https hoặc ảnh tải lên trong hệ thống");
        if (src.contains("..")) throw ApiException.bad("Đường dẫn ảnh không hợp lệ");
        String fit = Objects.toString(input.get("fit"), "cover");
        if (!Set.of("cover", "contain").contains(fit)) throw ApiException.bad("Kiểu hiển thị không hợp lệ");
        String ratio = Objects.toString(input.get("ratio"), "original");
        if (!Set.of("original", "16/9", "3/2", "4/3", "1/1", "21/9").contains(ratio)) throw ApiException.bad("Tỷ lệ ảnh không hợp lệ");
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("src", src); value.put("fit", fit); value.put("ratio", ratio);
        value.put("x", number(input.get("x"), 50, 0, 100)); value.put("y", number(input.get("y"), 50, 0, 100));
        value.put("height", number(input.get("height"), 0, 0, 900));
        AppSetting s = new AppSetting(); s.k = PREFIX + key; s.v = json.writeValueAsString(value); settings.save(s);
        if (cache != null) cache.evictPrefix("public:media-layout");
        return value;
    }

    @DeleteMapping("/api/admin/media-layout/{key}")
    public Map<String, Object> reset(@PathVariable String key) { admin(); validateKey(key); settings.deleteById(PREFIX + key); if (cache != null) cache.evictPrefix("public:media-layout"); return Map.of("reset", true); }
    private void admin() { if (Current.user() == null || Current.user().role != Enums.Role.ADMIN) throw new ApiException(HttpStatus.FORBIDDEN, "Chỉ quản trị viên được chỉnh ảnh giao diện"); }
    private void validateKey(String key) { if (!key.matches("[a-zA-Z0-9:_-]{1,120}")) throw ApiException.bad("Vị trí ảnh không hợp lệ"); }
    private int number(Object value, int fallback, int min, int max) { return value instanceof Number n ? Math.max(min, Math.min(max, n.intValue())) : fallback; }
}
