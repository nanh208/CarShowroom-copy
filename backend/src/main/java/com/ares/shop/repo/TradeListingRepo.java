package com.ares.shop.repo;

import com.ares.shop.model.TradeListing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TradeListingRepo extends JpaRepository<TradeListing, Long> {
    List<TradeListing> findByStatusOrderByCreatedAtDesc(String status);
    List<TradeListing> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<TradeListing> findAllByOrderByCreatedAtDesc();
}
