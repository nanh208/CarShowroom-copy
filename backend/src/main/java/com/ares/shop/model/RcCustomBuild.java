package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rc_custom_builds")
public class RcCustomBuild {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 32) public String shareCode;
    public Long userId;
    @Column(length = 120) public String authorName;
    @Column(nullable = false, length = 180) public String title;
    public Long chassisProductId;
    public Long batteryProductId;
    public Long remoteProductId;
    public Long wheelProductId;
    public Long partProductId;
    public long totalPrice;
    public long bundleDiscount;
    public int estimatedTopSpeedKmh;
    @Column(length = 40) public String powerRating;
    @Column(length = 1000) public String compatibilitySummary;
    public boolean isPublic = true;
    public int likesCount;
    public LocalDateTime createdAt = LocalDateTime.now();
}
