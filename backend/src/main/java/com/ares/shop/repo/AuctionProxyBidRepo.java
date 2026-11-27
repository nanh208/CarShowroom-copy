package com.ares.shop.repo;

import com.ares.shop.model.AuctionProxyBid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuctionProxyBidRepo extends JpaRepository<AuctionProxyBid, Long> {
    Optional<AuctionProxyBid> findByAuctionIdAndUserId(Long auctionId, Long userId);
    List<AuctionProxyBid> findByAuctionIdOrderByMaxAmountDescCreatedAtAsc(Long auctionId);
    void deleteByAuctionIdAndUserId(Long auctionId, Long userId);
}
