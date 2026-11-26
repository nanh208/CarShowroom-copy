package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "price_history", indexes = @Index(name = "idx_price_history_prod", columnList = "productId,recordedAt"))
public class PriceHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public Long productId;

    public long price;
    public Long oldPrice;

    @Column(length = 32)
    public String source = "ADMIN_EDIT";

    public LocalDateTime recordedAt = LocalDateTime.now();
}
