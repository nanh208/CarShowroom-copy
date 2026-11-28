package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_risk_reviews")
public class OrderRiskReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long orderId;
    @Column(length = 40) public String orderCode;
    public int riskScore; // 0 - 100
    @Column(length = 16) public String riskLevel = "LOW"; // LOW | MEDIUM | HIGH
    @Column(length = 1500) public String reasons;
    @Column(length = 24) public String decision = "PENDING"; // PENDING | APPROVED | HOLD | REJECTED
    @Column(length = 120) public String reviewedBy;
    @Column(length = 1000) public String reviewNote;
    public LocalDateTime updatedAt = LocalDateTime.now();
}
