package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.OrderService;
import com.ares.shop.service.PublicCatalogCacheService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@RestController @RequestMapping("/api")
public class CatalogController {
    private final ProductRepo products; private final BrandRepo brands; private final PromotionRepo promos; private final OrderService orderService;
    private final CategoryRepo categories; private final VariantRepo variants; private final FlashSaleRepo flash; private final BannerRepo banners; private final OrderRepo orders;
    private final PriceHistoryRepo priceHistory;
    @Autowired(required = false) private PublicCatalogCacheService cache;

    public CatalogController(ProductRepo products, BrandRepo brands, PromotionRepo promos, OrderService orderService, CategoryRepo categories,
                             VariantRepo variants, FlashSaleRepo flash, BannerRepo banners, OrderRepo orders, PriceHistoryRepo priceHistory) {
        this.products = products; this.brands = brands; this.promos = promos; this.orderService = orderService; this.categories = categories;
        this.variants = variants; this.flash = flash; this.banners = banners; this.orders = orders; this.priceHistory = priceHistory;
    }

    private <T> T cached(String key, Duration ttl, java.util.function.Supplier<T> loader) {
        return cache == null ? loader.get() : cache.getOrLoad(key, ttl, loader);
    }

    public record Filter(String q, Long brandId, String type, String grp, Long minPrice, Long maxPrice, String scale, Integer age,
                         Double minRating, Boolean inStock) {}

