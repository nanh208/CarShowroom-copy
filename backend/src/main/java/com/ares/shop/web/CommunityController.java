package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** Trung tâm Nhiệm vụ, Huy hiệu, Bảng Xếp Hạng Nhà Sưu Tầm & Giới thiệu bạn bè. */
@RestController
public class CommunityController {
    private static final List<Map<String, Object>> TIER_BENEFITS = List.of(
            Map.of("tier", "Đồng", "minPoints", 0, "discount", "0%", "perk", "Tích điểm mỗi đơn 1:10.000đ, tham gia vòng quay hằng ngày"),
            Map.of("tier", "Bạc", "minPoints", 500, "discount", "3%", "perk", "Ưu tiên giữ suất Pre-order + 3% điểm thưởng tăng thêm"),
            Map.of("tier", "Vàng", "minPoints", 2000, "discount", "5%", "perk", "Freeship mọi đơn phụ kiện + Quà sinh nhật trị giá 200K"),
            Map.of("tier", "Kim Cương", "minPoints", 5000, "discount", "8%", "perk", "Đặc quyền Đấu giá VIP + Thẻ thành viên kim loại ARES")
    );

    private final UserRepo users;
    private final OrderRepo orders;
    private final GarageItemRepo garage;
    private final ReviewRepo reviews;
    private final RcCustomBuildRepo rcBuilds;
    private final TradeListingRepo trades;
    private final MissionClaimRepo claims;
    private final PointRepo pointTxs;
    private final ReferralRepo referrals;

    public CommunityController(UserRepo users, OrderRepo orders, GarageItemRepo garage, ReviewRepo reviews,
                               RcCustomBuildRepo rcBuilds, TradeListingRepo trades, MissionClaimRepo claims,
                               PointRepo pointTxs, ReferralRepo referrals) {
        this.users = users;
        this.orders = orders;
        this.garage = garage;
        this.reviews = reviews;
        this.rcBuilds = rcBuilds;
        this.trades = trades;
        this.claims = claims;
        this.pointTxs = pointTxs;
        this.referrals = referrals;
    }

    @GetMapping("/api/public/community/leaderboard")
    public List<Map<String, Object>> leaderboard() {
        List<GarageItem> allGarage = garage.findAll();
        List<CustomerOrder> allOrders = orders.findAll();
        List<MissionClaim> allClaims = claims.findAll();

        Map<Long, Long> gCounts = new HashMap<>();
        for (GarageItem gi : allGarage) if (gi.user != null) gCounts.merge(gi.user.id, 1L, Long::sum);
        Map<Long, Long> oCounts = new HashMap<>();
        for (CustomerOrder o : allOrders) {
            if (o.user != null && o.status != Enums.OrderStatus.CANCELLED) oCounts.merge(o.user.id, 1L, Long::sum);
        }
        Map<Long, Long> mCounts = new HashMap<>();
        for (MissionClaim mc : allClaims) mCounts.merge(mc.userId, 1L, Long::sum);

        return users.findAll().stream()
                .filter(u -> !u.locked && u.role == Enums.Role.USER)
                .map(u -> {
                    long g = gCounts.getOrDefault(u.id, 0L);
                    long oc = oCounts.getOrDefault(u.id, 0L);
                    long mc = mCounts.getOrDefault(u.id, 0L);
                    long score = u.points + g * 80 + oc * 150 + mc * 50;
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("userId", u.id);
                    m.put("fullName", Objects.toString(u.fullName, "Nhà sưu tầm"));
                    m.put("avatarUrl", Objects.toString(u.avatarUrl, ""));
                    m.put("tier", Objects.toString(u.tier, "Đồng"));
                    m.put("points", u.points);
                    m.put("garageCount", g);
                    m.put("ordersCount", oc);
                    m.put("badgesCount", mc);
                    m.put("collectorScore", score);
                    m.put("garageSlug", Boolean.TRUE.equals(u.garagePublic) ? u.garageSlug : null);
                    return m;
                })
                .sorted(Comparator.comparingLong((Map<String, Object> x) -> ((Number) x.get("collectorScore")).longValue()).reversed())
                .limit(15)
                .toList();
    }

    @GetMapping("/api/community/hub")
    @Transactional
    public Map<String, Object> myHub() {
        User me = Current.user();
        List<Map<String, Object>> missions = computeMissions(me);

        Referral ref = referrals.findByOwnerUserId(me.id).orElseGet(() -> {
            Referral r = new Referral();
            r.ownerUserId = me.id;
            r.code = "ARES-U" + me.id + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
            r.uses = 0;
            r.rewardPoints = 50;
            return referrals.save(r);
        });
        long invitedCount = users.findAll().stream().filter(u -> Objects.equals(u.referredBy, me.id)).count();
        int totalUses = Math.max(ref.uses, (int) invitedCount);

        Map<String, Object> refInfo = new LinkedHashMap<>();
        refInfo.put("code", ref.code);
        refInfo.put("usesCount", totalUses);
        refInfo.put("rewardedPoints", totalUses * ref.rewardPoints);
        refInfo.put("storeCredit", Optional.ofNullable(me.storeCredit).orElse(0L));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("user", Map.of("fullName", me.fullName, "points", me.points, "tier", Objects.toString(me.tier, "Đồng"),
                "badgesEarned", missions.stream().filter(m -> Boolean.TRUE.equals(m.get("claimed"))).map(m -> m.get("badgeTitle")).toList()));
        out.put("missions", missions);
        out.put("referral", refInfo);
        out.put("tierBenefits", TIER_BENEFITS);
        return out;
    }

