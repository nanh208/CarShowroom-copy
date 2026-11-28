package com.ares.shop.config;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:visual_v1_test;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "app.catalog.visual-v1.enabled=false"})
@Transactional
class VisualCatalogV1Test {
    @Autowired ProductRepo products;
    @Autowired BrandRepo brands;
    @Autowired SettingRepo settings;
    @Autowired LookbookRepo books;
    @Autowired AuctionRepo auctions;
    @Autowired OrderRepo orders;

    @Test void upgradeIsAdditiveAndIdempotent() throws Exception {
        long beforeProducts = products.count(), beforeOrders = orders.count();
        Product old = products.findAll().stream().filter(p -> "AR-TRAXXAS-XMAXX".equals(p.sku)).findFirst().orElseThrow();
        long id = old.id, price = old.price; int stock = old.stock;
        List<String> oldImages = new ArrayList<>(old.images);
        var upgrade = new VisualCatalogV1(products, brands, settings, books, auctions);
        upgrade.run();
        assertEquals(beforeProducts + 8, products.count());
        assertEquals(beforeOrders, orders.count());
        Product updated = products.findById(id).orElseThrow();
        assertEquals(price, updated.price); assertEquals(stock, updated.stock);
        assertTrue(updated.images.containsAll(oldImages));
        assertEquals("/images/catalog-v1/traxxas-xmaxx.jpg", updated.images.getFirst());
        assertTrue(products.findAll().stream().filter(p -> p.sku.startsWith("AR-V1-")).allMatch(p -> p.stock == 0 && p.sold == 0 && p.reviewCount == 0));
        upgrade.run();
        assertEquals(beforeProducts + 8, products.count());
        assertEquals(beforeOrders, orders.count());
        assertTrue(settings.findById("appearance").orElseThrow().v.contains("v1"));
    }
}
