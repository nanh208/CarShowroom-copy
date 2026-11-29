package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** Phân tích dự báo nhập hàng (Demand Forecasting) & Phòng chống rủi ro COD/Boom hàng. */
@RestController
public class IntelligenceController {
    private static final Set<String> VALID_DECISIONS = Set.of("APPROVED", "HOLD", "REJECTED", "PENDING");

    private final ProductRepo products;
    private final OrderRepo orders;
    private final OrderRiskReviewRepo riskReviews;
    private final OrderNoteRepo orderNotes;

    public IntelligenceController(ProductRepo products, OrderRepo orders, OrderRiskReviewRepo riskReviews, OrderNoteRepo orderNotes) {
        this.products = products;
        this.orders = orders;
        this.riskReviews = riskReviews;
        this.orderNotes = orderNotes;
    }

    @GetMapping("/api/admin/intelligence/forecast")
    @Transactional(readOnly = true)
    public Map<String, Object> demandForecast() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
        Map<Long, Integer> sold30Map = new HashMap<>();
        for (CustomerOrder o : orders.findRecentActiveOrders(Enums.OrderStatus.CANCELLED, cutoff)) {
            for (OrderItem it : o.items) {
                if (it.productId != null) sold30Map.merge(it.productId, it.quantity, Integer::sum);
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        int criticalCount = 0;
        int lowCount = 0;
        long totalReorderCost = 0;

        for (Product p : products.findAll()) {
            if (!p.active) continue;
            int sold30 = sold30Map.getOrDefault(p.id, Math.max(1, p.sold / 3));
            double dailyVelocity = Math.max(0.15, sold30 / 30.0);
            int daysOfCover = (int) Math.floor(p.stock / dailyVelocity);
            int safetyStock = Math.max(3, (int) Math.ceil(dailyVelocity * 7));
            int targetStock = (int) Math.ceil(dailyVelocity * 21) + safetyStock;
            int reorderQty = Math.max(0, targetStock - p.stock);
            String urgency = p.stock <= 2 || daysOfCover <= 5 ? "CRITICAL"
                    : (daysOfCover <= 14 || reorderQty > 0 ? "LOW" : (daysOfCover >= 60 ? "OVERSTOCK" : "HEALTHY"));
            if ("CRITICAL".equals(urgency)) criticalCount++;
            if ("LOW".equals(urgency)) lowCount++;
            long estCost = Math.round(reorderQty * p.price * 0.68);
            totalReorderCost += estCost;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("productId", p.id);
            r.put("name", p.name);
            r.put("sku", Objects.toString(p.sku, "-"));
            r.put("type", p.type);
            r.put("stock", p.stock);
            r.put("sold30d", sold30);
            r.put("dailyVelocity", Math.round(dailyVelocity * 100.0) / 100.0);
            r.put("daysOfCover", daysOfCover);
            r.put("safetyStock", safetyStock);
            r.put("recommendedReorderQty", reorderQty);
            r.put("estimatedImportCost", estCost);
            r.put("urgency", urgency);
            r.put("image", !p.images.isEmpty() ? p.images.get(0) : "/images/logo-mark.png");
            rows.add(r);
        }

        rows.sort(Comparator.<Map<String, Object>, Integer>comparing(x -> switch ((String) x.get("urgency")) {
            case "CRITICAL" -> 0;
            case "LOW" -> 1;
            case "HEALTHY" -> 2;
            default -> 3;
        }).thenComparingInt(x -> ((Number) x.get("daysOfCover")).intValue()));

        return Map.of(
                "summary", Map.of("totalSkus", rows.size(), "criticalSkus", criticalCount, "lowSkus", lowCount, "estimatedReorderBudget", totalReorderCost),
                "items", rows
        );
    }

    @GetMapping("/api/admin/intelligence/fraud")
    @Transactional
    public Map<String, Object> fraudRiskQueue() {
        Map<String, Long> cancelByPhone = new HashMap<>();
        Map<String, Long> recentByPhone = new HashMap<>();
        LocalDateTime dayAgo = LocalDateTime.now().minusHours(24);
        for (Object[] row : orders.findPhoneOrderSignals()) {
            String ph = row[0] == null ? "" : row[0].toString().trim();
            if (ph.isEmpty()) continue;
            Enums.OrderStatus st = (Enums.OrderStatus) row[1];
            LocalDateTime created = (LocalDateTime) row[2];
            if (st == Enums.OrderStatus.CANCELLED) cancelByPhone.merge(ph, 1L, Long::sum);
            if (created != null && created.isAfter(dayAgo)) recentByPhone.merge(ph, 1L, Long::sum);
        }

        List<CustomerOrder> recentOrders = orders.findRecentOrders(PageRequest.of(0, 80));
        List<Long> orderIds = recentOrders.stream().map(o -> o.id).toList();
        Map<Long, OrderRiskReview> existingMap = new HashMap<>();
        if (!orderIds.isEmpty()) {
            riskReviews.findAllByOrderIdIn(orderIds).forEach(r -> existingMap.put(r.orderId, r));
        }

        List<Map<String, Object>> queue = new ArrayList<>();
        List<OrderRiskReview> toSave = new ArrayList<>();
        int highCount = 0, medCount = 0, holdCount = 0;

        for (CustomerOrder o : recentOrders) {
            int score = 0;
            List<String> reasons = new ArrayList<>();
            String ph = Objects.toString(o.phone, "").trim();

            if (o.paymentMethod == Enums.PaymentMethod.COD && o.total >= 10_000_000L) {
                score += 40;
                reasons.add("Đơn COD giá trị rất cao (≥ 10tr)");
            } else if (o.paymentMethod == Enums.PaymentMethod.COD && o.total >= 5_000_000L) {
                score += 25;
                reasons.add("Đơn COD giá trị cao (≥ 5tr)");
            }
            if (Boolean.TRUE.equals(o.guest) && o.total >= 2_000_000L) {
                score += 18;
                reasons.add("Khách vãng lai không đăng nhập đặt đơn lớn");
            }
            long cancels = cancelByPhone.getOrDefault(ph, 0L);
            if (cancels > 0) {
                score += (int) Math.min(40, cancels * 20);
                reasons.add("SĐT từng huỷ " + cancels + " đơn trước đó");
            }
            if (recentByPhone.getOrDefault(ph, 0L) >= 3) {
                score += 20;
                reasons.add("Đặt nhiều đơn liên tiếp trong 24h (" + recentByPhone.get(ph) + " đơn)");
            }
            if (o.shippingAddress == null || o.shippingAddress.trim().length() < 12) {
                score += 15;
                reasons.add("Địa chỉ nhận hàng ngắn / thiếu chi tiết");
            }
            if (o.paymentStatus == Enums.PaymentStatus.PAID) {
                score = Math.max(0, score - 30);
                if (reasons.isEmpty()) reasons.add("Đã thanh toán trước online");
            }
            if (reasons.isEmpty()) reasons.add("Không phát hiện dấu hiệu bất thường");
            final int finalScore = Math.min(100, score);
            String level = finalScore >= 55 ? "HIGH" : (finalScore >= 25 ? "MEDIUM" : "LOW");
            String joinedReasons = String.join("; ", reasons);

            OrderRiskReview rev = existingMap.get(o.id);
            boolean isNew = rev == null;
            if (isNew) {
                rev = new OrderRiskReview();
                rev.orderId = o.id;
                rev.orderCode = o.code;
                rev.decision = finalScore >= 55 ? "PENDING" : "APPROVED";
            }
            boolean changed = isNew
                    || !Objects.equals(rev.orderCode, o.code)
                    || rev.riskScore != finalScore
                    || !Objects.equals(rev.riskLevel, level)
                    || !Objects.equals(rev.reasons, joinedReasons);
            if (changed) {
                rev.orderCode = o.code;
                rev.riskScore = finalScore;
                rev.riskLevel = level;
                rev.reasons = joinedReasons;
                rev.updatedAt = LocalDateTime.now();
                toSave.add(rev);
            }

            if ("HIGH".equals(level)) highCount++;
            if ("MEDIUM".equals(level)) medCount++;
            if ("HOLD".equals(rev.decision)) holdCount++;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("orderId", o.id);
            m.put("orderCode", o.code);
            m.put("buyerName", Objects.toString(o.buyerName, ""));
            m.put("phone", ph);
            m.put("total", o.total);
            m.put("paymentMethod", o.paymentMethod != null ? o.paymentMethod.name() : "");
            m.put("paymentStatus", o.paymentStatus != null ? o.paymentStatus.name() : "");
            m.put("orderStatus", o.status != null ? o.status.name() : "");
            m.put("riskScore", rev.riskScore);
            m.put("riskLevel", rev.riskLevel);
            m.put("reasons", reasons);
            m.put("decision", rev.decision);
            m.put("reviewedBy", Objects.toString(rev.reviewedBy, ""));
            m.put("reviewNote", Objects.toString(rev.reviewNote, ""));
            m.put("createdAt", o.createdAt);
            queue.add(m);
        }

        if (!toSave.isEmpty()) riskReviews.saveAll(toSave);
        queue.sort(Comparator.comparingInt((Map<String, Object> x) -> ((Number) x.get("riskScore")).intValue()).reversed());
        return Map.of(
                "summary", Map.of("scanned", queue.size(), "highRisk", highCount, "mediumRisk", medCount, "onHold", holdCount),
                "items", queue
        );
    }

    public record FraudDecisionReq(String decision, String reviewNote) {}

    @PatchMapping("/api/admin/intelligence/fraud/{orderId}")
    @Transactional
    public OrderRiskReview decideFraud(@PathVariable Long orderId, @RequestBody FraudDecisionReq r) {
        CustomerOrder o = orders.findById(orderId).orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng"));
        String dec = r.decision() != null && VALID_DECISIONS.contains(r.decision().toUpperCase()) ? r.decision().toUpperCase() : "APPROVED";

        OrderRiskReview rev = riskReviews.findByOrderId(orderId).orElseGet(() -> {
            OrderRiskReview nr = new OrderRiskReview();
            nr.orderId = o.id;
            nr.orderCode = o.code;
            return nr;
        });
        rev.decision = dec;
        rev.reviewedBy = Current.user().fullName;
        rev.reviewNote = Objects.toString(r.reviewNote(), "").trim();
        rev.updatedAt = LocalDateTime.now();

        OrderNote note = new OrderNote();
        note.orderId = o.id;
        note.author = Current.user().fullName;
        note.text = "[Risk Guard -> " + dec + "] " + (rev.reviewNote.isBlank() ? "Đã rà soát rủi ro đơn hàng." : rev.reviewNote);
        orderNotes.save(note);

        return riskReviews.save(rev);
    }
}
