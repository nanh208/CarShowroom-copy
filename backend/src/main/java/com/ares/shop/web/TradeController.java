package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** Sàn giao lưu, trao đổi & ký gửi xe hiếm giữa các nhà sưu tầm. */
@RestController
public class TradeController {
    private static final Set<String> VALID_TYPES = Set.of("TRADE", "SELL", "CONSIGN");
    private static final Set<String> VALID_GRADES = Set.of("MINT_SEALED", "BOXED", "LOOSE", "CUSTOM");
    private static final Set<String> VALID_ADMIN_STATUS = Set.of("APPROVED", "REJECTED", "PENDING_REVIEW", "TRADED", "SOLD");

    private final TradeListingRepo listings;
    private final TradeOfferRepo offers;
    private final GarageItemRepo garage;
    private final NotificationRepo notifications;

    public TradeController(TradeListingRepo listings, TradeOfferRepo offers, GarageItemRepo garage, NotificationRepo notifications) {
        this.listings = listings;
        this.offers = offers;
        this.garage = garage;
        this.notifications = notifications;
    }

    @GetMapping("/api/public/trade")
    public List<Map<String, Object>> listPublic(@RequestParam(required = false) String type, @RequestParam(required = false) String q) {
        String t = type != null ? type.trim().toUpperCase() : "";
        String kw = q != null ? q.trim().toLowerCase() : "";
        return listings.findByStatusOrderByCreatedAtDesc("APPROVED").stream()
                .filter(l -> t.isEmpty() || "ALL".equals(t) || t.equalsIgnoreCase(l.listingType))
                .filter(l -> kw.isEmpty() || (Objects.toString(l.title, "") + " " + Objects.toString(l.brandName, "") + " " + Objects.toString(l.desiredTrade, "")).toLowerCase().contains(kw))
                .map(this::toPublicDto)
                .toList();
    }

    @GetMapping("/api/public/trade/{id}")
    public Map<String, Object> getPublic(@PathVariable Long id) {
        TradeListing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy tin giao lưu"));
        if ("PENDING_REVIEW".equalsIgnoreCase(l.status) || "REJECTED".equalsIgnoreCase(l.status)) {
            User me = Current.userOrNull();
            boolean isOwnerOrStaff = me != null && (me.role != Enums.Role.USER || (l.seller != null && l.seller.id.equals(me.id)));
            if (!isOwnerOrStaff) throw ApiException.notFound("Không tìm thấy tin giao lưu");
        }
        Map<String, Object> out = new LinkedHashMap<>(toPublicDto(l));
        out.put("offersCount", offers.findByListingIdOrderByCreatedAtDesc(id).size());
        return out;
    }

