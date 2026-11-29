package com.ares.shop.service.bot;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.*;
import com.ares.shop.service.bot.BotHubTypes.*;
import com.ares.shop.web.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bộ điều phối 1-nhân-đa-kênh cho Telegram, Discord và Zalo Bot Platform.
 * Hỗ trợ đồng thời 2 vai trò trên cùng 1 bot mỗi nền tảng:
 * - Khách hàng: tra cứu đơn, xem đơn đã liên kết, tìm xe AI, mã giảm giá, nhận tiến độ đơn.
 * - Admin/Nhân viên: nhận đơn mới/thanh toán, bấm duyệt/giao/thu tiền/huỷ đơn, xem thống kê /stats.
 */
@Service
public class BotCommandRouter {
    private static final Pattern ORDER_CODE = Pattern.compile("\\b((?:TS|AU)\\d{8,}|POS\\d{8,})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_IN_TEXT = Pattern.compile("\\b(0\\d{9})\\b");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    private static final Map<Enums.OrderStatus, Set<Enums.OrderStatus>> ORDER_FLOW = Map.of(
            Enums.OrderStatus.PENDING, Set.of(Enums.OrderStatus.CONFIRMED, Enums.OrderStatus.CANCELLED),
            Enums.OrderStatus.CONFIRMED, Set.of(Enums.OrderStatus.SHIPPING, Enums.OrderStatus.CANCELLED),
            Enums.OrderStatus.SHIPPING, Set.of(Enums.OrderStatus.COMPLETED, Enums.OrderStatus.CANCELLED),
            Enums.OrderStatus.COMPLETED, Set.of(),
            Enums.OrderStatus.CANCELLED, Set.of(),
            Enums.OrderStatus.RETURNED, Set.of()
    );

    private final BotConfigService configService;
    private final BotChannelLinkRepo links;
    private final BotMessageLogRepo botLogs;
    private final OrderRepo orders;
    private final PromotionRepo promos;
    private final ReturnRepo returns;
    private final ProductRepo products;
    private final UserRepo users;
    private final OrderService orderService;
    private final AiConsultantService aiService;
    private final NotifyService notify;
    private final ApplicationEventPublisher events;

    @Autowired(required = false)
    private MailService mail;

    public BotCommandRouter(BotConfigService configService,
                            BotChannelLinkRepo links,
                            BotMessageLogRepo botLogs,
                            OrderRepo orders,
                            PromotionRepo promos,
                            ReturnRepo returns,
                            ProductRepo products,
                            UserRepo users,
                            OrderService orderService,
                            AiConsultantService aiService,
                            NotifyService notify,
                            ApplicationEventPublisher events) {
        this.configService = configService;
        this.links = links;
        this.botLogs = botLogs;
        this.orders = orders;
        this.promos = promos;
        this.returns = returns;
        this.products = products;
        this.users = users;
        this.orderService = orderService;
        this.aiService = aiService;
        this.notify = notify;
        this.events = events;
    }

    @Transactional
    public BotReply handle(IncomingBotMessage msg) {
        String platform = normalizePlatform(msg.platform());
        String chatId = msg.chatId() == null ? "" : msg.chatId().trim();
        String extId = (msg.externalUserId() == null || msg.externalUserId().isBlank()) ? chatId : msg.externalUserId().trim();
        String text = msg.text() == null ? "" : msg.text().trim();
        String callback = msg.callbackData() == null ? "" : msg.callbackData().trim();

        BotHubConfig cfg = configService.load();
        PlatformConfig pc = configService.platformConfig(cfg, platform);
        BotChannelLink link = links.findByPlatformIgnoreCaseAndExternalUserId(platform, extId).orElse(null);
        User linkedUser = link == null ? null : link.user;
        boolean inAdminRoom = configService.adminIds(pc).contains(chatId) || configService.adminIds(pc).contains(extId);
        boolean isStaffUser = linkedUser != null && !linkedUser.locked
                && (linkedUser.role == Enums.Role.ADMIN || linkedUser.role == Enums.Role.STAFF);
        boolean isAdmin = msg.forceAdmin() || inAdminRoom || isStaffUser;

        logMessage(platform, "IN", isAdmin ? "ADMIN" : "CUSTOMER", chatId, extId, msg.senderName(),
                callback.isEmpty() ? text : "[BTN] " + callback, null);

        BotReply reply;
        if (!callback.isEmpty()) {
            reply = handleCallback(cfg, platform, callback, isAdmin, linkedUser);
        } else {
            reply = handleText(cfg, platform, chatId, extId, msg.senderName(), text, isAdmin, linkedUser, link);
        }

        logMessage(platform, "OUT", reply.adminResponse() ? "ADMIN" : "CUSTOMER", chatId, extId, "ARES Bot",
                reply.text(), reply.actionTaken());
        return reply;
    }

