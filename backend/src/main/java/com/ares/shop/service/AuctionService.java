package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.web.ApiException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AuctionService {
    private final AuctionRepo auctions; private final BidRepo bids; private final OrderService orders;
    private final AuctionProxyBidRepo proxies;
    private final NotifyService notify;
    @org.springframework.beans.factory.annotation.Autowired(required = false) private org.springframework.context.ApplicationEventPublisher events;
    public AuctionService(AuctionRepo auctions, BidRepo bids, OrderService orders, NotifyService notify, AuctionProxyBidRepo proxies) {
        this.notify = notify;
        this.auctions = auctions; this.bids = bids; this.orders = orders; this.proxies = proxies;
    }

    public static String mask(String name) {
        if (name == null || name.isBlank()) return "Ẩn danh";
        String[] parts = name.trim().split("\\s+");
        String last = parts[parts.length - 1];
        return (parts.length > 1 ? parts[0].charAt(0) + ". " : "") + last.charAt(0) + "***";
    }

    private Bid recordBid(Auction a, User user, long amount, Optional<Bid> previousTop) {
        Bid b = new Bid(); b.auction = a; b.user = user; b.amount = amount; b.bidderName = mask(user.fullName);
        a.currentPrice = amount; a.bidCount++;
        // chống "bắn tỉa": đặt giá trong 2 phút cuối -> gia hạn thêm 2 phút
        if (a.endTime != null && a.endTime.minusMinutes(2).isBefore(LocalDateTime.now())) a.endTime = a.endTime.plusMinutes(2);
        auctions.save(a);
        previousTop.filter(t -> !t.user.id.equals(user.id))
                .ifPresent(t -> {
                    notify.send(t.user, "AUCTION", "Bạn đã bị trả giá cao hơn", a.title + ": giá mới " + String.format("%,d", amount) + "đ. Đặt giá lại để giữ vị trí dẫn đầu.", "/auctions/" + a.id);
                    if (events != null) events.publishEvent(new OrderEvents.AuctionOutbid(a, t.user, amount));
                });
        return bids.save(b);
    }

    private void resolveProxies(Auction a) {
        if (a.getStatus() != Enums.AuctionStatus.LIVE) return;
        List<AuctionProxyBid> list = proxies.findByAuctionIdOrderByMaxAmountDescCreatedAtAsc(a.id);
        if (list.isEmpty()) return;
        Optional<Bid> top = bids.findFirstByAuctionIdOrderByAmountDesc(a.id);
        AuctionProxyBid p1 = list.get(0);
        long minBid = a.getNextMinBid();
        if (top.isPresent() && top.get().user.id.equals(p1.user.id)) return;
        if (p1.maxAmount < minBid) return;

        if (list.size() >= 2) {
            AuctionProxyBid p2 = list.get(1);
            if (p2.maxAmount >= minBid) {
                long target = p1.maxAmount == p2.maxAmount
                        ? p1.maxAmount
                        : Math.min(p1.maxAmount, p2.maxAmount + a.minIncrement);
                target = Math.max(minBid, target);
                if (top.isEmpty() || !top.get().user.id.equals(p2.user.id)) {
                    if (p2.maxAmount < target) {
                        Bid b2 = recordBid(a, p2.user, p2.maxAmount, top);
                        top = Optional.of(b2);
                    }
                }
                recordBid(a, p1.user, target, top);
                return;
            }
        }
        recordBid(a, p1.user, minBid, top);
    }

    @Transactional
    public synchronized Bid placeBid(Long auctionId, User user, long amount) {
        Auction a = auctions.findById(auctionId).orElseThrow(() -> ApiException.notFound("Không tìm thấy phiên đấu giá"));
        if (a.getStatus() != Enums.AuctionStatus.LIVE) throw ApiException.bad("Phiên đấu giá không diễn ra");
        if (amount < a.getNextMinBid()) throw ApiException.bad("Giá đặt tối thiểu là " + String.format("%,d", a.getNextMinBid()) + "đ");
        Optional<Bid> top = bids.findFirstByAuctionIdOrderByAmountDesc(auctionId);
        if (top.isPresent() && top.get().user.id.equals(user.id)) throw ApiException.bad("Bạn đang là người trả giá cao nhất");
        Bid saved = recordBid(a, user, amount, top);
        resolveProxies(a);
        return saved;
    }

    @Transactional
    public synchronized Map<String, Object> setProxyBid(Long auctionId, User user, long maxAmount) {
        Auction a = auctions.findById(auctionId).orElseThrow(() -> ApiException.notFound("Không tìm thấy phiên đấu giá"));
        if (a.getStatus() != Enums.AuctionStatus.LIVE) throw ApiException.bad("Phiên đấu giá không diễn ra");
        Optional<Bid> top = bids.findFirstByAuctionIdOrderByAmountDesc(auctionId);
        boolean alreadyLeading = top.isPresent() && top.get().user.id.equals(user.id);
        long minAllowed = alreadyLeading ? a.currentPrice + a.minIncrement : a.getNextMinBid();
        if (maxAmount < minAllowed) {
            throw ApiException.bad("Giá trần tự động tối thiểu là " + String.format("%,d", minAllowed) + "đ");
        }
        AuctionProxyBid pb = proxies.findByAuctionIdAndUserId(auctionId, user.id).orElseGet(() -> {
            AuctionProxyBid n = new AuctionProxyBid();
            n.auction = a; n.user = user;
            return n;
        });
        pb.maxAmount = maxAmount;
        pb.updatedAt = LocalDateTime.now();
        proxies.save(pb);
        resolveProxies(a);
        Optional<Bid> latestTop = bids.findFirstByAuctionIdOrderByAmountDesc(auctionId);
        return Map.of(
                "maxAmount", pb.maxAmount,
                "currentPrice", a.currentPrice,
                "leading", latestTop.isPresent() && latestTop.get().user.id.equals(user.id)
        );
    }

    @Transactional
    public synchronized void cancelProxyBid(Long auctionId, User user) {
        proxies.deleteByAuctionIdAndUserId(auctionId, user.id);
    }

    /** Chốt các phiên đã kết thúc: tạo đơn đặt cọc cho người thắng. */
    @Scheduled(fixedDelay = 20_000)
    @Transactional
    public void finalizeEnded() {
        for (Auction a : auctions.findByFinalizedFalseAndCancelledFalse()) {
            if (a.getStatus() != Enums.AuctionStatus.ENDED) continue;
            finalizeOne(a);
        }
    }

    @Transactional
    public Auction finalizeOne(Auction a) {
        if (a.finalized) return a;
        bids.findFirstByAuctionIdOrderByAmountDesc(a.id).ifPresent(top -> {
            a.winner = top.user;
            a.orderCode = orders.auctionOrder(top.user, a.title, top.amount,
                    "Thắng đấu giá phiên #" + a.id + ". Vui lòng đặt cọc 10% trong 48 giờ.").code;
            notify.send(top.user, "AUCTION", "Chúc mừng! Bạn đã thắng đấu giá", a.title + " — vui lòng đặt cọc 10% trong 48 giờ.", "/orders/" + a.orderCode);
            if (events != null) events.publishEvent(new OrderEvents.AuctionWon(a, top.user, a.orderCode, top.amount));
        });
        a.finalized = true;
        return auctions.save(a);
    }
}
