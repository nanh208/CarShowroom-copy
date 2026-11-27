package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
public class GarageController {
    private static final Set<String> VALID_GRADES = Set.of("MINT_SEALED", "BOXED", "LOOSE", "CUSTOM");
    private final GarageItemRepo garageItems;
    private final UserRepo users;
    private final ProductRepo products;
    private final OrderRepo orders;
    private final LookbookRepo lookbooks;

    public GarageController(GarageItemRepo garageItems, UserRepo users, ProductRepo products, OrderRepo orders, LookbookRepo lookbooks) {
        this.garageItems = garageItems;
        this.users = users;
        this.products = products;
        this.orders = orders;
        this.lookbooks = lookbooks;
    }

    @GetMapping("/api/account/garage")
    public Map<String, Object> myGarage() {
        User me = Current.user();
        return buildPayload(me, true);
    }

    public record GarageItemReq(Long productId, String title, String brandName, String scale, String conditionGrade,
                                String editionNumber, String shelfName, long purchasePrice, long estimatedValue,
                                LocalDate acquiredDate, String imageUrl, String notes, boolean forTrade) {}

    @PostMapping("/api/account/garage")
    @Transactional
    public GarageItem addItem(@RequestBody GarageItemReq r) {
        User me = Current.user();
        Product p = r.productId() != null ? products.findById(r.productId()).orElse(null) : null;
        GarageItem item = new GarageItem();
        item.user = me;
        item.productId = p != null ? p.id : r.productId();
        item.title = notBlank(r.title(), p != null ? p.name : null);
        if (item.title == null) throw ApiException.bad("Tên mẫu xe bắt buộc");
        item.brandName = notBlank(r.brandName(), p != null && p.brand != null ? p.brand.name : "");
        item.scale = notBlank(r.scale(), p != null ? p.scale : "");
        item.conditionGrade = r.conditionGrade() != null && VALID_GRADES.contains(r.conditionGrade()) ? r.conditionGrade() : "MINT_SEALED";
        item.editionNumber = r.editionNumber();
        item.shelfName = notBlank(r.shelfName(), "Kệ chính");
        item.purchasePrice = Math.max(0, r.purchasePrice() > 0 ? r.purchasePrice() : (p != null ? p.price : 0));
        item.estimatedValue = Math.max(0, r.estimatedValue() > 0 ? r.estimatedValue() : (p != null ? p.price : item.purchasePrice));
        item.acquiredDate = r.acquiredDate() != null ? r.acquiredDate() : LocalDate.now();
        item.imageUrl = notBlank(r.imageUrl(), (p != null && !p.images.isEmpty()) ? p.images.get(0) : "");
        item.notes = r.notes();
        item.forTrade = r.forTrade();
        return garageItems.save(item);
    }

    @PutMapping("/api/account/garage/{id}")
    @Transactional
    public GarageItem updateItem(@PathVariable Long id, @RequestBody GarageItemReq r) {
        User me = Current.user();
        GarageItem item = garageItems.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy mẫu xe"));
        if (!item.user.id.equals(me.id)) throw new ApiException(HttpStatus.FORBIDDEN, "Không có quyền chỉnh sửa");
        if (r.title() != null && !r.title().isBlank()) item.title = r.title().trim();
        item.brandName = Objects.toString(r.brandName(), item.brandName);
        item.scale = Objects.toString(r.scale(), item.scale);
        if (r.conditionGrade() != null && VALID_GRADES.contains(r.conditionGrade())) item.conditionGrade = r.conditionGrade();
        item.editionNumber = r.editionNumber();
        item.shelfName = notBlank(r.shelfName(), "Kệ chính");
        item.purchasePrice = Math.max(0, r.purchasePrice());
        item.estimatedValue = Math.max(0, r.estimatedValue());
        item.acquiredDate = r.acquiredDate();
        if (r.imageUrl() != null) item.imageUrl = r.imageUrl().trim();
        item.notes = r.notes();
        item.forTrade = r.forTrade();
        return garageItems.save(item);
    }

    @DeleteMapping("/api/account/garage/{id}")
    @Transactional
    public Map<String, Object> deleteItem(@PathVariable Long id) {
        User me = Current.user();
        GarageItem item = garageItems.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy mẫu xe"));
        if (!item.user.id.equals(me.id)) throw new ApiException(HttpStatus.FORBIDDEN, "Không có quyền xoá");
        garageItems.delete(item);
        return Map.of("ok", true);
    }

    public record GarageProfileReq(String slug, String title, String bio, boolean isPublic) {}