    private BotReply handleCallback(BotHubConfig cfg, String platform, String callback, boolean isAdmin, User linkedUser) {
        if (callback.startsWith("ORD:")) {
            String[] parts = callback.split(":", 3);
            if (parts.length < 3) return BotReply.textOnly("Lệnh nút bấm không hợp lệ.", isAdmin, "INVALID_BTN");
            if (!isAdmin || !cfg.adminApprovalEnabled) {
                return BotReply.textOnly("⛔ Chỉ Admin/Nhân viên ở kênh quản trị hoặc tài khoản đã /link ADMIN mới được thao tác duyệt đơn.", false, "DENIED");
            }
            return executeAdminOrderAction(platform, parts[1], parts[2], linkedUser, null);
        }
        if ("CMD:DONCHO".equals(callback)) {
            if (!isAdmin) return BotReply.textOnly("⛔ Chức năng chỉ dành cho Admin.", false, "DENIED");
            return listPendingOrders(platform);
        }
        if ("CMD:STATS".equals(callback)) {
            if (!isAdmin) return BotReply.textOnly("⛔ Chức năng chỉ dành cho Admin.", false, "DENIED");
            return statsReply();
        }
        return helpReply(platform, isAdmin, linkedUser);
    }

    private BotReply handleText(BotHubConfig cfg, String platform, String chatId, String extId, String senderName,
                                String rawText, boolean isAdmin, User linkedUser, BotChannelLink existingLink) {
        String trimmed = rawText.trim();
        if (trimmed.isEmpty()) return helpReply(platform, isAdmin, linkedUser);
        String lower = trimmed.toLowerCase(Locale.ROOT);

        if (lower.equals("/start") || lower.equals("/help") || lower.equals("help") || lower.equals("menu") || lower.equals("hi") || lower.equals("hello")) {
            return helpReply(platform, isAdmin, linkedUser);
        }

        if (lower.equals("/id") || lower.equals("/myid")) {
            return BotReply.textOnly(
                    "ID kênh " + platform + " của bạn:\n• chatId: `" + chatId + "`\n• userId: `" + extId + "`\n"
                            + "Admin có thể dán chatId này vào mục Admin Chat/Channel ID trong trang `/admin/bots`.",
                    isAdmin, "SHOW_ID"
            );
        }

        if (lower.startsWith("/link ") || lower.startsWith("!link ")) {
            String code = trimmed.substring(6).trim();
            return pairAccount(platform, chatId, extId, senderName, code);
        }
        if (lower.equals("/link") || lower.equals("!link")) {
            return BotReply.textOnly("Vào mục Tài khoản -> Cài đặt trên web ARES để lấy mã 6 ký tự, rồi nhắn `/link <MÃ>` tại đây.", isAdmin, "LINK_HELP");
        }
        if (lower.equals("/unlink") || lower.equals("!unlink")) {
            if (existingLink != null) {
                links.delete(existingLink);
                return BotReply.textOnly("Đã huỷ liên kết tài khoản ARES trên " + platform + ".", false, "UNLINK");
            }
            return BotReply.textOnly("Kênh này chưa liên kết với tài khoản ARES nào.", false, "UNLINK_NONE");
        }

        // Admin-only commands
        if (lower.equals("/stats") || lower.equals("!stats") || lower.equals("/thongke")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/stats` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return statsReply();
        }
        if (lower.equals("/doncho") || lower.equals("!doncho") || lower.equals("/pending")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/doncho` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return listPendingOrders(platform);
        }
        if (lower.startsWith("/duyet ") || lower.startsWith("!duyet ")) {
            return adminCmdOrDeny(cfg, platform, isAdmin, linkedUser, "CONFIRM", trimmed.substring(7));
        }
        if (lower.startsWith("/giao ") || lower.startsWith("!giao ")) {
            return adminCmdOrDeny(cfg, platform, isAdmin, linkedUser, "SHIP", trimmed.substring(6));
        }
        if (lower.startsWith("/hoanthanh ") || lower.startsWith("!hoanthanh ")) {
            return adminCmdOrDeny(cfg, platform, isAdmin, linkedUser, "COMPLETE", trimmed.substring(11));
        }
        if (lower.startsWith("/paid ") || lower.startsWith("!paid ") || lower.startsWith("/thutien ")) {
            String arg = lower.startsWith("/thutien ") ? trimmed.substring(9) : trimmed.substring(6);
            return adminCmdOrDeny(cfg, platform, isAdmin, linkedUser, "PAID", arg);
        }
        if (lower.startsWith("/huy ") || lower.startsWith("!huy ")) {
            return adminCmdOrDeny(cfg, platform, isAdmin, linkedUser, "CANCEL", trimmed.substring(5));
        }

        // Customer / Shared lookup
        if (lower.equals("/don") || lower.equals("/donhang") || lower.equals("!don")) {
            if (linkedUser == null) {
                return BotReply.textOnly("Bạn chưa liên kết tài khoản. Hãy nhắn `/tra <MÃ_ĐƠN>` (VD: `/tra TS26112917021800`) hoặc `/link <MÃ>` để xem danh sách đơn.", isAdmin, "MY_ORDERS_UNLINKED");
            }
            var mine = orders.findByUserIdOrderByCreatedAtDesc(linkedUser.id).stream().limit(5).toList();
            if (mine.isEmpty()) return BotReply.textOnly("Tài khoản " + linkedUser.fullName + " chưa có đơn hàng nào.", isAdmin, "MY_ORDERS_EMPTY");
            StringBuilder sb = new StringBuilder("📦 5 đơn gần nhất của ").append(linkedUser.fullName).append(":\n");
            for (CustomerOrder o : mine) {
                sb.append("• `").append(o.code).append("` — ").append(statusVi(o.status))
                  .append(" | ").append(payVi(o.paymentStatus))
                  .append(" — ").append(MailService.vnd(o.total)).append("\n");
            }
            sb.append("\nNhắn mã đơn (VD `").append(mine.get(0).code).append("`) để xem chi tiết.");
            return BotReply.textOnly(sb.toString().trim(), isAdmin, "MY_ORDERS");
        }

        if (lower.equals("/voucher") || lower.equals("!voucher") || lower.contains("mã giảm")) {
            var active = promos.findByActiveTrue().stream().filter(p -> p.isPublic && p.isValidNow()).limit(5).toList();
            if (active.isEmpty()) return BotReply.textOnly("Hiện chưa có voucher công khai mới.", isAdmin, "VOUCHER_EMPTY");
            StringBuilder sb = new StringBuilder("🎟 Voucher đang áp dụng tại ARES Toys:\n");
            for (Promotion p : active) {
                String val = p.kind == Enums.VoucherKind.PERCENT ? "Giảm " + p.discountPercent + "%" : "Giảm " + MailService.vnd(p.amount);
                sb.append("• `").append(p.code).append("`: ").append(p.title).append(" (").append(val).append(")\n");
            }
            return BotReply.textOnly(sb.toString().trim(), isAdmin, "VOUCHER");
        }

        Matcher om = ORDER_CODE.matcher(trimmed);
        if (lower.startsWith("/tra") || lower.startsWith("!tra") || om.find()) {
            if (!cfg.customerLookupEnabled && !isAdmin) {
                return BotReply.textOnly("Tính năng tra cứu đơn trên bot đang tạm tắt.", false, "LOOKUP_DISABLED");
            }
            Matcher m2 = ORDER_CODE.matcher(trimmed);
            if (!m2.find()) {
                return BotReply.textOnly("Gõ `/tra <MÃ_ĐƠN>` (VD: `/tra TS26112917021800`) để kiểm tra tiến độ đơn.", isAdmin, "LOOKUP_HELP");
            }
            return lookupOrder(platform, m2.group(1).toUpperCase(Locale.ROOT), trimmed, isAdmin, linkedUser);
        }

        // AI / Product search
        if (!cfg.customerAiEnabled && !isAdmin) {
            return helpReply(platform, isAdmin, linkedUser);
        }
        String query = (lower.startsWith("/xe ") || lower.startsWith("!xe ")) ? trimmed.substring(4).trim() : trimmed;
        String sessionKey = platform.toLowerCase(Locale.ROOT) + "-" + extId;
        var ai = aiService.consult(query, linkedUser, sessionKey, null, "/bot/" + platform.toLowerCase(Locale.ROOT));
        StringBuilder sb = new StringBuilder(ai.text() == null ? "Mình chưa tìm thấy thông tin phù hợp." : ai.text());
        if (ai.products() != null && !ai.products().isEmpty()) {
            sb.append("\n\n🚗 Gợi ý sản phẩm:\n");
            for (var p : ai.products()) {
                long price = p.get("price") instanceof Number n ? n.longValue() : 0L;
                sb.append("• ").append(p.get("name")).append(" — ").append(MailService.vnd(price))
                  .append(" (Còn ").append(p.getOrDefault("stock", "?")).append(") → ")
                  .append(frontendUrl()).append("/products/").append(p.get("id")).append("\n");
            }
        }
        return BotReply.textOnly(sb.toString().trim(), isAdmin, "AI_CONSULT");
    }

