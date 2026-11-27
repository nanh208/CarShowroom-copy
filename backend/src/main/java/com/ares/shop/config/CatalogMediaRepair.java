package com.ares.shop.config;

import com.ares.shop.model.AppSetting;
import com.ares.shop.repo.ProductRepo;
import com.ares.shop.repo.SettingRepo;
import com.ares.shop.repo.VariantRepo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Repair only catalog media, retaining an audit copy and all business fields. */
@Component
@Order(81)
@ConditionalOnProperty(name = "app.catalog.media-repair.enabled", havingValue = "true", matchIfMissing = true)
public class CatalogMediaRepair implements CommandLineRunner {
    public static final String MARKER = "catalog.media-repair.20261119c";
    private final ProductRepo products;
    private final VariantRepo variants;
    private final SettingRepo settings;
    private final ObjectMapper json = new ObjectMapper();

    public CatalogMediaRepair(ProductRepo products, VariantRepo variants, SettingRepo settings) {
        this.products = products; this.variants = variants; this.settings = settings;
    }

    @Override @Transactional
    public void run(String... args) throws Exception {
        if (settings.existsById(MARKER)) return;
        JsonNode manifest;
        try (var in = new ClassPathResource("catalog/media-repair.json").getInputStream()) { manifest = json.readTree(in); }
        var bySku = new HashMap<String, com.ares.shop.model.Product>();
        products.findAll().forEach(p -> bySku.put(p.sku, p));
        for (var row : manifest.path("products")) {
            var product = bySku.get(row.path("sku").asText());
            if (product == null) continue;
            var choices = variants.findByProductIdOrderByIdAsc(product.id);
            var before = new LinkedHashMap<String, Object>();
            before.put("images", new ArrayList<>(product.images));
            before.put("variants", choices.stream().map(v -> Map.of("id", v.id, "image", Objects.toString(v.image, ""))).toList());
            var backup = new AppSetting(); backup.k = MARKER + ".before." + product.sku; backup.v = json.writeValueAsString(before); settings.save(backup);
            // Keep manually uploaded photos; remove the old unrelated seed photographs.
            List<String> photographs = new ArrayList<>();
            row.path("images").forEach(image -> photographs.add(image.asText()));
            product.images.stream().filter(image -> image.startsWith("/uploads/")).filter(image -> !photographs.contains(image)).forEach(photographs::add);
            product.images = photographs;
            products.save(product);
            for (var choice : choices) {
                JsonNode image = row.path("variants").get(choice.name);
                if (image != null && (choice.image == null || !choice.image.startsWith("/uploads/"))) {
                    choice.image = image.asText(); variants.save(choice);
                }
            }
        }
        var marker = new AppSetting(); marker.k = MARKER; marker.v = "applied"; settings.save(marker);
    }
}

