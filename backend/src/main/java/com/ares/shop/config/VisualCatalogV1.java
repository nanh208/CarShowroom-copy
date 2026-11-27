package com.ares.shop.config;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Additive, once-only visual catalog upgrade. Does not recreate or copy business tables. */
@Component
@Order(80)
@ConditionalOnProperty(name = "app.catalog.visual-v1.enabled", havingValue = "true", matchIfMissing = true)
public class VisualCatalogV1 implements CommandLineRunner {
    public static final String MARKER = "catalog.visual-v1.20261119b";
    private final ProductRepo products;
    private final BrandRepo brands;
    private final SettingRepo settings;
    private final LookbookRepo books;
    private final AuctionRepo auctions;
    private final ObjectMapper json = new ObjectMapper();

    public VisualCatalogV1(ProductRepo products, BrandRepo brands, SettingRepo settings, LookbookRepo books, AuctionRepo auctions) {
        this.products = products; this.brands = brands; this.settings = settings; this.books = books; this.auctions = auctions;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (settings.existsById(MARKER)) return;
        JsonNode manifest;
        try (var input = new ClassPathResource("catalog/visual-v1.json").getInputStream()) { manifest = json.readTree(input); }
        Map<String, Product> bySku = new HashMap<>();
        products.findAll().forEach(p -> { if (p.sku != null) bySku.put(p.sku.toUpperCase(Locale.ROOT), p); });
        Map<String, List<String>> previous = new LinkedHashMap<>();
        Map<String, String> replacements = new LinkedHashMap<>();
        int updated = 0, created = 0;

        for (JsonNode row : manifest.path("existing")) {
            Product p = bySku.get(row.path("sku").asText());
            if (p == null) continue;
            String image = row.path("image").asText();
            previous.put(p.sku, new ArrayList<>(p.images));
            if (!p.images.isEmpty()) replacements.put(p.images.getFirst(), image);
            List<String> images = new ArrayList<>(); images.add(image);
            for (String old : p.images) if (!images.contains(old)) images.add(old);
            p.images = images; products.save(p); updated++;
        }
        for (JsonNode row : manifest.path("newProducts")) {
            String sku = row.path("sku").asText();
            if (bySku.containsKey(sku)) continue;
            String brandName = row.path("brand").asText();
            Brand brand = brands.findByName(brandName).orElseGet(() -> {
                Brand b = new Brand(); b.name = brandName; b.country = "";
                b.description = "Bộ sưu tập ARES tuyển chọn"; return brands.save(b);
            });
            Product p = new Product(); p.sku = sku; p.name = row.path("name").asText(); p.brand = brand;
            p.type = row.path("type").asText(); p.grp = "TOY"; p.scale = row.path("scale").asText();
            p.price = row.path("price").asLong(); p.stock = 0; p.ageMin = 14;
            p.material = "RC".equals(p.type) ? "Khung composite, vỏ mô hình" : "Mô hình sưu tầm";
            p.baseColor = "#7b1124"; p.isNew = true; p.featured = true; p.active = true;
            p.description = "Mẫu mới trong bộ sưu tập ARES. Vui lòng liên hệ để xác nhận phiên bản, thông số, giá bán và lịch về hàng.";
            p.images.add(row.path("image").asText());
            p.specs.put("Tỷ lệ", p.scale); p.specs.put("Mã SKU", sku); p.specs.put("Tình trạng", "Chờ nhập kho");
            products.save(p); bySku.put(sku, p); created++;
        }
        // Keep collection and auction covers consistent with an existing product photo.
        for (Lookbook book : books.findAll()) {
            String replacement = replacements.get(book.cover);
            if (replacement != null) { book.cover = replacement; books.save(book); }
        }
        for (Auction auction : auctions.findAll()) {
            if (auction.images.isEmpty()) continue;
            String image = replacements.get(auction.images.getFirst());
            if (image != null && !auction.images.contains(image)) {
                List<String> images = new ArrayList<>(); images.add(image); images.addAll(auction.images);
                auction.images = images; auctions.save(auction);
            }
        }
        AppSetting appearance = settings.findById("appearance").orElseGet(() -> { AppSetting s = new AppSetting(); s.k = "appearance"; s.v = "{}"; return s; });
        Map<String, Object> values = json.readValue(appearance.v, Map.class);
        values.put("theme", "v1"); appearance.v = json.writeValueAsString(values); settings.save(appearance);
        save(MARKER + ".previous-images", json.writeValueAsString(previous));
        save(MARKER, json.writeValueAsString(Map.of("updated", updated, "created", created, "version", manifest.path("version").asText())));
    }

    private void save(String key, String value) { AppSetting s = new AppSetting(); s.k = key; s.v = value; settings.save(s); }
}