    @PostMapping("/api/community/missions/{code}/claim")
    @Transactional
    public Map<String, Object> claimMission(@PathVariable String code) {
        User me = users.findById(Current.user().id).orElseThrow();
        List<Map<String, Object>> missions = computeMissions(me);
        Map<String, Object> target = missions.stream()
                .filter(m -> code.equalsIgnoreCase((String) m.get("code")))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy nhiệm vụ " + code));
        if (Boolean.TRUE.equals(target.get("claimed"))) throw ApiException.bad("Bạn đã nhận thưởng nhiệm vụ này rồi");
        if (!Boolean.TRUE.equals(target.get("completed"))) throw ApiException.bad("Bạn chưa hoàn thành điều kiện nhiệm vụ này");

        int pts = ((Number) target.get("rewardPoints")).intValue();
        MissionClaim mc = new MissionClaim();
        mc.userId = me.id;
        mc.missionCode = (String) target.get("code");
        mc.rewardPoints = pts;
        mc.badgeTitle = (String) target.get("badgeTitle");
        claims.save(mc);

        me.points += pts;
        me.tier = computeTier(me.points);
        users.save(me);

        PointTx tx = new PointTx();
        tx.user = me;
        tx.delta = pts;
        tx.reason = "Hoàn thành nhiệm vụ: " + target.get("title");
        pointTxs.save(tx);

        return Map.of("ok", true, "pointsAwarded", pts, "newPoints", me.points, "newTier", me.tier, "badge", mc.badgeTitle);
    }

    private List<Map<String, Object>> computeMissions(User u) {
        long nonCancelledOrders = orders.findByUserIdOrderByCreatedAtDesc(u.id).stream()
                .filter(o -> o.status != Enums.OrderStatus.CANCELLED).count();
        long garageCount = garage.findByUserIdOrderByCreatedAtDesc(u.id).size();
        boolean publicGarage = Boolean.TRUE.equals(u.garagePublic) && u.garageSlug != null && !u.garageSlug.isBlank();
        long reviewCount = reviews.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> r.user != null && Objects.equals(r.user.id, u.id)).count();
        long rcBuildCount = rcBuilds.findByUserIdOrderByCreatedAtDesc(u.id).size();
        long tradeCount = trades.findBySellerIdOrderByCreatedAtDesc(u.id).size();

        return List.of(
                missionRow(u.id, "FIRST_ORDER", "Khởi động Garage", "Đặt thành công ít nhất 1 đơn hàng mô hình / RC.", 150, "Tân Binh ARES", Math.min(1, nonCancelledOrders), 1),
                missionRow(u.id, "GARAGE_3_CARS", "Nhà sưu tầm thực thụ", "Sở hữu từ 3 mẫu xe trở lên trong Garage cá nhân.", 250, "Chủ Garage 3+ Xe", Math.min(3, garageCount), 3),
                missionRow(u.id, "PUBLIC_SHOWROOM", "Mở cửa Showroom riêng", "Kích hoạt đường dẫn Showroom công khai trong Garage.", 120, "Showroom Công Khai", publicGarage ? 1 : 0, 1),
                missionRow(u.id, "FIRST_REVIEW", "Tiếng nói cộng đồng", "Viết ít nhất 1 đánh giá sản phẩm đã mua.", 100, "Chuyên Gia Đánh Giá", Math.min(1, reviewCount), 1),
                missionRow(u.id, "RC_BUILD_SAVED", "Kỹ sư RC tuỳ biến", "Tạo & lưu ít nhất 1 cấu hình xe trong Trình Lắp Ráp RC.", 180, "Kỹ Sư RC Pro", Math.min(1, rcBuildCount), 1),
                missionRow(u.id, "TRADE_LISTING", "Giao lưu kết nối", "Đăng ít nhất 1 tin trao đổi / ký gửi trên Sàn Giao Lưu.", 200, "Nhà Giao Lưu", Math.min(1, tradeCount), 1)
        );
    }

    private Map<String, Object> missionRow(Long userId, String code, String title, String desc, int pts, String badge, long progress, long target) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("title", title);
        m.put("description", desc);
        m.put("rewardPoints", pts);
        m.put("badgeTitle", badge);
        m.put("progress", progress);
        m.put("target", target);
        m.put("completed", progress >= target);
        m.put("claimed", claims.existsByUserIdAndMissionCode(userId, code));
        return m;
    }

    private static String computeTier(int points) {
        if (points >= 5000) return "Kim Cương";
        if (points >= 2000) return "Vàng";
        if (points >= 500) return "Bạc";
        return "Đồng";
    }
}