    @GetMapping("/api/trade/mine")
    public Map<String, Object> mine() {
        User me = Current.user();
        List<TradeListing> myList = listings.findBySellerIdOrderByCreatedAtDesc(me.id);
        List<Map<String, Object>> myListingsDto = new ArrayList<>();
        for (TradeListing l : myList) {
            Map<String, Object> m = new LinkedHashMap<>(toPublicDto(l));
            m.put("offers", offers.findByListingIdOrderByCreatedAtDesc(l.id).stream().map(this::toOfferDto).toList());
            myListingsDto.add(m);
        }
        List<Map<String, Object>> sentOffers = offers.findByBuyerIdOrderByCreatedAtDesc(me.id).stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>(toOfferDto(o));
            listings.findById(o.listingId).ifPresent(l -> {
                m.put("listingTitle", l.title);
                m.put("listingImage", l.imageUrl);
                m.put("listingStatus", l.status);
            });
            return m;
        }).toList();
        return Map.of("listings", myListingsDto, "sentOffers", sentOffers);
    }

    public record CreateTradeReq(Long garageItemId, String title, String brandName, String scale, String listingType,
                                 String conditionGrade, long askingPrice, String desiredTrade, String imageUrl, String description) {}

    @PostMapping("/api/trade")
    @Transactional
    public Map<String, Object> create(@RequestBody CreateTradeReq r) {
        User me = Current.user();
        GarageItem gi = r.garageItemId() != null ? garage.findById(r.garageItemId()).filter(x -> x.user.id.equals(me.id)).orElse(null) : null;
        String title = r.title() != null && !r.title().isBlank() ? r.title().trim() : (gi != null ? gi.title : null);
        if (title == null) throw ApiException.bad("Tên mẫu xe giao lưu là bắt buộc");

        TradeListing l = new TradeListing();
        l.seller = me;
        l.garageItemId = gi != null ? gi.id : r.garageItemId();
        l.title = title;
        l.brandName = r.brandName() != null && !r.brandName().isBlank() ? r.brandName().trim() : (gi != null ? gi.brandName : "");
        l.scale = r.scale() != null && !r.scale().isBlank() ? r.scale().trim() : (gi != null ? gi.scale : "");
        l.listingType = r.listingType() != null && VALID_TYPES.contains(r.listingType().toUpperCase()) ? r.listingType().toUpperCase() : "TRADE";
        l.conditionGrade = r.conditionGrade() != null && VALID_GRADES.contains(r.conditionGrade().toUpperCase()) ? r.conditionGrade().toUpperCase()
                : (gi != null ? gi.conditionGrade : "MINT_SEALED");
        l.askingPrice = Math.max(0, r.askingPrice());
        l.desiredTrade = Objects.toString(r.desiredTrade(), "").trim();
        l.imageUrl = r.imageUrl() != null && !r.imageUrl().isBlank() ? r.imageUrl().trim() : (gi != null ? gi.imageUrl : "/images/logo-mark.png");
        l.description = Objects.toString(r.description(), "").trim();
        boolean isStaff = me.role == Enums.Role.ADMIN || me.role == Enums.Role.STAFF;
        l.status = isStaff ? "APPROVED" : "PENDING_REVIEW";
        if (isStaff) l.verifiedGrade = "ARES Staff Verified";
        return toPublicDto(listings.save(l));
    }

    public record OfferReq(String offerType, String offeredItemTitle, long cashTopUp, String message) {}

    @PostMapping("/api/trade/{id}/offers")
    @Transactional
    public Map<String, Object> makeOffer(@PathVariable Long id, @RequestBody OfferReq r) {
        User buyer = Current.user();
        TradeListing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy tin giao lưu"));
        if (!"APPROVED".equals(l.status)) throw ApiException.bad("Tin này hiện không còn nhận đề nghị");
        if (l.seller != null && l.seller.id.equals(buyer.id)) throw ApiException.bad("Bạn không thể gửi đề nghị cho tin của chính mình");
        if ((r.offeredItemTitle() == null || r.offeredItemTitle().isBlank()) && r.cashTopUp() <= 0) {
            throw ApiException.bad("Vui lòng nhập mẫu xe muốn đổi hoặc mức giá đề nghị");
        }
        TradeOffer o = new TradeOffer();
        o.listingId = l.id;
        o.buyer = buyer;
        o.offerType = "BUY".equalsIgnoreCase(r.offerType()) ? "BUY" : "SWAP";
        o.offeredItemTitle = Objects.toString(r.offeredItemTitle(), "").trim();
        o.cashTopUp = Math.max(0, r.cashTopUp());
        o.message = Objects.toString(r.message(), "").trim();
        TradeOffer saved = offers.save(o);

        if (l.seller != null) {
            Notification n = new Notification();
            n.user = l.seller;
            n.kind = "SYSTEM";
            n.title = "Có đề nghị giao lưu mới";
            n.body = buyer.fullName + " vừa gửi đề nghị cho mẫu \"" + l.title + "\"";
            n.link = "/trade";
            notifications.save(n);
        }
        return toOfferDto(saved);
    }

    public record RespondOfferReq(String action) {}

    @PostMapping("/api/trade/offers/{offerId}/respond")
    @Transactional
    public Map<String, Object> respondOffer(@PathVariable Long offerId, @RequestBody RespondOfferReq r) {
        User me = Current.user();
        TradeOffer o = offers.findById(offerId).orElseThrow(() -> ApiException.notFound("Không tìm thấy đề nghị"));
        TradeListing l = listings.findById(o.listingId).orElseThrow(() -> ApiException.notFound("Không tìm thấy tin giao lưu"));
        if (l.seller == null || (!l.seller.id.equals(me.id) && me.role != Enums.Role.ADMIN)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Không có quyền xử lý đề nghị này");
        }
        if ("ACCEPT".equalsIgnoreCase(r.action())) {
            o.status = "ACCEPTED";
            offers.save(o);
            l.status = "TRADE".equals(l.listingType) ? "TRADED" : "SOLD";
            l.updatedAt = LocalDateTime.now();
            listings.save(l);
            for (TradeOffer other : offers.findByListingIdOrderByCreatedAtDesc(l.id)) {
                if (!other.id.equals(o.id) && "PENDING".equals(other.status)) {
                    other.status = "DECLINED";
                    offers.save(other);
                }
            }
            if (o.buyer != null) {
                Notification n = new Notification();
                n.user = o.buyer;
                n.kind = "SYSTEM";
                n.title = "Đề nghị giao lưu được chấp nhận!";
                n.body = "Chủ xe đã đồng ý đề nghị cho mẫu \"" + l.title + "\".";
                n.link = "/trade";
                notifications.save(n);
            }
        } else {
            o.status = "DECLINED";
            offers.save(o);
        }
        return toOfferDto(o);
    }

    @DeleteMapping("/api/trade/{id}")
    @Transactional
    public Map<String, Object> delete(@PathVariable Long id) {
        User me = Current.user();
        TradeListing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy tin"));
        if ((l.seller == null || !l.seller.id.equals(me.id)) && me.role != Enums.Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Không có quyền xoá tin này");
        }
        offers.deleteAll(offers.findByListingIdOrderByCreatedAtDesc(id));
        listings.delete(l);
        return Map.of("ok", true);
    }

    // ===== Admin =====
    @GetMapping("/api/admin/trade")
    public List<Map<String, Object>> adminAll() {
        return listings.findAllByOrderByCreatedAtDesc().stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>(toPublicDto(l));
            m.put("offersCount", offers.findByListingIdOrderByCreatedAtDesc(l.id).size());
            return m;
        }).toList();
    }

    public record AdminReviewReq(String status, String verifiedGrade, String adminNote) {}

    @PatchMapping("/api/admin/trade/{id}/review")
    @Transactional
    public Map<String, Object> adminReview(@PathVariable Long id, @RequestBody AdminReviewReq r) {
        TradeListing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy tin"));
        if (r.status() != null && VALID_ADMIN_STATUS.contains(r.status().toUpperCase())) {
            l.status = r.status().toUpperCase();
        }
        if (r.verifiedGrade() != null) l.verifiedGrade = r.verifiedGrade().trim();
        if (r.adminNote() != null) l.adminNote = r.adminNote().trim();
        l.updatedAt = LocalDateTime.now();
        listings.save(l);
        if (l.seller != null) {
            Notification n = new Notification();
            n.user = l.seller;
            n.kind = "SYSTEM";
            n.title = "Cập nhật kiểm định tin #" + l.id;
            n.body = "Tin \"" + l.title + "\" có trạng thái mới: " + l.status;
            n.link = "/trade";
            notifications.save(n);
        }
        return toPublicDto(l);
    }

    private Map<String, Object> toPublicDto(TradeListing l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.id);
        m.put("title", l.title);
        m.put("brandName", Objects.toString(l.brandName, ""));
        m.put("scale", Objects.toString(l.scale, ""));
        m.put("listingType", l.listingType);
        m.put("conditionGrade", l.conditionGrade);
        m.put("askingPrice", l.askingPrice);
        m.put("desiredTrade", Objects.toString(l.desiredTrade, ""));
        m.put("imageUrl", Objects.toString(l.imageUrl, "/images/logo-mark.png"));
        m.put("description", Objects.toString(l.description, ""));
        m.put("status", l.status);
        m.put("verifiedGrade", Objects.toString(l.verifiedGrade, ""));
        m.put("adminNote", Objects.toString(l.adminNote, ""));
        m.put("createdAt", l.createdAt);
        m.put("sellerId", l.seller != null ? l.seller.id : null);
        m.put("sellerName", l.seller != null ? l.seller.fullName : "Nhà sưu tầm");
        m.put("sellerTier", l.seller != null ? l.seller.tier : "Đồng");
        m.put("sellerGarageSlug", l.seller != null && Boolean.TRUE.equals(l.seller.garagePublic) ? l.seller.garageSlug : null);
        return m;
    }

    private Map<String, Object> toOfferDto(TradeOffer o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.id);
        m.put("listingId", o.listingId);
        m.put("offerType", o.offerType);
        m.put("offeredItemTitle", Objects.toString(o.offeredItemTitle, ""));
        m.put("cashTopUp", o.cashTopUp);
        m.put("message", Objects.toString(o.message, ""));
        m.put("status", o.status);
        m.put("createdAt", o.createdAt);
        m.put("buyerName", o.buyer != null ? o.buyer.fullName : "Thành viên");
        m.put("buyerId", o.buyer != null ? o.buyer.id : null);
        return m;
    }
}
