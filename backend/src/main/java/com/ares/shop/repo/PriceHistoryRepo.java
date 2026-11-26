package com.ares.shop.repo;

import com.ares.shop.model.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PriceHistoryRepo extends JpaRepository<PriceHistory, Long> {
    List<PriceHistory> findTop60ByProductIdOrderByRecordedAtAsc(Long productId);
}