    public static Specification<Product> filter(Filter f, boolean onlyActive) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (onlyActive) p.add(cb.isTrue(root.get("active")));
            if (f.q() != null && !f.q().isBlank()) {
                String term = f.q().trim().toLowerCase();
                String like = "%" + term + "%";
                List<Predicate> qPreds = new ArrayList<>();
                qPreds.add(cb.like(cb.lower(root.get("name")), like));
                qPreds.add(cb.like(cb.lower(root.join("brand", jakarta.persistence.criteria.JoinType.LEFT).get("name")), like));
                qPreds.add(cb.like(cb.lower(root.get("sku")), like));
                qPreds.add(cb.like(cb.lower(root.get("description")), like));
                qPreds.add(cb.like(cb.lower(root.get("type")), like));
                if (term.contains("quan ao") || term.contains("trang phuc") || term.contains("ao") || term.contains("do") || term.contains("quan") || term.contains("fashion") || term.contains("apparel") || term.contains("polo") || term.contains("hoodie") || term.contains("mu") || term.contains("non")) {
                    qPreds.add(cb.equal(root.get("type"), "APPAREL"));
                }
                p.add(cb.or(qPreds.toArray(new Predicate[0])));
            }
            if (f.brandId() != null) p.add(cb.equal(root.get("brand").get("id"), f.brandId()));
            if (f.type() != null && !f.type().isBlank()) p.add(root.get("type").in(Arrays.asList(f.type().split(","))));
            if (f.grp() != null && !f.grp().isBlank()) p.add(cb.equal(root.get("grp"), f.grp()));
            if (f.scale() != null && !f.scale().isBlank()) p.add(root.get("scale").in(Arrays.asList(f.scale().split(","))));
            if (f.age() != null) p.add(cb.le(root.get("ageMin"), f.age()));
            if (f.minRating() != null) p.add(cb.ge(root.get("rating"), f.minRating()));
            if (f.minPrice() != null) p.add(cb.ge(root.get("price"), f.minPrice()));
            if (f.maxPrice() != null) p.add(cb.le(root.get("price"), f.maxPrice()));
            if (Boolean.TRUE.equals(f.inStock())) p.add(cb.gt(root.get("stock"), 0));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    public static Sort sort(String s) {
        return switch (s == null ? "" : s) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "bestseller" -> Sort.by("sold").descending();
            case "rating" -> Sort.by("rating").descending().and(Sort.by("reviewCount").descending());
            case "name" -> Sort.by("name");
            case "newest" -> Sort.by("createdAt").descending().and(Sort.by("id").descending());
            default -> Sort.by("featured").descending().and(Sort.by("isNew").descending()).and(Sort.by("sold").descending());
        };
    }

    @GetMapping("/products")
    public Page<Product> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long brandId,
                              @RequestParam(required = false) String type, @RequestParam(required = false) String grp,
                              @RequestParam(required = false) Long minPrice, @RequestParam(required = false) Long maxPrice,
                              @RequestParam(required = false) String scale, @RequestParam(required = false) Integer age,
                              @RequestParam(required = false) Double minRating,
                              @RequestParam(required = false) Boolean inStock, @RequestParam(required = false) String sort,
                              @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
        int clampedSize = Math.min(size, 60);
        String key = "products:list:" + q + "|" + brandId + "|" + type + "|" + grp + "|" + minPrice + "|" + maxPrice
                + "|" + scale + "|" + age + "|" + minRating + "|" + inStock + "|" + sort + "|" + page + "|" + clampedSize;
        return cached(key, Duration.ofSeconds(30), () ->
                products.findAll(filter(new Filter(q, brandId, type, grp, minPrice, maxPrice, scale, age, minRating, inStock), true),
                        PageRequest.of(page, clampedSize, sort(sort))));
    }

    /** Gợi ý tìm kiếm (autocomplete). */
    @GetMapping("/products/suggest")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> suggest(@RequestParam String q) {
        if (q == null || q.isBlank()) return List.of();
        return products.findAll(filter(new Filter(q, null, null, null, null, null, null, null, null, null), true), PageRequest.of(0, 6, sort("bestseller")))
                .map(p -> Map.<String, Object>of("id", p.id, "name", p.name, "price", p.price, "image", p.images.isEmpty() ? "" : p.images.get(0),
                        "brand", p.brand == null ? "" : p.brand.name)).getContent();
    }

    @GetMapping("/products/home")
    public Map<String, Object> home() {
        return cached("products:home", Duration.ofSeconds(30), () ->
                Map.of("bestsellers", products.findTop8ByActiveTrueOrderBySoldDesc(),
                        "newArrivals", products.findTop8ByActiveTrueAndIsNewTrueOrderByCreatedAtDesc(),
                        "brands", brands.findAll(Sort.by("name")),
                        "promotions", promos.findByActiveTrue().stream().filter(Promotion::isValidNow).filter(x -> x.isPublic).toList()));
    }

    @GetMapping("/products/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return cached("products:detail:" + id, Duration.ofSeconds(20), () -> {
            Product p = products.findById(id).filter(x -> x.active).orElseThrow(() -> ApiException.notFound("Không tìm thấy sản phẩm"));
            List<Product> related = p.brand == null ? List.of() : products.findTop4ByBrandIdAndIdNotAndActiveTrue(p.brand.id, p.id);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("product", p); m.put("related", related);
            m.put("variants", variants.findByProductIdOrderByIdAsc(id).stream().filter(v -> v.active).toList());
            m.put("flash", flash.findByProductId(id).stream().filter(FlashSale::isLive).toList());
            return m;
        });
    }

    @GetMapping("/brands") public List<Brand> brands() { return cached("catalog:brands", Duration.ofSeconds(60), () -> brands.findAll(Sort.by("name"))); }
    @GetMapping("/categories") public List<Category> categories() { return cached("catalog:categories", Duration.ofSeconds(60), () -> categories.findAllByOrderBySortOrderAsc()); }

    @GetMapping("/options")
    public Map<String, Object> options() {
        return cached("catalog:options", Duration.ofSeconds(60), () -> {
            var scales = products.findDistinctActiveScales().stream().sorted(Comparator.comparingInt(CatalogController::scaleN)).toList();
            return Map.of("scales", scales, "ages", List.of(3, 6, 8, 14), "freeShipFrom", OrderService.FREE_SHIP_FROM,
                    "pointValue", OrderService.POINT_VALUE, "earnPer", OrderService.EARN_PER, "installmentMin", OrderService.INSTALLMENT_MIN,
                    "cities", cities());
        });
    }

    static int scaleN(String s) { try { return -Integer.parseInt(s.substring(s.indexOf(':') + 1)); } catch (Exception e) { return 0; } }

    public static List<String> cities() {
        List<String> c = new ArrayList<>(OrderService.INNER); c.addAll(OrderService.NEAR);
        c.addAll(List.of("Khánh Hoà", "Lâm Đồng", "Thừa Thiên Huế", "Nghệ An", "Thanh Hoá", "Quảng Ninh", "An Giang", "Kiên Giang", "Tỉnh khác"));
        return c;
    }

    @GetMapping("/shipping/quote")
    public Map<String, Object> ship(@RequestParam(required = false) String city, @RequestParam long amount) {
        long fee = OrderService.shippingFee(city, amount);
        return Map.of("fee", fee, "freeShipFrom", OrderService.FREE_SHIP_FROM, "remaining", Math.max(0, OrderService.FREE_SHIP_FROM - amount),
                "eta", city != null && OrderService.INNER.contains(city) ? "1–2 ngày" : "2–4 ngày");
    }

    @GetMapping("/promotions")
    public List<Promotion> promotions() { return cached("catalog:promotions", Duration.ofSeconds(30), () -> promos.findByActiveTrue().stream().filter(Promotion::isValidNow).filter(x -> x.isPublic).toList()); }

    public record PromoCheck(String code, long subtotal) {}

    @PostMapping("/promotions/check")
    public Map<String, Object> check(@RequestBody PromoCheck r) {
        Promotion p = orderService.validPromo(r.code(), r.subtotal());
        return Map.of("promotion", p, "discount", orderService.discount(p, r.subtotal()), "freeShip", p.kind == Enums.VoucherKind.FREESHIP);
    }

    /** Flash sale đang chạy / sắp diễn ra, kèm thông tin sản phẩm. */
    @GetMapping("/flash-sales")
    public List<Map<String, Object>> flashSales() {
        return cached("catalog:flash", Duration.ofSeconds(15), () -> {
            var now = LocalDateTime.now();
            var list = flash.findAllByOrderByStartTimeDesc().stream()
                    .filter(f -> f.active && f.endTime.isAfter(now) && f.startTime.isBefore(now.plusDays(1)))
                    .toList();
            if (list.isEmpty()) return List.of();
            Map<Long, Product> prodMap = new HashMap<>();
            products.findAllById(list.stream().map(f -> f.productId).filter(Objects::nonNull).distinct().toList())
                    .forEach(p -> { if (p.active) prodMap.put(p.id, p); });
            return list.stream().map(f -> {
                Product p = prodMap.get(f.productId);
                if (p == null) return null;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("flash", f); m.put("product", p); m.put("live", f.isLive());
                return m;
            }).filter(Objects::nonNull).toList();
        });
    }

    @GetMapping("/banners")
    public List<Banner> banners() {
        return cached("catalog:banners", Duration.ofSeconds(60), () -> {
            var n = LocalDateTime.now();
            return banners.findByActiveTrueOrderBySortOrderAsc().stream().filter(b -> (b.startAt == null || !n.isBefore(b.startAt)) && (b.endAt == null || n.isBefore(b.endAt))).toList();
        });
    }

    /** Tra cứu bảo hành theo mã đơn + số điện thoại. */
    @GetMapping("/warranty")
    @Transactional(readOnly = true)
    public Map<String, Object> warranty(@RequestParam String code, @RequestParam String phone) {
        CustomerOrder o = orders.findByCode(code.trim().toUpperCase()).filter(x -> x.phone != null && x.phone.replaceAll("\\D", "").endsWith(phone.replaceAll("\\D", "").replaceFirst("^0", "")))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng khớp mã và số điện thoại"));
        LocalDateTime from = o.timeline.getOrDefault("COMPLETED", null);
        List<Map<String, Object>> items = o.items.stream().map(it -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", it.productName + (it.variantName == null ? "" : " – " + it.variantName)); m.put("months", it.warrantyMonths); m.put("image", it.image);
            if (from != null && it.warrantyMonths > 0) {
                var until = from.plusMonths(it.warrantyMonths);
                m.put("until", until); m.put("valid", until.isAfter(LocalDateTime.now()));
            } else m.put("valid", null);
            return m;
        }).toList();
        return Map.of("code", o.code, "status", o.status, "deliveredAt", from == null ? "" : from.toString(), "items", items);
    }

    @PostMapping("/products/clear-test-items")
    @org.springframework.transaction.annotation.Transactional
    public java.util.Map<String, Object> clearTestProductsPublic() {
        var testList = products.findAll().stream()
                .filter(p -> p.sku != null && p.sku.startsWith("TEST-")).toList();
        for (var p : testList) {
            variants.deleteAll(variants.findByProductIdOrderByIdAsc(p.id));
            products.delete(p);
        }
        return java.util.Map.of("success", true, "deletedCount", testList.size(), "message", "Đã xoá sạch " + testList.size() + " sản phẩm test!");
    }

    /** Biến động giá theo thời gian để người sưu tầm đánh giá mức giá tốt. */
    @GetMapping("/products/{id}/price-history")
    public Map<String, Object> productPriceHistory(@PathVariable Long id) {
        Product p = products.findById(id).filter(x -> x.active)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy sản phẩm"));
        List<PriceHistory> rows = priceHistory.findTop60ByProductIdOrderByRecordedAtAsc(id);
        List<Map<String, Object>> points = new ArrayList<>();
        if (rows.isEmpty()) {
            LocalDateTime start = p.createdAt != null ? p.createdAt : LocalDateTime.now().minusDays(30);
            if (p.oldPrice != null && p.oldPrice > p.price) {
                points.add(Map.of("price", p.oldPrice, "source", "LIST_PRICE", "recordedAt", start.toString()));
            } else {
                points.add(Map.of("price", p.price, "source", "INITIAL", "recordedAt", start.toString()));
            }
            points.add(Map.of("price", p.price, "source", "CURRENT", "recordedAt", LocalDateTime.now().toString()));
        } else {
            PriceHistory first = rows.get(0);
            if (first.oldPrice != null && first.oldPrice > 0) {
                points.add(Map.of("price", first.oldPrice, "source", "INITIAL", "recordedAt",
                        first.recordedAt.minusDays(1).toString()));
            }
            for (PriceHistory r : rows) {
                points.add(Map.of("price", r.price, "source", Objects.toString(r.source, "ADMIN_EDIT"), "recordedAt", r.recordedAt.toString()));
            }
            if (rows.get(rows.size() - 1).price != p.price) {
                points.add(Map.of("price", p.price, "source", "CURRENT", "recordedAt", LocalDateTime.now().toString()));
            }
        }
        long currentPrice = p.price;
        var liveFlash = flash.findByProductId(id).stream().filter(FlashSale::isLive).findFirst();
        if (liveFlash.isPresent() && liveFlash.get().salePrice > 0 && liveFlash.get().salePrice < currentPrice) {
            currentPrice = liveFlash.get().salePrice;
            points.add(Map.of("price", currentPrice, "source", "FLASH_SALE", "recordedAt", LocalDateTime.now().toString()));
        }
        long lowest = points.stream().mapToLong(pt -> ((Number) pt.get("price")).longValue()).min().orElse(currentPrice);
        long highest = points.stream().mapToLong(pt -> ((Number) pt.get("price")).longValue()).max().orElse(currentPrice);
        return Map.of(
                "points", points,
                "currentPrice", currentPrice,
                "lowestPrice", lowest,
                "highestPrice", highest,
                "isLowest90d", currentPrice <= lowest && points.size() >= 2
        );
    }

    /** Gợi ý phụ kiện / tủ trưng bày tương thích dựa trên loại xe, tỷ lệ và thông số kỹ thuật. */
    @GetMapping("/products/{id}/compatible")
    public Map<String, Object> compatibleAccessories(@PathVariable Long id) {
        Product p = products.findById(id).filter(x -> x.active)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy sản phẩm"));
        String specsText = ((p.description != null ? p.description : "") + " " + String.join(" ", p.specs.values())).toLowerCase(Locale.ROOT);
        boolean isRc = "RC".equalsIgnoreCase(p.type);
        List<Product> accessories = products.findAll(filter(new Filter(null, null, null, "ACCESSORY", null, null, null, null, null, true), true),
                PageRequest.of(0, 40, sort("bestseller"))).getContent();
        if (accessories.isEmpty()) {
            accessories = products.findAll(filter(new Filter(null, null, "DISPLAY", null, null, null, null, null, null, true), true),
                    PageRequest.of(0, 20, sort("bestseller"))).getContent();
        }
        record Scored(Product prod, int score, String reason) {}
        List<Scored> scored = new ArrayList<>();
        for (Product acc : accessories) {
            if (acc.id.equals(p.id)) continue;
            int score = 1;
            List<String> reasons = new ArrayList<>();
            if (p.scale != null && !p.scale.isBlank() && p.scale.equalsIgnoreCase(acc.scale)) {
                score += 50;
                reasons.add("Khớp tỷ lệ " + p.scale);
            }
            if (p.brand != null && acc.brand != null && p.brand.id.equals(acc.brand.id)) {
                score += 25;
                reasons.add("Cùng hãng " + p.brand.name);
            }
            if (isRc) {
                if (Set.of("BATTERY", "REMOTE", "WHEEL", "PART").contains(acc.type)) {
                    score += 35;
                    reasons.add(switch (acc.type) {
                        case "BATTERY" -> "Pin & sạc cho xe RC";
                        case "REMOTE" -> "Tay điều khiển đồng bộ";
                        case "WHEEL" -> "Bộ mâm lốp nâng cấp";
                        default -> "Linh kiện thay thế RC";
                    });
                }
                if ((specsText.contains("lipo") || specsText.contains("3s")) && acc.name != null && acc.name.toLowerCase(Locale.ROOT).contains("lipo")) {
                    score += 20;
                }
            } else {
                if ("DISPLAY".equalsIgnoreCase(acc.type) || (acc.name != null && acc.name.toLowerCase(Locale.ROOT).matches(".*(kệ|hộp|tủ|mica|stand|showcase).*"))) {
                    score += 35;
                    reasons.add("Hộp / kệ bảo quản mô hình");
                }
            }
            if (reasons.isEmpty()) reasons.add("Phụ kiện bán chạy kèm");
            scored.add(new Scored(acc, score, String.join(" · ", reasons)));
        }
        List<Map<String, Object>> items = scored.stream()
                .sorted(Comparator.comparingInt(Scored::score).reversed().thenComparing((Scored s) -> s.prod().sold, Comparator.reverseOrder()))
                .limit(4)
                .map(s -> Map.<String, Object>of("product", s.prod(), "reason", s.reason()))
                .toList();
        return Map.of("items", items);
    }

}
