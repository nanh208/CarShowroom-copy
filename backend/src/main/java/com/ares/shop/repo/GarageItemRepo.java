package com.ares.shop.repo;

import com.ares.shop.model.GarageItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GarageItemRepo extends JpaRepository<GarageItem, Long> {
    List<GarageItem> findByUserIdOrderByCreatedAtDesc(Long userId);
    boolean existsByUserIdAndOrderCodeAndProductId(Long userId, String orderCode, Long productId);
    boolean existsByUserIdAndProductId(Long userId, Long productId);
}
