package com.ares.shop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "trade_listings")
public class TradeListing {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @JsonIgnoreProperties({"password", "tags", "staffNote", "totpSecret"})
    @ManyToOne(fetch = FetchType.EAGER) public User seller;
    public Long garageItemId;
    @Column(nullable = false, length = 200) public String title;
    @Column(length = 100) public String brandName;
    @Column(length = 32) public String scale;
    @Column(length = 24) public String listingType = "TRADE"; // TRADE | SELL | CONSIGN
    @Column(length = 32) public String conditionGrade = "MINT_SEALED"; // MINT_SEALED | BOXED | LOOSE | CUSTOM
    public long askingPrice;
    @Column(length = 500) public String desiredTrade;
    @Column(length = 500) public String imageUrl;
    @Column(length = 2000) public String description;
    @Column(length = 32) public String status = "PENDING_REVIEW"; // PENDING_REVIEW | APPROVED | TRADED | SOLD | REJECTED
    @Column(length = 120) public String verifiedGrade;
    @Column(length = 1000) public String adminNote;
    public LocalDateTime createdAt = LocalDateTime.now();
    public LocalDateTime updatedAt = LocalDateTime.now();
}
