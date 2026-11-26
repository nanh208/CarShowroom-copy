package com.ares.shop.repo;

import com.ares.shop.model.GiftCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GiftCardRepo extends JpaRepository<GiftCard, Long> {
    Optional<GiftCard> findByCodeIgnoreCase(String c);
    Optional<GiftCard> findByPaymentRef(String paymentRef);
    List<GiftCard> findByBuyerUserIdOrRedeemedByUserId(Long a, Long b);
}
