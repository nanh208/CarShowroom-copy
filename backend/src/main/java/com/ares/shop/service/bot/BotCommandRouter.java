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
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bộ điều phối 1-nhân-đa-kênh cho Telegram, Discord và Zalo (Personal QR / Bot Platform).
 * Hỗ trợ đồng thời 2 vai trò trên cùng 1 bot mỗi nền tảng:
 * - Khách hàng: tra đơn, xem đơn đã liên kết, tìm xe AI (kèm ảnh), mã giảm giá, gửi phiếu hỗ trợ /hotro.
 * - Admin/Nhân viên: duyệt/giao/thu tiền/huỷ đơn, duyệt đổi trả & hoàn tiền, trả lời ticket, kiểm tra/nhập kho, /stats.
 */
@Service
public class BotCommandRouter {
    private static final Pattern ORDER_CODE = Pattern.compile("\\b((?:TS|AU)\\d{8,}|POS\\d{8,})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TICKET_CODE = Pattern.compile("\\b(HT\\d{4,})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_IN_TEXT = Pattern.compile("\\b(0\\d{9})\\b");
    private static final Pattern ID_IN_TEXT = Pattern.compile("^(\\d+)");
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
    private final ConcurrentHashMap<String, Object> orderLocks = new ConcurrentHashMap<>();

    @Autowired(required = false) private MailService mail;
    @Autowired(required = false) private TicketRepo tickets;
    @Autowired(required = false) private StockRepo stockRepo;
    @Autowired(required = false) private AuditRepo audits;
    @Autowired(required = false) private PublicCatalogCacheService catalogCache;
    @Autowired(required = false) private com.ares.shop.service.payment.GatewayReconciliationService reconciler;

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
        if (callback.startsWith("RET:")) {
            String[] parts = callback.split(":", 3);
            if (parts.length < 3) return BotReply.textOnly("Lệnh đổi trả không hợp lệ.", isAdmin, "INVALID_BTN");
            if (!isAdmin || !cfg.adminApprovalEnabled) {
                return BotReply.textOnly("⛔ Chỉ Admin/Nhân viên mới được xử lý yêu cầu đổi trả.", false, "DENIED");
            }
            return executeReturnAction(platform, parts[1], parts[2], linkedUser, null);
        }
        if ("CMD:DONCHO".equals(callback)) {
            if (!isAdmin) return BotReply.textOnly("⛔ Chức năng chỉ dành cho Admin.", false, "DENIED");
            return listPendingOrders();
        }
        if ("CMD:DOITRA".equals(callback)) {
            if (!isAdmin) return BotReply.textOnly("⛔ Chức năng chỉ dành cho Admin.", false, "DENIED");
            return listPendingReturns();
        }
        if ("CMD:TICKETS".equals(callback)) {
            if (!isAdmin) return BotReply.textOnly("⛔ Chức năng chỉ dành cho Admin.", false, "DENIED");
            return listOpenTickets();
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
            return pairAccount(platform, chatId, extId, senderName, trimmed.substring(6).trim());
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

        if (lower.equals("/hotro") || lower.equals("!hotro") || lower.startsWith("/hotro ") || lower.startsWith("!hotro ")) {
            String body = trimmed.length() > 6 ? trimmed.substring(6).trim() : "";
            return createSupportTicket(platform, linkedUser, body);
        }

        // ===== Admin-only commands =====
        if (lower.equals("/stats") || lower.equals("!stats") || lower.equals("/thongke")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/stats` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return statsReply();
        }
        if (lower.equals("/doncho") || lower.equals("!doncho") || lower.equals("/pending")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/doncho` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return listPendingOrders();
        }
        if (lower.equals("/doitra") || lower.equals("!doitra")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/doitra` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return listPendingReturns();
        }
        if (lower.startsWith("/duyetdoitra ") || lower.startsWith("!duyetdoitra ")) {
            return returnCmdOrDeny(cfg, platform, isAdmin, linkedUser, "APPROVE", trimmed.substring(13));
        }
        if (lower.startsWith("/tuchoidoitra ") || lower.startsWith("!tuchoidoitra ")) {
            return returnCmdOrDeny(cfg, platform, isAdmin, linkedUser, "REJECT", trimmed.substring(14));
        }
        if (lower.startsWith("/hoantien ") || lower.startsWith("!hoantien ")) {
            return returnCmdOrDeny(cfg, platform, isAdmin, linkedUser, "REFUND", trimmed.substring(10));
        }
        if (lower.equals("/ticket") || lower.equals("!ticket") || lower.equals("/tickets")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/ticket` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return listOpenTickets();
        }
        if (lower.startsWith("/traloi ") || lower.startsWith("!traloi ")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/traloi` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return replyTicketFromBot(platform, linkedUser, trimmed.substring(8).trim());
        }
        if (lower.equals("/kho") || lower.equals("!kho") || lower.startsWith("/kho ") || lower.startsWith("!kho ")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/kho` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            String kw = trimmed.length() > 4 ? trimmed.substring(4).trim() : "";
            return lookupInventory(kw);
        }
        if (lower.startsWith("/nhapkho ") || lower.startsWith("!nhapkho ")) {
            if (!isAdmin) return BotReply.textOnly("⛔ Lệnh `/nhapkho` chỉ dành cho Admin/Nhân viên.", false, "DENIED");
            return restockBySku(platform, linkedUser, trimmed.substring(9).trim());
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

        // ===== Customer / Shared lookup =====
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
            return lookupOrder(m2.group(1).toUpperCase(Locale.ROOT), trimmed, isAdmin, linkedUser);
        }

        // ===== AI / Product search =====
        if (!cfg.customerAiEnabled && !isAdmin) {
            return helpReply(platform, isAdmin, linkedUser);
        }
        String query = (lower.startsWith("/xe ") || lower.startsWith("!xe ")) ? trimmed.substring(4).trim() : trimmed;
        String sessionKey = platform.toLowerCase(Locale.ROOT) + "-" + extId;
        var ai = aiService.consult(query, linkedUser, sessionKey, null, "/bot/" + platform.toLowerCase(Locale.ROOT));
        StringBuilder sb = new StringBuilder(ai.text() == null ? "Mình chưa tìm thấy thông tin phù hợp." : ai.text());
        String firstImg = null;
        if (ai.products() != null && !ai.products().isEmpty()) {
            sb.append("\n\n🚗 Gợi ý sản phẩm:\n");
            for (var p : ai.products()) {
                long price = p.get("price") instanceof Number n ? n.longValue() : 0L;
                sb.append("• ").append(p.get("name")).append(" — ").append(MailService.vnd(price))
                  .append(" (Còn ").append(p.getOrDefault("stock", "?")).append(") → ")
                  .append(frontendUrl()).append("/products/").append(p.get("id")).append("\n");
                if (firstImg == null) {
                    String img = resolvePublicImageUrl(p.get("image"));
                    if (img != null) firstImg = img;
                }
            }
        }
        return BotReply.withImage(sb.toString().trim(), firstImg, List.of(), isAdmin, "AI_CONSULT");
    }

    private BotReply createSupportTicket(String platform, User linkedUser, String body) {
        if (linkedUser == null) {
            return BotReply.textOnly("Bạn cần `/link <mã 6 số>` với tài khoản web ARES (trong Tài khoản -> Cài đặt) để gửi phiếu hỗ trợ.", false, "TICKET_UNLINKED");
        }
        if (tickets == null) {
            return BotReply.textOnly("Hệ thống phiếu hỗ trợ chưa sẵn sàng.", false, "TICKET_UNAVAILABLE");
        }
        if (body == null || body.trim().length() < 10) {
            return BotReply.textOnly("Vui lòng mô tả vấn đề từ 10 ký tự trở lên. VD: `/hotro TS26112917021800 Xe bị lỏng bánh, nhờ shop kiểm tra`", false, "TICKET_TOO_SHORT");
        }
        String clean = body.trim();
        Matcher om = ORDER_CODE.matcher(clean);
        String orderCode = om.find() ? om.group(1).toUpperCase(Locale.ROOT) : null;
        Ticket t = new Ticket();
        t.user = linkedUser;
        t.orderCode = orderCode;
        t.category = "Bot " + platform;
        String subj = "Hỗ trợ từ " + platform + (orderCode != null ? " (" + orderCode + ")" : "") + ": " + clean;
        t.subject = subj.length() > 120 ? subj.substring(0, 120) : subj;
        t.code = "HT" + String.valueOf(System.currentTimeMillis()).substring(5);
        TicketMessage m = new TicketMessage();
        m.ticket = t;
        m.fromStaff = false;
        m.author = linkedUser.fullName;
        m.content = clean;
        t.messages.add(m);
        Ticket saved = tickets.save(t);
        notify.send(linkedUser, "SYSTEM", "Đã tạo phiếu hỗ trợ " + saved.code, "Chúng tôi sẽ phản hồi sớm nhất.", "/support/tickets/" + saved.code);
        events.publishEvent(new OrderEvents.TicketCreated(saved, clean));
        return BotReply.textOnly("✅ Đã gửi yêu cầu hỗ trợ **" + saved.code + "** tới đội ngũ CSKH ARES.\nKhi nhân viên trả lời, tin nhắn sẽ gửi thẳng về đây.\n🔗 " + frontendUrl() + "/support/tickets/" + saved.code, false, "TICKET_CREATED");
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
        String normCode = code.trim().toUpperCase(Locale.ROOT);
        Object lock = orderLocks.computeIfAbsent(normCode, k -> new Object());
        synchronized (lock) {
            CustomerOrder o = orders.findByCode(normCode).orElse(null);
            if (o == null) return BotReply.textOnly("❌ Không tìm thấy đơn hàng `" + normCode + "`.", true, "ORDER_NOT_FOUND");
            if (reconciler != null) o = reconciler.reconcileIfPending(o);
            try {
                String actorLabel = actor != null ? actor.fullName : ("Admin qua " + platform);
                String act = action.toUpperCase(Locale.ROOT);
                // Idempotent double-click check for concurrent admin clicks
                if (("CONFIRM".equals(act) || "CONFIRMED".equals(act)) && o.status == Enums.OrderStatus.CONFIRMED) {
                    return new BotReply("ℹ️ Đơn `" + o.code + "` đã được xác nhận trước đó.\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "ALREADY_CONFIRMED");
                }
                if (("SHIP".equals(act) || "SHIPPING".equals(act)) && o.status == Enums.OrderStatus.SHIPPING) {
                    return new BotReply("ℹ️ Đơn `" + o.code + "` đã ở trạng thái Đang giao.\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "ALREADY_SHIPPING");
                }
                if (("COMPLETE".equals(act) || "COMPLETED".equals(act)) && o.status == Enums.OrderStatus.COMPLETED) {
                    return new BotReply("ℹ️ Đơn `" + o.code + "` đã hoàn tất trước đó.\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "ALREADY_COMPLETED");
                }
                if (("CANCEL".equals(act) || "CANCELLED".equals(act)) && o.status == Enums.OrderStatus.CANCELLED) {
                    return new BotReply("ℹ️ Đơn `" + o.code + "` đã được huỷ trước đó.\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "ALREADY_CANCELLED");
                }

                switch (act) {
                    case "RECONCILE" -> {
                        CustomerOrder refreshed = orders.findByCode(o.code).orElse(o);
                        String prefix = refreshed.paymentStatus == Enums.PaymentStatus.PAID
                                ? "✅ Cổng thanh toán đã xác nhận **ĐÃ THANH TOÁN** cho đơn `" + refreshed.code + "`:\n\n"
                                : "⏳ Cổng thanh toán **CHƯA ghi nhận tiền** cho đơn `" + refreshed.code + "`:\n\n";
                        String tag = refreshed.paymentStatus == Enums.PaymentStatus.PAID ? "RECONCILED_PAID" : "RECONCILED_UNPAID";
                        return new BotReply(prefix + formatOrderSummary(refreshed, true), adminButtonsFor(refreshed), true, tag);
                    }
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
                recordAudit(platform, actor, "/bot/order/" + act.toLowerCase(Locale.ROOT), "Cập nhật đơn " + normCode + " -> " + act);
                CustomerOrder refreshed = orders.findByCode(o.code).orElse(o);
                return new BotReply("✅ Đã cập nhật đơn `" + refreshed.code + "` bởi " + actorLabel + ":\n\n" + formatOrderSummary(refreshed, true),
                        adminButtonsFor(refreshed), true, "ADMIN_" + act);
            } catch (ApiException e) {
                return new BotReply("⚠️ " + e.getMessage() + "\n\n" + formatOrderSummary(o, true), adminButtonsFor(o), true, "ACTION_REJECTED");
            }
        }
    }

    private CustomerOrder transitionOrder(CustomerOrder o, Enums.OrderStatus target, String actorLabel) {
        if (!ORDER_FLOW.getOrDefault(o.status, Set.of()).contains(target)) {
            throw ApiException.bad("Không thể chuyển đơn " + o.code + " từ " + statusVi(o.status) + " sang " + statusVi(target));
        }
        if (target == Enums.OrderStatus.COMPLETED && isAwaitingOnlinePayment(o)) {
            if (reconciler != null) o = reconciler.reconcileIfPending(o);
            if (isAwaitingOnlinePayment(o)) {
                throw ApiException.bad("Đơn thanh toán online chưa nhận được tiền — không thể chuyển Hoàn tất.");
            }
        }
        boolean wasUnpaid = o.paymentStatus != Enums.PaymentStatus.PAID;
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
        if (target == Enums.OrderStatus.COMPLETED && wasUnpaid && saved.paymentStatus == Enums.PaymentStatus.PAID) {
            if (mail != null) mail.paymentConfirmed(saved, "COD", saved.code);
            events.publishEvent(new OrderEvents.PaymentConfirmed(saved, "COD", saved.code));
        }
        if (target == Enums.OrderStatus.COMPLETED && o.user != null) {
            User u = users.findById(o.user.id).orElse(null);
            if (u != null) {
                orderService.updateTier(u);
                users.save(u);
            }
        }
        return saved;
    }

    // ===== Returns (Admin) =====

    private BotReply listPendingReturns() {
        var list = returns.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> r.status == Enums.ReturnStatus.PENDING || r.status == Enums.ReturnStatus.APPROVED)
                .limit(5)
                .toList();
        if (list.isEmpty()) return BotReply.textOnly("✨ Không có yêu cầu đổi trả / hoàn tiền nào đang chờ.", true, "RETURNS_EMPTY");
        StringBuilder sb = new StringBuilder("↩️ Yêu cầu đổi trả / hoàn tiền đang xử lý:\n\n");
        for (ReturnRequest r : list) {
            sb.append("• **#").append(r.id).append("** — Đơn `").append(r.orderCode).append("` (")
              .append(r.customerName).append(" · ").append(MailService.vnd(r.refundAmount)).append(") — **")
              .append(r.status.name()).append("**\n  Lý do: ").append(trunc(r.reason, 120)).append("\n");
            if (r.status == Enums.ReturnStatus.PENDING) {
                sb.append("  👉 `/duyetdoitra ").append(r.id).append("` · `/tuchoidoitra ").append(r.id).append("`\n");
            } else {
                sb.append("  👉 `/hoantien ").append(r.id).append("`\n");
            }
        }
        ReturnRequest first = list.get(0);
        return new BotReply(sb.toString().trim(), returnButtonsFor(first), true, "RETURNS_LIST");
    }

    private BotReply returnCmdOrDeny(BotHubConfig cfg, String platform, boolean isAdmin, User actor, String action, String argText) {
        if (!isAdmin || !cfg.adminApprovalEnabled) {
            return BotReply.textOnly("⛔ Chỉ Admin/Nhân viên mới được xử lý đổi trả.", false, "DENIED");
        }
        String clean = argText == null ? "" : argText.trim();
        Matcher m = ID_IN_TEXT.matcher(clean);
        if (!m.find()) {
            return BotReply.textOnly("Thiếu ID yêu cầu đổi trả. Ví dụ: `/duyetdoitra 12`", true, "MISSING_RETURN_ID");
        }
        String idStr = m.group(1);
        String note = clean.substring(m.end()).trim();
        return executeReturnAction(platform, action, idStr, actor, note.isBlank() ? null : note);
    }

    private BotReply executeReturnAction(String platform, String action, String idStr, User actor, String note) {
        long id;
        try {
            id = Long.parseLong(idStr.trim());
        } catch (Exception e) {
            return BotReply.textOnly("ID yêu cầu đổi trả không hợp lệ.", true, "INVALID_RETURN_ID");
        }
        ReturnRequest x = returns.findById(id).orElse(null);
        if (x == null) return BotReply.textOnly("❌ Không tìm thấy yêu cầu đổi trả #" + id, true, "RETURN_NOT_FOUND");
        Enums.ReturnStatus target;
        switch (action.toUpperCase(Locale.ROOT)) {
            case "APPROVE", "APPROVED" -> target = Enums.ReturnStatus.APPROVED;
            case "REJECT", "REJECTED" -> target = Enums.ReturnStatus.REJECTED;
            case "REFUND", "REFUNDED" -> target = Enums.ReturnStatus.REFUNDED;
            default -> {
                return BotReply.textOnly("Thao tác đổi trả không hợp lệ: " + action, true, "UNKNOWN_ACTION");
            }
        }
        if (x.status == target) {
            return new BotReply("ℹ️ Yêu cầu #" + x.id + " đã ở trạng thái " + target.name() + ".", returnButtonsFor(x), true, "RETURN_UNCHANGED");
        }
        CustomerOrder o = x.order;
        if (target == Enums.ReturnStatus.REFUNDED) {
            if (x.status != Enums.ReturnStatus.APPROVED) {
                return new BotReply("⚠️ Cần duyệt yêu cầu #" + x.id + " trước khi hoàn tiền.", returnButtonsFor(x), true, "ACTION_REJECTED");
            }
            if (o != null) {
                orderService.restock(o, "Trả hàng " + o.code);
                o.status = Enums.OrderStatus.RETURNED;
                o.paymentStatus = Enums.PaymentStatus.REFUNDED;
                o.timeline.put("RETURNED", LocalDateTime.now());
                if (o.pointsEarned > 0 && o.user != null) {
                    User u = users.findById(o.user.id).orElse(null);
                    if (u != null) {
                        u.points = Math.max(0, u.points - o.pointsEarned);
                        users.save(u);
                        orderService.pointTx(u, -o.pointsEarned, "Thu hồi điểm đơn trả " + o.code);
                    }
                }
                orders.save(o);
            }
        }
        x.status = target;
        if (note != null) x.adminNote = note;
        x.updatedAt = LocalDateTime.now();
        String msg = switch (target) {
            case APPROVED -> "Yêu cầu được duyệt. Vui lòng gửi hàng về shop, phí vận chuyển do ARES chịu.";
            case REJECTED -> "Yêu cầu bị từ chối" + (x.adminNote == null ? "." : ": " + x.adminNote);
            case REFUNDED -> "Đã hoàn " + MailService.vnd(x.refundAmount) + " về phương thức thanh toán ban đầu.";
            default -> "Đang xử lý.";
        };
        if (x.user != null) notify.send(x.user, "ORDER", "Đổi trả đơn " + x.orderCode, msg, "/orders/" + x.orderCode);
        ReturnRequest saved = returns.save(x);
        events.publishEvent(new OrderEvents.ReturnUpdated(saved, msg));
        recordAudit(platform, actor, "/bot/returns/" + target.name().toLowerCase(Locale.ROOT), "Đổi trả #" + saved.id + " (" + saved.orderCode + ") -> " + target.name());
        return new BotReply("✅ Đã cập nhật yêu cầu đổi trả **#" + saved.id + "** (`" + saved.orderCode + "`) → **" + target.name() + "**.\n" + msg,
                returnButtonsFor(saved), true, "RETURN_" + target.name());
    }

    public List<ActionButton> returnButtonsFor(ReturnRequest r) {
        if (r == null || r.id == null) return List.of();
        List<ActionButton> btns = new ArrayList<>();
        if (r.status == Enums.ReturnStatus.PENDING) {
            btns.add(new ActionButton("✅ Duyệt đổi trả", "RET:APPROVE:" + r.id, "SUCCESS"));
            btns.add(new ActionButton("❌ Từ chối", "RET:REJECT:" + r.id, "DANGER"));
        } else if (r.status == Enums.ReturnStatus.APPROVED) {
            btns.add(new ActionButton("💸 Hoàn tiền", "RET:REFUND:" + r.id, "PRIMARY"));
        }
        return btns;
    }

    // ===== Support Tickets (Admin) =====

    private BotReply listOpenTickets() {
        if (tickets == null) return BotReply.textOnly("Module ticket chưa sẵn sàng.", true, "TICKET_UNAVAILABLE");
        var open = tickets.findAllByOrderByUpdatedAtDesc().stream()
                .filter(t -> t.status == Enums.TicketStatus.OPEN)
                .limit(5)
                .toList();
        if (open.isEmpty()) return BotReply.textOnly("✨ Không còn phiếu hỗ trợ nào đang mở (OPEN).", true, "TICKETS_EMPTY");
        StringBuilder sb = new StringBuilder("🎧 Phiếu hỗ trợ đang chờ CSKH (tối đa 5 phiếu):\n\n");
        for (Ticket t : open) {
            String cust = t.user != null ? t.user.fullName : "Khách";
            sb.append("• `").append(t.code).append("` — ").append(cust).append("\n  ").append(trunc(t.subject, 100))
              .append("\n  👉 `/traloi ").append(t.code).append(" <nội dung>`\n");
        }
        return BotReply.textOnly(sb.toString().trim(), true, "TICKETS_LIST");
    }

    private BotReply replyTicketFromBot(String platform, User actor, String argText) {
        if (tickets == null) return BotReply.textOnly("Module ticket chưa sẵn sàng.", true, "TICKET_UNAVAILABLE");
        Matcher m = TICKET_CODE.matcher(argText);
        if (!m.find()) return BotReply.textOnly("Cú pháp: `/traloi HT12345 <nội dung trả lời>`", true, "TICKET_SYNTAX");
        String code = m.group(1).toUpperCase(Locale.ROOT);
        String content = argText.substring(m.end()).trim();
        if (content.isBlank()) return BotReply.textOnly("Vui lòng nhập nội dung trả lời sau mã " + code, true, "TICKET_EMPTY_REPLY");
        Ticket t = tickets.findByCode(code).orElse(null);
        if (t == null) return BotReply.textOnly("❌ Không tìm thấy phiếu hỗ trợ `" + code + "`.", true, "TICKET_NOT_FOUND");
        String staffName = actor != null ? actor.fullName : ("CSKH " + platform);
        TicketMessage msg = new TicketMessage();
        msg.ticket = t;
        msg.fromStaff = true;
        msg.author = "CSKH " + staffName;
        msg.content = content;
        t.messages.add(msg);
        t.status = Enums.TicketStatus.ANSWERED;
        t.updatedAt = LocalDateTime.now();
        Ticket saved = tickets.save(t);
        if (t.user != null) {
            notify.send(t.user, "SYSTEM", "Phiếu " + saved.code + " có phản hồi mới", content, "/support/tickets/" + saved.code);
        }
        events.publishEvent(new OrderEvents.TicketReplied(saved, content));
        recordAudit(platform, actor, "/bot/ticket/reply", "Trả lời phiếu " + saved.code);
        return BotReply.textOnly("✅ Đã trả lời phiếu **" + saved.code + "** và đẩy thông báo tới khách hàng.", true, "TICKET_REPLIED");
    }

    // ===== Inventory (Admin) =====

    private BotReply lookupInventory(String keyword) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        var list = products.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.active))
                .filter(p -> kw.isEmpty()
                        || (p.sku != null && p.sku.toLowerCase(Locale.ROOT).contains(kw))
                        || (p.name != null && p.name.toLowerCase(Locale.ROOT).contains(kw)))
                .sorted(Comparator.comparingInt(p -> p.stock))
                .limit(8)
                .toList();
        if (list.isEmpty()) return BotReply.textOnly("Không tìm thấy sản phẩm khớp `" + keyword + "`.", true, "INV_EMPTY");
        StringBuilder sb = new StringBuilder(kw.isEmpty() ? "📦 8 sản phẩm tồn kho thấp nhất:\n" : "📦 Tồn kho khớp \"" + keyword + "\":\n");
        for (Product p : list) {
            sb.append("• `").append(p.sku == null ? ("#" + p.id) : p.sku).append("` — ")
              .append(p.name).append(" · Tồn: **").append(p.stock).append("** · ").append(MailService.vnd(p.price)).append("\n");
        }
        sb.append("\nNhập thêm hàng: `/nhapkho <SKU> <số lượng>`");
        return BotReply.textOnly(sb.toString().trim(), true, "INV_LOOKUP");
    }

    private BotReply restockBySku(String platform, User actor, String argText) {
        String[] parts = argText.split("\\s+");
        if (parts.length < 2) return BotReply.textOnly("Cú pháp: `/nhapkho <SKU> <số lượng>` (VD: `/nhapkho MGT-001 10`)", true, "INV_SYNTAX");
        String sku = parts[0].trim();
        int qty;
        try {
            qty = Integer.parseInt(parts[1].trim().replace("+", ""));
        } catch (Exception e) {
            return BotReply.textOnly("Số lượng nhập không hợp lệ.", true, "INV_BAD_QTY");
        }
        if (qty <= 0 || qty > 10_000) return BotReply.textOnly("Số lượng nhập phải từ 1 đến 10.000.", true, "INV_BAD_QTY");
        Product p = products.findAll().stream()
                .filter(x -> x.sku != null && x.sku.equalsIgnoreCase(sku))
                .findFirst()
                .orElse(null);
        if (p == null) return BotReply.textOnly("❌ Không tìm thấy sản phẩm có SKU `" + sku + "`.", true, "INV_NOT_FOUND");
        p.stock = p.stock + qty;
        products.save(p);
        if (stockRepo != null) {
            StockMovement mv = new StockMovement();
            mv.productId = p.id;
            mv.productName = p.name;
            mv.delta = qty;
            mv.after = p.stock;
            mv.reason = "Nhập kho nhanh qua Bot " + platform;
            mv.byUser = actor != null ? actor.email : ("BOT_" + platform);
            stockRepo.save(mv);
        }
        if (catalogCache != null) catalogCache.evictPrefix("products:");
        recordAudit(platform, actor, "/bot/inventory/restock", "Nhập +" + qty + " cho SKU " + p.sku + " (tồn mới: " + p.stock + ")");
        return BotReply.textOnly("✅ Đã nhập thêm **+" + qty + "** cho `" + p.sku + "` (" + p.name + "). Tồn mới: **" + p.stock + "**.", true, "INV_RESTOCKED");
    }

    private BotReply lookupOrder(String code, String text, boolean isAdmin, User linkedUser) {
        CustomerOrder o = orders.findByCode(code).orElse(null);
        if (o == null) return BotReply.textOnly("❌ Không tìm thấy đơn hàng `" + code + "`.", isAdmin, "ORDER_NOT_FOUND");
        if (reconciler != null) o = reconciler.reconcileIfPending(o);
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

    private BotReply listPendingOrders() {
        var rawPending = orders.findAllByOrderByCreatedAtDesc().stream()
                .filter(o -> o.status == Enums.OrderStatus.PENDING)
                .limit(5)
                .toList();
        var pending = rawPending.stream()
                .map(o -> reconciler == null ? o : reconciler.reconcileIfPending(o))
                .filter(o -> o.status == Enums.OrderStatus.PENDING)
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
        String msg = buildMetricsBlock("📊 **Thống kê nhanh ARES Toys**");
        return new BotReply(msg, List.of(
                new ActionButton("📋 Xem đơn chờ", "CMD:DONCHO", "PRIMARY"),
                new ActionButton("↩️ Đổi trả", "CMD:DOITRA", "SECONDARY"),
                new ActionButton("🔄 Làm mới", "CMD:STATS", "SECONDARY")
        ), true, "ADMIN_STATS");
    }

    public BotReply buildDailyDigestReply() {
        String msg = buildMetricsBlock("🌙 **BÁO CÁO TỔNG KẾT CUỐI NGÀY ARES TOYS**");
        return new BotReply(msg, List.of(
                new ActionButton("📋 Xem đơn chờ", "CMD:DONCHO", "PRIMARY"),
                new ActionButton("↩️ Đổi trả chờ", "CMD:DOITRA", "SECONDARY"),
                new ActionButton("🎧 Ticket mở", "CMD:TICKETS", "SECONDARY")
        ), true, "DAILY_DIGEST");
    }

    private String buildMetricsBlock(String title) {
        var all = orders.findAllByOrderByCreatedAtDesc();
        LocalDate today = LocalDate.now();
        long todayOrders = 0;
        long todayRev = 0;
        long pending = 0;
        long confirmed = 0;
        long shipping = 0;
        long completedToday = 0;
        for (CustomerOrder o : all) {
            boolean active = o.status != Enums.OrderStatus.CANCELLED && o.status != Enums.OrderStatus.RETURNED;
            if (active && o.createdAt != null && o.createdAt.toLocalDate().equals(today)) {
                todayOrders++;
                todayRev += o.total;
            }
            if (o.status == Enums.OrderStatus.COMPLETED && o.timeline != null && o.timeline.get("COMPLETED") != null
                    && o.timeline.get("COMPLETED").toLocalDate().equals(today)) {
                completedToday++;
            }
            if (o.status == Enums.OrderStatus.PENDING) pending++;
            else if (o.status == Enums.OrderStatus.CONFIRMED) confirmed++;
            else if (o.status == Enums.OrderStatus.SHIPPING) shipping++;
        }
        long pendingReturns = returns.countByStatus(Enums.ReturnStatus.PENDING);
        long openTickets = tickets == null ? 0 : tickets.countByStatus(Enums.TicketStatus.OPEN);
        int lowStock = products.findByActiveTrueAndStockLessThanEqualOrderByStockAsc(AlertService.LOW_STOCK).size();
        return """
                %s (%s)
                • Đơn hôm nay: **%d** đơn (%s) · Hoàn tất hôm nay: **%d**
                • Chờ duyệt (PENDING): **%d**
                • Đã duyệt / Đóng gói: **%d** · Đang giao: **%d**
                • Đổi trả chờ: **%d** · Ticket mở: **%d**
                • Sản phẩm sắp hết (≤5): **%d** · Liên kết bot: **%d**
                """.formatted(title, LocalDateTime.now().format(TIME_FMT), todayOrders, MailService.vnd(todayRev),
                completedToday, pending, confirmed, shipping, pendingReturns, openTickets, lowStock, links.count()).trim();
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
        if (link.notifyOrders == null) link.notifyOrders = true;
        if (link.notifyAuctions == null) link.notifyAuctions = true;
        if (link.notifyAlerts == null) link.notifyAlerts = true;
        links.save(link);
        boolean admin = u.role == Enums.Role.ADMIN || u.role == Enums.Role.STAFF;
        String roleText = admin ? "Quản trị viên (" + u.role + ") — đã mở khoá lệnh duyệt đơn & nhận báo đơn mới" : "Khách hàng — đã bật nhận tiến độ đơn hàng, đấu giá & tra cứu riêng";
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
          .append("• `/xe <từ khoá>` hoặc nhắn tự do — AI tìm mẫu xe & tư vấn\n")
          .append("• `/hotro <nội dung>` — Gửi phiếu hỗ trợ CSKH (sau khi `/link`)\n")
          .append("• `/link <mã 6 số>` — Liên kết tài khoản web ARES để nhận thông báo tự động\n");
        if (isAdmin) {
            sb.append("\n🛠 **Quản trị / Vận hành (Admin):**\n")
              .append("• `/doncho` · `/duyet <mã>` · `/giao <mã>` · `/hoanthanh <mã>` · `/paid <mã>` · `/huy <mã> [lý do]`\n")
              .append("• `/doitra` · `/duyetdoitra <id>` · `/tuchoidoitra <id> [lý do]` · `/hoantien <id>`\n")
              .append("• `/ticket` · `/traloi <mã HT> <nội dung>`\n")
              .append("• `/kho [SKU/tên]` · `/nhapkho <SKU> <sl>` · `/stats`\n");
        }
        return new BotReply(sb.toString().trim(),
                isAdmin ? List.of(
                        new ActionButton("📋 Đơn chờ", "CMD:DONCHO", "PRIMARY"),
                        new ActionButton("↩️ Đổi trả", "CMD:DOITRA", "SECONDARY"),
                        new ActionButton("🎧 Ticket", "CMD:TICKETS", "SECONDARY"),
                        new ActionButton("📊 Thống kê", "CMD:STATS", "SECONDARY")
                ) : List.of(),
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

    public static boolean isAwaitingOnlinePayment(CustomerOrder o) {
        return o != null
                && o.paymentMethod != null
                && o.paymentMethod != Enums.PaymentMethod.COD
                && o.paymentStatus != Enums.PaymentStatus.PAID;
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

    private void recordAudit(String platform, User actor, String path, String summary) {
        if (audits == null) return;
        try {
            AuditLog a = new AuditLog();
            a.actor = actor != null ? actor.email : ("BOT_" + platform);
            a.role = actor != null ? actor.role.name() : "ADMIN";
            a.method = "BOT_" + platform;
            a.path = trunc(path, 200);
            a.status = 200;
            a.summary = trunc(summary, 500);
            audits.save(a);
        } catch (Exception ignored) {}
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

    private String resolvePublicImageUrl(Object raw) {
        if (raw == null) return null;
        String s = String.valueOf(raw).trim();
        if (s.startsWith("https://") || s.startsWith("http://")) return s;
        return null;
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
