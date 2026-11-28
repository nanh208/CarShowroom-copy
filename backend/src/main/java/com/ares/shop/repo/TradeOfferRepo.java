package com.ares.shop.repo;

import com.ares.shop.model.TradeOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TradeOfferRepo extends JpaRepository<TradeOffer, Long> {
    List<TradeOffer> findByListingIdOrderByCreatedAtDesc(Long listingId);
    List<TradeOffer> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);
}
