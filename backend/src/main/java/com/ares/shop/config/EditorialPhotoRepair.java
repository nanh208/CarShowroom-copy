package com.ares.shop.config;

import com.ares.shop.model.AppSetting;
import com.ares.shop.repo.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Correct mismatched seed photographs by SKU and exact auction title, once. */
@Component @Order(84)
@ConditionalOnProperty(name="app.catalog.editorial-media.enabled", havingValue="true", matchIfMissing=true)
public class EditorialPhotoRepair implements CommandLineRunner {
    public static final String MARKER="catalog.editorial-media.20261119";
    private final ProductRepo products;
    private final AuctionRepo auctions;
    private final SettingRepo settings;
    private final ObjectMapper json=new ObjectMapper();
    public EditorialPhotoRepair(ProductRepo products,AuctionRepo auctions,SettingRepo settings) {
        this.products=products;this.auctions=auctions;this.settings=settings;
    }
    private List<String> photographs(com.fasterxml.jackson.databind.JsonNode row,List<String> previous) {
        List<String> next=new ArrayList<>();row.path("images").forEach(image->next.add(image.asText()));
        previous.stream().filter(image->image.startsWith("/uploads/")&&!next.contains(image)).forEach(next::add);
        return next;
    }
    private void backup(String key,List<String> images)throws Exception {
        AppSetting before=new AppSetting();before.k=MARKER+".before."+key;before.v=json.writeValueAsString(images);settings.save(before);
    }
    @Override @Transactional public void run(String...args)throws Exception {
        if(settings.existsById(MARKER))return;
        com.fasterxml.jackson.databind.JsonNode manifest;
        try(var in=new ClassPathResource("catalog/editorial-media.json").getInputStream()){manifest=json.readTree(in);}
        var bySku=new HashMap<String,com.ares.shop.model.Product>();products.findAll().forEach(p->bySku.put(p.sku,p));
        for(var row:manifest.path("products")) {
            var product=bySku.get(row.path("sku").asText());if(product==null)continue;
            backup("product."+product.id,product.images);product.images=photographs(row,product.images);products.save(product);
        }
        var byTitle=new HashMap<String,com.ares.shop.model.Auction>();auctions.findAll().forEach(a->byTitle.put(a.title,a));
        for(var row:manifest.path("auctions")) {
            var auction=byTitle.get(row.path("title").asText());if(auction==null)continue;
            backup("auction."+auction.id,auction.images);auction.images=photographs(row,auction.images);auctions.save(auction);
        }
        var marker=new AppSetting();marker.k=MARKER;marker.v="applied";settings.save(marker);
    }
}
