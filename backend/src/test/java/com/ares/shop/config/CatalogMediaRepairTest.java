package com.ares.shop.config;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:media_repair_test;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "app.catalog.visual-v1.enabled=false", "app.catalog.media-repair.enabled=false"})
@Transactional
class CatalogMediaRepairTest {
    @Autowired ProductRepo products;
    @Autowired VariantRepo variants;
    @Autowired SettingRepo settings;
    @Autowired OrderRepo orders;
    @Autowired DataSeeder seeder;

    @Test void colorPhotosChangeWithoutChangingCommerceDataOrUploadedPhotos() throws Exception {
        var product = products.findAll().stream().filter(p -> "AR-MAISTO-AVENTADOR".equals(p.sku)).findFirst().orElseThrow();
        product.images.add("/uploads/my-own-aventador.jpg"); products.save(product);
        long productCount = products.count(), orderCount = orders.count(), price = product.price, id = product.id;
        int stock = product.stock;
        var before = new HashMap<Long, List<Long>>();
        variants.findByProductIdOrderByIdAsc(id).forEach(v -> before.put(v.id, List.of(v.price, (long)v.stock)));
        var repair = new CatalogMediaRepair(products, variants, settings);
        repair.run();
        var photos = variants.findByProductIdOrderByIdAsc(id);
        assertEquals(3, photos.stream().map(v -> v.image).distinct().count());
        assertTrue(photos.stream().allMatch(v -> v.image != null && v.image.startsWith("/images/catalog-v1/")));
        assertTrue(product.images.contains("/uploads/my-own-aventador.jpg"));
        assertTrue(product.images.stream().noneMatch(image -> image.startsWith("/images/toys/")));
        assertEquals(price, product.price); assertEquals(stock, product.stock);
        photos.forEach(v -> assertEquals(before.get(v.id), List.of(v.price, (long)v.stock)));
        assertEquals(productCount, products.count()); assertEquals(orderCount, orders.count());
        assertTrue(settings.existsById(CatalogMediaRepair.MARKER + ".before." + product.sku));
        var repairedImages = new ArrayList<>(product.images);
        seeder.run();
        assertEquals(repairedImages, product.images, "Restart seeding must preserve repaired photographs");
        assertEquals(price, product.price); assertEquals(stock, product.stock);
        assertEquals(orderCount, orders.count());
        photos.getFirst().image = "/uploads/custom-purple.jpg"; variants.save(photos.getFirst());
        repair.run();
        assertEquals("/uploads/custom-purple.jpg", variants.findById(photos.getFirst().id).orElseThrow().image);
        assertEquals(orderCount, orders.count());
    }
}
