package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.security.JwtService;
import com.ares.shop.service.payment.GatewayReconciliationService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController @RequestMapping("/api/account")
public class AccountController {
    private final UserRepo users; private final AddressRepo addresses; private final OrderRepo orders;
    private final PointRepo points; private final ReturnRepo returns; private final PasswordEncoder enc;
    private final com.ares.shop.service.OrderService orderService;
    private final JwtService jwt;
    private final GatewayReconciliationService reconciler;

    public AccountController(UserRepo users, AddressRepo addresses, OrderRepo orders, PointRepo points, ReturnRepo returns, PasswordEncoder enc, com.ares.shop.service.OrderService orderService, JwtService jwt, GatewayReconciliationService reconciler) {
        this.users = users; this.addresses = addresses; this.orders = orders; this.points = points; this.returns = returns; this.enc = enc; this.orderService = orderService; this.jwt = jwt; this.reconciler = reconciler;
    }

    public record ProfileReq(String fullName, String phone, String avatarUrl) {}
    public record PasswordReq(String currentPassword, String newPassword) {}

    @PutMapping("/profile")
    public User profile(@RequestBody ProfileReq r) {
        User u = users.findById(Current.user().id).orElseThrow();
        if (r.fullName() != null && !r.fullName().isBlank()) u.fullName = r.fullName().trim();
        if (r.phone() != null) u.phone = r.phone().trim();
        if (r.avatarUrl() != null) u.avatarUrl = r.avatarUrl().trim().isEmpty() ? null : r.avatarUrl().trim();
        return users.save(u);
    }

    @PutMapping("/password")
    public Map<String, String> password(@RequestBody PasswordReq r) {
        User u = users.findById(Current.user().id).orElseThrow();
        if (u.password != null && (r.currentPassword() == null || !enc.matches(r.currentPassword(), u.password)))
            throw ApiException.bad("Mật khẩu hiện tại không đúng");
        if (r.newPassword() == null || r.newPassword().length() < 6) throw ApiException.bad("Mật khẩu mới tối thiểu 6 ký tự");
        u.password = enc.encode(r.newPassword());
        u.tokenVersion = JwtService.tokenVersion(u) + 1;
        users.save(u);
        return Map.of("message", "Đã đổi mật khẩu", "token", jwt.generate(u));
    }

    // ===== Sổ địa chỉ =====
    @GetMapping("/addresses")
    public List<Address> list() { return addresses.findByUserIdOrderByIdDesc(Current.user().id); }

    @PostMapping("/addresses") @Transactional
    public Address create(@RequestBody Address a) {
        a.id = null; a.user = Current.user();
        if (list().isEmpty()) a.isDefault = true;
        if (a.isDefault) clearDefault();
        return addresses.save(a);
    }

    @PutMapping("/addresses/{id}") @Transactional
    public Address update(@PathVariable Long id, @RequestBody Address a) {
        Address cur = own(id);
        if (a.isDefault) clearDefault();
        a.id = cur.id; a.user = cur.user;
        return addresses.save(a);
    }

    @DeleteMapping("/addresses/{id}")
    public void delete(@PathVariable Long id) { addresses.delete(own(id)); }

    private Address own(Long id) {
        return addresses.findById(id).filter(x -> x.user.id.equals(Current.user().id))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy địa chỉ"));
    }

    private void clearDefault() {
        list().forEach(x -> { if (x.isDefault) { x.isDefault = false; addresses.save(x); } });
    }

    // ===== Lịch sử =====
    @GetMapping("/orders")
    public List<CustomerOrder> orders() { return reconciler.reconcileList(orders.findByUserIdOrderByCreatedAtDesc(Current.user().id)); }

    /** Điểm thành viên + lịch sử. */
    @GetMapping("/points")
    public Map<String, Object> points() {
        User u = users.findById(Current.user().id).orElseThrow();
        orderService.updateTier(u);
        users.save(u);
        long totalSpent = orderService.getTotalSpent(u);
        Map<String, Object> res = new HashMap<>();
        res.put("points", u.points);
        res.put("tier", u.tier == null ? "Đồng" : u.tier);
        res.put("history", points.findByUserIdOrderByCreatedAtDesc(u.id));
        res.put("pointValue", com.ares.shop.service.OrderService.POINT_VALUE);
        res.put("earnPer", com.ares.shop.service.OrderService.EARN_PER);
        res.put("totalSpent", totalSpent);
        return res;
    }

    /** Quản trị viên nâng/hạ thẻ VIP hoặc điều chỉnh điểm trực tiếp. */
    @PostMapping("/admin-upgrade-tier")
    public Map<String, Object> adminUpgradeTier(@RequestBody Map<String, Object> body) {
        User current = Current.user();
        if (current.role != Enums.Role.ADMIN) {
            throw ApiException.bad("Chỉ Quản trị viên (ADMIN) mới có quyền sử dụng tính năng này");
        }
        Long targetId = body.get("userId") != null ? Long.valueOf(body.get("userId").toString()) : current.id;
        User target = users.findById(targetId).orElseThrow(() -> ApiException.notFound("Không tìm thấy người dùng"));

        if (body.get("tier") != null && !body.get("tier").toString().isBlank()) {
            target.tier = body.get("tier").toString().trim();
            orderService.pointTx(target, 0, "Quản trị viên cấp hạng VIP: " + target.tier);
        }
        if (body.get("pointsDelta") != null) {
            int delta = Integer.parseInt(body.get("pointsDelta").toString());
            target.points = Math.max(0, target.points + delta);
            orderService.pointTx(target, delta, delta > 0 ? "Quản trị viên cộng điểm thưởng" : "Quản trị viên điều chỉnh điểm");
        }
        if (body.get("vipCardNumber") != null && !body.get("vipCardNumber").toString().isBlank()) {
            target.vipCardNumber = body.get("vipCardNumber").toString().trim();
        }
        users.save(target);
        return points();
    }

    @GetMapping("/returns")
    public List<ReturnRequest> returns() { return returns.findByUserIdOrderByCreatedAtDesc(Current.user().id); }
}
