package com.ares.shop.repo;

import com.ares.shop.model.OrderRiskReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRiskReviewRepo extends JpaRepository<OrderRiskReview, Long> {
    Optional<OrderRiskReview> findByOrderId(Long orderId);
    List<OrderRiskReview> findAllByOrderByRiskScoreDescUpdatedAtDesc();
}
