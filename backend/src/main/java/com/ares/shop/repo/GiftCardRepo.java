package com.ares.shop.repo;

import com.ares.shop.model.GiftCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GiftCardRepo extends JpaRepository<GiftCard, Long> {
    Optional<GiftCard> findByCodeIgnoreCase(String c);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GiftCard g where lower(g.code) = lower(:code)")
    Optional<GiftCard> findByCodeForUpdate(@Param("code") String code);
    Optional<GiftCard> findByPaymentRef(String paymentRef);
    List<GiftCard> findByBuyerUserIdOrRedeemedByUserId(Long a, Long b);
}
