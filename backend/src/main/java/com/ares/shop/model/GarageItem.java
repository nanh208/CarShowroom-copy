package com.ares.shop.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "garage_item", indexes = @Index(name = "idx_garage_user", columnList = "user_id"))
public class GarageItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    public Long productId;
    public String orderCode;

    @Column(nullable = false)
    public String title;

    public String brandName;
    public String scale;

    @Column(length = 32)
    public String conditionGrade = "MINT_SEALED";

    public String editionNumber;
    public String shelfName = "Kệ chính";
    public long purchasePrice;
    public long estimatedValue;
    public LocalDate acquiredDate;
    public String imageUrl;

    @Column(length = 1000)
    public String notes;

    public boolean forTrade = false;
    public LocalDateTime createdAt = LocalDateTime.now();
}
