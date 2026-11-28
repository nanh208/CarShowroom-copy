package com.ares.shop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "trade_offers")
public class TradeOffer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long listingId;
    @JsonIgnoreProperties({"password", "tags", "staffNote", "totpSecret"})
    @ManyToOne(fetch = FetchType.EAGER) public User buyer;
    @Column(length = 24) public String offerType = "SWAP"; // SWAP | BUY
    @Column(length = 200) public String offeredItemTitle;
    public long cashTopUp;
    @Column(length = 1000) public String message;
    @Column(length = 24) public String status = "PENDING"; // PENDING | ACCEPTED | DECLINED | CANCELLED
    public LocalDateTime createdAt = LocalDateTime.now();
}