    private BotReply adminCmdOrDeny(BotHubConfig cfg, String platform, boolean isAdmin, User linkedUser, String action, String argText) {
        if (!isAdmin || !cfg.adminApprovalEnabled) {
            return BotReply.textOnly("⛔ Bạn không có quyền phê duyệt đơn hàng. Hãy liên kết tài khoản ADMIN (`/link`) hoặc dùng từ kênh quản trị đã cấu hình.", false, "DENIED");
        }
        String clean = argText == null ? "" : argText.trim();
        Matcher om = ORDER_CODE.matcher(clean);
        if (!om.find()) {
            return BotReply.textOnly("Thiếu mã đơn hợp lệ. Ví dụ: `/duyet TS26112917021800`", true, "MISSING_CODE");
        }
        String code = om.group(1).toUpperCase(Locale.ROOT);
        String reason = clean.substring(om.end()).trim();
        return executeAdminOrderAction(platform, action, code, linkedUser, reason.isBlank() ? null : reason);
    }

    private BotReply executeAdminOrderAction(String platform, String action, String code, User actor, String note) {
        CustomerOrder o = orders.findByCode(code.trim().toUpperCase(Locale.ROOT)).orElse(null);
        if (o == null) return BotReply.textOnly("❌ Không tìm thấy đơn hàng `" + code + "`.", true, "ORDER_NOT_FOUND");
        try {
            String actorLabel = actor != null ? actor.fullName : ("Admin qua " + platform);
            switch (action.toUpperCase(Locale.ROOT)) {
                case "CONFIRM", "CONFIRMED" -> transitionOrder(o, Enums.OrderStatus.CONFIRMED, actorLabel);
                case "SHIP", "SHIPPING" -> transitionOrder(o, Enums.OrderStatus.SHIPPING, actorLabel);
                case "COMPLETE", "COMPLETED" -> transitionOrder(o, Enums.OrderStatus.COMPLETED, actorLabel);
                case "PAID" -> {
                    if (o.paymentStatus == Enums.PaymentStatus.PAID) {
                        return new BotReply("ℹ️ Đơn `" + o.code + "` đã ở trạng thái Đã thanh toán.", adminButtonsFor(o), true, "ALREADY_PAID");
                    }
                    CustomerOrder paid = orderService.pay(o);
                    String provider = paid.paymentMethod == null ? "ADMIN" : paid.paymentMethod.name();
                    if (mail != null) mail.paymentConfirmed(paid, provider, paid.transactionRef);
                    events.publishEvent(new OrderEvents.PaymentConfirmed(paid, provider, paid.transactionRef));
                    o = paid;
                }
                case "CANCEL", "CANCELLED" -> {
                    String from = o.status.name();
                    o = orderService.cancel(o, note == null ? ("Huỷ bởi " + actorLabel) : note);
                    events.publishEvent(new OrderEvents.OrderStatusChanged(o, from, "CANCELLED"));
                }
                default -> {
                    return BotReply.textOnly("Thao tác không hỗ trợ: " + action, true, "UNKNOWN_ACTION");
                }
            }
            CustomerOrder refreshed = orders.findByCode(o.code).orElse(o);
            return new BotReply("✅ Đã cập nhật đơn `" + refreshed.code + "` bởi " + actorLabel + ":\n\n" + formatOrderSummary(refreshed, true),
                    adminButtonsFor(refreshed), true, "ADMIN_" + action.toUpperCase(Locale.ROOT));
        } catch (ApiException e) {
            return new BotReply("⚠️ " + e.getMessage() + "\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "ACTION_REJECTED");
        }
    }

    private CustomerOrder transitionOrder(CustomerOrder o, Enums.OrderStatus target, String actorLabel) {
        if (!ORDER_FLOW.getOrDefault(o.status, Set.of()).contains(target)) {
            throw ApiException.bad("Không thể chuyển đơn " + o.code + " từ " + statusVi(o.status) + " sang " + statusVi(target));
        }
        String from = o.status.name();
        o.status = target;
        o.timeline.put(target.name(), LocalDateTime.now());
        if (target == Enums.OrderStatus.COMPLETED) orderService.complete(o);
        String label = switch (target) {
            case CONFIRMED -> "Đã xác nhận, đang đóng gói (" + actorLabel + ")";
            case SHIPPING -> "Đã giao cho đơn vị vận chuyển";
            case COMPLETED -> "Giao hàng thành công";
            default -> target.name();
        };
        if (o.user != null) notify.send(o.user, "ORDER", "Cập nhật đơn " + o.code, label, "/orders/" + o.code);
        CustomerOrder saved = orders.save(o);
        events.publishEvent(new OrderEvents.OrderStatusChanged(saved, from, target.name()));
        if (target == Enums.OrderStatus.COMPLETED && o.user != null) {
            User u = users.findById(o.user.id).orElse(null);
            if (u != null) {
                orderService.updateTier(u);
                users.save(u);
            }
        }
        return saved;
    }

    private BotReply lookupOrder(String platform, String code, String text, boolean isAdmin, User linkedUser) {
        CustomerOrder o = orders.findByCode(code).orElse(null);
        if (o == null) return BotReply.textOnly("❌ Không tìm thấy đơn hàng `" + code + "`.", isAdmin, "ORDER_NOT_FOUND");
        Matcher pm = PHONE_IN_TEXT.matcher(text);
        boolean phoneOk = pm.find() && o.phone != null && pm.group(1).equals(o.phone);
        boolean mine = linkedUser != null && o.user != null && linkedUser.id.equals(o.user.id);
        boolean fullAccess = isAdmin || mine || phoneOk;
        String summary = formatOrderSummary(o, fullAccess);
        if (!fullAccess) {
            summary += "\n\n🔒 Gửi kèm SĐT đặt hàng (`/tra " + o.code + " 09xxxxxxxx`) hoặc `/link` tài khoản để xem chi tiết sản phẩm & tổng tiền.";
        }
        List<ActionButton> buttons = isAdmin ? adminButtonsFor(o) : List.of();
        return new BotReply(summary, buttons, isAdmin, "ORDER_LOOKUP");
    }

    private BotReply listPendingOrders(String platform) {
        var pending = orders.findAllByOrderByCreatedAtDesc().stream()
                .filter(o -> o.status == Enums.OrderStatus.PENDING)
                .limit(5)
                .toList();
        if (pending.isEmpty()) return BotReply.textOnly("✨ Tuyệt vời! Không còn đơn hàng nào đang chờ duyệt.", true, "PENDING_EMPTY");
        StringBuilder sb = new StringBuilder("🕒 Danh sách đơn chờ duyệt (tối đa 5 đơn mới nhất):\n\n");
        for (CustomerOrder o : pending) {
            sb.append("• `").append(o.code).append("` — ").append(o.buyerName).append(" (").append(MailService.vnd(o.total)).append(" · ")
              .append(payVi(o.paymentStatus)).append(")\n  👉 Duyệt nhanh: `/duyet ").append(o.code).append("`\n");
        }
        CustomerOrder first = pending.get(0);
        sb.append("\nThao tác nhanh đơn mới nhất `").append(first.code).append("`:");
        return new BotReply(sb.toString().trim(), adminButtonsFor(first), true, "PENDING_LIST");
    }

    private BotReply statsReply() {
        var all = orders.findAllByOrderByCreatedAtDesc();
        LocalDate today = LocalDate.now();
        long todayOrders = 0;
        long todayRev = 0;
        long pending = 0;
        long confirmed = 0;
        long shipping = 0;
        for (CustomerOrder o : all) {
            boolean active = o.status != Enums.OrderStatus.CANCELLED && o.status != Enums.OrderStatus.RETURNED;
            if (active && o.createdAt != null && o.createdAt.toLocalDate().equals(today)) {
                todayOrders++;
                todayRev += o.total;
            }
            if (o.status == Enums.OrderStatus.PENDING) pending++;
            else if (o.status == Enums.OrderStatus.CONFIRMED) confirmed++;
            else if (o.status == Enums.OrderStatus.SHIPPING) shipping++;
        }
        long pendingReturns = returns.countByStatus(Enums.ReturnStatus.PENDING);
        int lowStock = products.findByActiveTrueAndStockLessThanEqualOrderByStockAsc(AlertService.LOW_STOCK).size();
        String msg = """
                📊 **Thống kê nhanh ARES Toys** (%s)
                • Đơn hôm nay: **%d** đơn (%s)
                • Chờ duyệt (PENDING): **%d**
                • Đã duyệt / Đóng gói: **%d**
                • Đang giao: **%d**
                • Yêu cầu đổi trả chờ: **%d**
                • Sản phẩm sắp hết hàng (≤5): **%d**
                • Tài khoản đã liên kết bot: **%d**
                """.formatted(LocalDateTime.now().format(TIME_FMT), todayOrders, MailService.vnd(todayRev),
                pending, confirmed, shipping, pendingReturns, lowStock, links.count()).trim();
        return new BotReply(msg, List.of(
                new ActionButton("📋 Xem đơn chờ", "CMD:DONCHO", "PRIMARY"),
                new ActionButton("🔄 Làm mới", "CMD:STATS", "SECONDARY")
        ), true, "ADMIN_STATS");
    }

    private BotReply pairAccount(String platform, String chatId, String extId, String senderName, String code) {
        var userOpt = configService.consumePairingCode(code);
        if (userOpt.isEmpty()) {
            return BotReply.textOnly("❌ Mã liên kết `" + code + "` không hợp lệ hoặc đã hết hạn. Vào Tài khoản -> Cài đặt trên web ARES để tạo mã mới.", false, "LINK_INVALID");
        }
        User u = userOpt.get();
        BotChannelLink link = links.findByPlatformIgnoreCaseAndExternalUserId(platform, extId).orElseGet(BotChannelLink::new);
        link.platform = platform;
        link.externalUserId = extId;
        link.chatId = chatId.isEmpty() ? extId : chatId;
        link.externalName = senderName == null || senderName.isBlank() ? extId : senderName;
        link.user = u;
        link.linkedAt = LocalDateTime.now();
        links.save(link);
        boolean admin = u.role == Enums.Role.ADMIN || u.role == Enums.Role.STAFF;
        String roleText = admin ? "Quản trị viên (" + u.role + ") — đã mở khoá lệnh duyệt đơn & nhận báo đơn mới" : "Khách hàng — đã bật nhận tiến độ đơn hàng & tra cứu riêng";
        return new BotReply("✅ Liên kết " + platform + " thành công với tài khoản **" + u.fullName + "** (" + u.email + ").\nQuyền: " + roleText,
                admin ? List.of(new ActionButton("📋 Đơn chờ duyệt", "CMD:DONCHO", "PRIMARY"), new ActionButton("📊 Doanh thu", "CMD:STATS", "SECONDARY")) : List.of(),
                admin, "LINK_SUCCESS");
    }

    private BotReply helpReply(String platform, boolean isAdmin, User linkedUser) {
        String who = linkedUser != null ? (linkedUser.fullName + " (" + linkedUser.role + ")") : (isAdmin ? "Kênh Quản trị viên" : "Khách hàng");
        StringBuilder sb = new StringBuilder("🤖 **Trợ lý Đa Kênh ARES Toys** (").append(platform).append(")\n");
        sb.append("Vai trò hiện tại: ").append(who).append("\n\n");
        sb.append("👤 **Khách hàng:**\n")
          .append("• `/tra <mã đơn>` — Tra trạng thái đơn (VD `/tra TS26112917021800`)\n")
          .append("• `/don` — Xem 5 đơn gần nhất (sau khi `/link`)\n")
          .append("• `/voucher` — Xem mã giảm giá đang mở\n")
          .append("• Nhắn tự do hoặc `/xe Porsche 1:64` — AI tìm mẫu xe & tư vấn\n")
          .append("• `/link <mã 6 số>` — Liên kết với tài khoản web ARES để nhận thông báo tự động\n");
        if (isAdmin) {
            sb.append("\n🛠 **Quản trị / Duyệt đơn (Admin):**\n")
              .append("• `/doncho` — Danh sách đơn đang chờ duyệt\n")
              .append("• `/duyet <mã đơn>` — Duyệt đơn (PENDING → CONFIRMED)\n")
              .append("• `/giao <mã đơn>` — Chuyển sang đang giao (SHIPPING)\n")
              .append("• `/hoanthanh <mã đơn>` — Hoàn tất đơn (COMPLETED)\n")
              .append("• `/paid <mã đơn>` — Đánh dấu đã thu tiền\n")
              .append("• `/huy <mã đơn> [lý do]` — Huỷ & hoàn tồn kho\n")
              .append("• `/stats` — Doanh thu hôm nay & số đơn chờ\n");
        }
        return new BotReply(sb.toString().trim(),
                isAdmin ? List.of(new ActionButton("📋 Đơn chờ duyệt", "CMD:DONCHO", "PRIMARY"), new ActionButton("📊 Thống kê", "CMD:STATS", "SECONDARY")) : List.of(),
                isAdmin, "HELP");
    }

    public String formatOrderSummary(CustomerOrder o, boolean fullDetail) {
        StringBuilder sb = new StringBuilder();
        sb.append("🧾 Đơn **").append(o.code).append("** — ").append(statusVi(o.status)).append("\n");
        sb.append("• Thanh toán: ").append(payVi(o.paymentStatus))
          .append(o.paymentMethod == null ? "" : " (" + o.paymentMethod.name() + ")").append("\n");
        if (fullDetail) {
            sb.append("• Khách: ").append(o.buyerName == null ? "—" : o.buyerName)
              .append(o.phone == null ? "" : " · " + o.phone).append("\n");
            if (o.shippingAddress != null && !o.shippingAddress.isBlank()) {
                sb.append("• Giao tới: ").append(o.shippingAddress).append("\n");
            }
            sb.append("• Tổng tiền: **").append(MailService.vnd(o.total)).append("**\n");
            if (o.items != null && !o.items.isEmpty()) {
                sb.append("• Sản phẩm:\n");
                o.items.stream().limit(6).forEach(it ->
                        sb.append("  - ").append(it.quantity).append(" × ").append(it.productName).append("\n"));
                if (o.items.size() > 6) sb.append("  - ... và ").append(o.items.size() - 6).append(" món khác\n");
            }
        }
        sb.append("🔗 Chi tiết: ").append(frontendUrl()).append("/orders/").append(o.code);
        return sb.toString().trim();
    }

    public List<ActionButton> adminButtonsFor(CustomerOrder o) {
        if (o == null || o.code == null) return List.of();
        List<ActionButton> btns = new ArrayList<>();
        if (o.status == Enums.OrderStatus.PENDING) {
            btns.add(new ActionButton("✅ Duyệt đơn", "ORD:CONFIRM:" + o.code, "SUCCESS"));
        } else if (o.status == Enums.OrderStatus.CONFIRMED) {
            btns.add(new ActionButton("🚚 Giao hàng", "ORD:SHIP:" + o.code, "PRIMARY"));
        } else if (o.status == Enums.OrderStatus.SHIPPING) {
            btns.add(new ActionButton("🏁 Hoàn tất", "ORD:COMPLETE:" + o.code, "SUCCESS"));
        }
        if (o.paymentStatus != Enums.PaymentStatus.PAID && o.status != Enums.OrderStatus.CANCELLED && o.status != Enums.OrderStatus.RETURNED) {
            btns.add(new ActionButton("💰 Đã thu tiền", "ORD:PAID:" + o.code, "PRIMARY"));
        }
        if (o.status == Enums.OrderStatus.PENDING || o.status == Enums.OrderStatus.CONFIRMED || o.status == Enums.OrderStatus.SHIPPING) {
            btns.add(new ActionButton("❌ Huỷ đơn", "ORD:CANCEL:" + o.code, "DANGER"));
        }
        return btns;
    }

    public BotReply buildSampleOrderCard(CustomerOrder o) {
        return new BotReply("🔔 **ĐƠN HÀNG MỚI CẦN DUYỆT**\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "SAMPLE_ORDER");
    }

    private void logMessage(String platform, String direction, String actorRole, String chatId, String extUserId, String senderName, String text, String action) {
        try {
            BotMessageLog entry = new BotMessageLog();
            entry.platform = platform;
            entry.direction = direction;
            entry.actorRole = actorRole;
            entry.chatId = trunc(chatId, 128);
            entry.externalUserId = trunc(extUserId, 128);
            entry.senderName = trunc(senderName, 160);
            entry.messageText = trunc(text, 3900);
            entry.actionTaken = trunc(action, 120);
            botLogs.save(entry);
        } catch (Exception ignored) {}
    }

    private String frontendUrl() { return mail != null ? mail.frontendBase() : "http://localhost:5173"; }

    private static String trunc(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static String normalizePlatform(String p) {
        if (p == null) return "TELEGRAM";
        return p.trim().toUpperCase(Locale.ROOT);
    }

    public static String statusVi(Enums.OrderStatus s) {
        if (s == null) return "—";
        return switch (s) {
            case PENDING -> "Chờ xác nhận";
            case CONFIRMED -> "Đã xác nhận / Đang đóng gói";
            case SHIPPING -> "Đang giao hàng";
            case COMPLETED -> "Hoàn tất";
            case CANCELLED -> "Đã huỷ";
            case RETURNED -> "Đã hoàn trả";
        };
    }

    public static String payVi(Enums.PaymentStatus p) {
        if (p == null) return "—";
        return switch (p) {
            case UNPAID -> "Chưa thanh toán";
            case PAID -> "Đã thanh toán";
            case PARTIAL -> "Thanh toán một phần";
            case REFUNDED -> "Đã hoàn tiền";
        };
    }
}
