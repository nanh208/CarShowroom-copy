package com.ares.shop.config;

import com.ares.shop.repo.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:editorial_photo_test;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","app.catalog.visual-v1.enabled=false","app.catalog.media-repair.enabled=false","app.catalog.editorial-media.enabled=false"})
@Transactional
class EditorialPhotoRepairTest {
    @Autowired ProductRepo products;
    @Autowired AuctionRepo auctions;
    @Autowired SettingRepo settings;
    @Autowired BidRepo bids;
    @Autowired OrderRepo orders;
    @Test void fixesWrongSubjectsWithoutChangingBidsPricesOrOrders()throws Exception {
        long bidCount=bids.count(),orderCount=orders.count(),productCount=products.count();
        var states=new HashMap<Long,List<Object>>();
        auctions.findAll().forEach(a->states.put(a.id,List.of(a.currentPrice,a.bidCount,a.startTime,a.endTime)));
        var repair=new EditorialPhotoRepair(products,auctions,settings);repair.run();
        var camaro=auctions.findAll().stream().filter(a->a.title.contains("Camaro")).findFirst().orElseThrow();
        assertEquals("/images/catalog-v1/auction-camaro.jpg",camaro.images.getFirst());
        var lego=auctions.findAll().stream().filter(a->a.title.contains("8880")).findFirst().orElseThrow();
        assertEquals("/images/catalog-v1/auction-lego-8880.jpg",lego.images.getFirst());
        auctions.findAll().forEach(a->assertEquals(states.get(a.id),List.of(a.currentPrice,a.bidCount,a.startTime,a.endTime)));
        assertEquals(bidCount,bids.count());assertEquals(orderCount,orders.count());assertEquals(productCount,products.count());
        camaro.images.set(0,"/uploads/custom-camaro.jpg");auctions.save(camaro);repair.run();
        assertEquals("/uploads/custom-camaro.jpg",auctions.findById(camaro.id).orElseThrow().images.getFirst());
    }
}