    @PutMapping("/api/account/garage/profile")
    @Transactional
    public Map<String, Object> updateProfile(@RequestBody GarageProfileReq r) {
        User u = users.findById(Current.user().id).orElseThrow();
        String slug = r.slug() == null ? "" : r.slug().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]", "-").replaceAll("-+", "-").replaceAll("(^-|-$)", "");
        if (r.isPublic() && slug.length() < 3) {
            throw ApiException.bad("Đường dẫn Showroom công khai cần tối thiểu 3 ký tự (a-z, 0-9, -)");
        }
        if (!slug.isEmpty()) {
            users.findByGarageSlugIgnoreCase(slug).filter(other -> !other.id.equals(u.id)).ifPresent(other -> {
                throw ApiException.bad("Đường dẫn Showroom này đã có người sử dụng");
            });
            u.garageSlug = slug;
        } else {
            u.garageSlug = null;
        }
        u.garageTitle = r.title() != null ? r.title().trim() : null;
        u.garageBio = r.bio() != null ? r.bio().trim() : null;
        u.garagePublic = r.isPublic();
        users.save(u);
        return profileOf(u);
    }

    @PostMapping("/api/account/garage/import-orders")
    @Transactional
    public Map<String, Object> importFromOrders() {
        User me = Current.user();
        int imported = 0;
        for (CustomerOrder o : orders.findByUserIdOrderByCreatedAtDesc(me.id)) {
            if (o.status == Enums.OrderStatus.CANCELLED || o.status == Enums.OrderStatus.RETURNED) continue;
            if (o.status != Enums.OrderStatus.COMPLETED && o.paymentStatus != Enums.PaymentStatus.PAID) continue;
            for (OrderItem it : o.items) {
                if (it.productId == null) continue;
                if (garageItems.existsByUserIdAndOrderCodeAndProductId(me.id, o.code, it.productId)) continue;
                Product p = products.findById(it.productId).orElse(null);
                GarageItem g = new GarageItem();
                g.user = me;
                g.productId = it.productId;
                g.orderCode = o.code;
                g.title = it.productName;
                g.brandName = p != null && p.brand != null ? p.brand.name : "";
                g.scale = p != null ? p.scale : "";
                g.conditionGrade = "MINT_SEALED";
                g.shelfName = p != null && p.scale != null && !p.scale.isBlank() ? "Kệ " + p.scale : "Kệ ARES";
                g.purchasePrice = it.unitPrice;
                g.estimatedValue = p != null ? p.price : it.unitPrice;
                g.acquiredDate = o.createdAt != null ? o.createdAt.toLocalDate() : LocalDate.now();
                g.imageUrl = notBlank(it.image, (p != null && !p.images.isEmpty()) ? p.images.get(0) : "");
                garageItems.save(g);
                imported++;
            }
        }
        Map<String, Object> payload = buildPayload(me, true);
        payload.put("importedCount", imported);
        return payload;
    }

    @GetMapping("/api/public/garage/{slug}")
    public Map<String, Object> publicShowcase(@PathVariable String slug) {
        User owner = users.findByGarageSlugIgnoreCase(slug.trim())
                .filter(u -> Boolean.TRUE.equals(u.garagePublic) && !u.locked)
                .orElseThrow(() -> ApiException.notFound("Showroom sưu tầm không tồn tại hoặc đang ở chế độ riêng tư"));
        return buildPayload(owner, false);
    }

    private Map<String, Object> buildPayload(User owner, boolean includeSetProgress) {
        List<GarageItem> items = garageItems.findByUserIdOrderByCreatedAtDesc(owner.id);
        long totalCost = items.stream().mapToLong(i -> i.purchasePrice).sum();
        long totalValue = items.stream().mapToLong(i -> i.estimatedValue).sum();
        long forTradeCount = items.stream().filter(i -> i.forTrade).count();

        Map<String, Long> byScale = new LinkedHashMap<>();
        Map<String, Long> byBrand = new LinkedHashMap<>();
        Set<String> shelves = new LinkedHashSet<>();
        Set<Long> ownedProductIds = new HashSet<>();
        for (GarageItem g : items) {
            if (g.scale != null && !g.scale.isBlank()) byScale.merge(g.scale, 1L, Long::sum);
            if (g.brandName != null && !g.brandName.isBlank()) byBrand.merge(g.brandName, 1L, Long::sum);
            if (g.shelfName != null && !g.shelfName.isBlank()) shelves.add(g.shelfName);
            if (g.productId != null) ownedProductIds.add(g.productId);
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalCount", items.size());
        stats.put("totalCost", totalCost);
        stats.put("totalEstimatedValue", totalValue);
        stats.put("forTradeCount", forTradeCount);
        stats.put("byScale", byScale);
        stats.put("byBrand", byBrand);
        stats.put("shelves", shelves);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("profile", profileOf(owner));
        out.put("items", items);
        out.put("stats", stats);

        if (includeSetProgress) {
            List<Map<String, Object>> sets = new ArrayList<>();
            for (Lookbook lb : lookbooks.findAllByOrderBySortOrderAscIdAsc()) {
                if (!lb.active || lb.productIds == null || lb.productIds.isEmpty()) continue;
                List<Long> missing = new ArrayList<>();
                int owned = 0;
                for (Long pid : lb.productIds) {
                    if (ownedProductIds.contains(pid)) owned++;
                    else missing.add(pid);
                }
                sets.add(Map.of(
                        "slug", Objects.toString(lb.slug, ""),
                        "title", Objects.toString(lb.title, ""),
                        "ownedCount", owned,
                        "totalCount", lb.productIds.size(),
                        "missingProductIds", missing
                ));
            }
            out.put("setProgress", sets);
        }
        return out;
    }

    private static Map<String, Object> profileOf(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("slug", Objects.toString(u.garageSlug, ""));
        m.put("title", notBlank(u.garageTitle, "Garage của " + Objects.toString(u.fullName, "Nhà sưu tầm")));
        m.put("bio", Objects.toString(u.garageBio, ""));
        m.put("isPublic", Boolean.TRUE.equals(u.garagePublic));
        m.put("ownerName", Objects.toString(u.fullName, ""));
        m.put("avatarUrl", Objects.toString(u.avatarUrl, ""));
        return m;
    }

    private static String notBlank(String primary, String fallback) {
        return primary != null && !primary.isBlank() ? primary.trim() : fallback;
    }
}
