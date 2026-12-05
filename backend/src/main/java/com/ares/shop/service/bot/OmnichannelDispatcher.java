package com.ares.shop.service.bot;

import com.ares.shop.model.Auction;
import com.ares.shop.model.BotOutboxJob;
import com.ares.shop.model.ReturnRequest;
import com.ares.shop.model.Ticket;
import com.ares.shop.model.User;
import com.ares.shop.repo.BotOutboxJobRepo;
import com.ares.shop.service.MailService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.MailService;
import com.ares.shop.service.OrderEvents;
import com.ares.shop.service.bot.BotHubTypes.*;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class OmnichannelDispatcher {
    private final Map<String, ChannelAdapter> adapters = new LinkedHashMap<>();
    private final BotConfigService configService;
    private final BotCommandRouter router;
    private final BotChannelLinkRepo links;
    private final BotMessageLogRepo botLogs;
    private final OrderRepo orders;
    private final ExecutorService executor;

    @Autowired(required = false) private BotOutboxJobRepo outbox;
    @Autowired(required = false) private MailService mail;
    @Autowired(required = false) private ZaloBotClient zaloClient;
    @Autowired(required = false) private org.springframework.transaction.PlatformTransactionManager txManager;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(OmnichannelDispatcher.class);
    @Value("${app.bots.polling.enabled:true}") private boolean pollingEnabled = true;
    @Value("${ares.mail.from:}") private String adminAlertEmail = "";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicBoolean lastZaloLoggedIn = new AtomicBoolean(false);
    private volatile int lastDigestDateKey = -1;

    public OmnichannelDispatcher(List<ChannelAdapter> adapterList,
                                 BotConfigService configService,
                                 BotCommandRouter router,
                                 BotChannelLinkRepo links,
                                 BotMessageLogRepo botLogs,
                                 OrderRepo orders,
                                 @Value("${app.bots.async:true}") boolean asyncEnabled) {
        if (adapterList != null) {
            adapterList.forEach(a -> adapters.put(a.platform().toUpperCase(Locale.ROOT), a));
        }
        this.configService = configService;
        this.router = router;
        this.links = links;
        this.botLogs = botLogs;
        this.orders = orders;
        this.executor = asyncEnabled ? Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "ares-bot-dispatch");
            t.setDaemon(true);
            return t;
        }) : null;
    }

    @PreDestroy
    public void shutdown() {
        if (executor != null) executor.shutdown();
    }

    static boolean isOnlineGateway(CustomerOrder o) {
        return o != null && o.paymentMethod != null && (
                o.paymentMethod == Enums.PaymentMethod.ZALOPAY
                        || o.paymentMethod == Enums.PaymentMethod.ONEPAY
                        || o.paymentMethod == Enums.PaymentMethod.VNPAY
                        || o.paymentMethod == Enums.PaymentMethod.MOMO
        );
    }

    static boolean isUnpaidOnlineGateway(CustomerOrder o) {
        return isOnlineGateway(o) && o.paymentStatus != Enums.PaymentStatus.PAID;
    }

    @EventListener
    public void onOrderPlaced(OrderEvents.OrderPlaced e) {
        CustomerOrder o = e.order();
        if (o == null) return;
        if (isUnpaidOnlineGateway(o)) return;
        BotHubConfig cfg = configService.load();
        if (!cfg.notifyAdminNewOrder) return;
        BotReply reply = new BotReply(
                "🔔 **ĐƠN HÀNG MỚI (#" + o.code + ")**\n\n" + router.formatOrderSummary(o, true),
                router.adminButtonsFor(o),
                true,
                "NEW_ORDER"
        );
        afterCommit(() -> broadcastToAdmins(reply, "NEW_ORDER"));
    }

    @EventListener
    public void onPaymentConfirmed(OrderEvents.PaymentConfirmed e) {
        CustomerOrder o = e.order();
        if (o == null) return;
        BotHubConfig cfg = configService.load();
        if (cfg.notifyAdminPaid || (cfg.notifyAdminNewOrder && isOnlineGateway(o))) {
            BotReply adminMsg = new BotReply(
                    "💰 **ĐÃ NHẬN THANH TOÁN (" + safe(e.provider()) + ")**\n"
                            + "Mã GD: `" + safe(e.externalId()) + "`\n\n"
                            + router.formatOrderSummary(o, true),
                    router.adminButtonsFor(o),
                    true,
                    "PAYMENT_CONFIRMED"
            );
            afterCommit(() -> broadcastToAdmins(adminMsg, "PAYMENT_CONFIRMED"));
        }
        if (cfg.notifyCustomerProgress && o.user != null) {
            BotReply custMsg = BotReply.textOnly(
                    "✅ Thanh toán đơn **" + o.code + "** (" + MailService.vnd(o.total) + ") đã được xác nhận qua " + safe(e.provider()) + ".\n"
                            + "Shop sẽ sớm xác nhận và đóng gói giao đến bạn.",
                    false,
                    "CUSTOMER_PAID"
            );
            Long uid = o.user.id;
            afterCommit(() -> notifyUserLinks(uid, custMsg, "CUSTOMER_PAID"));
        }
    }

    @EventListener
    public void onOrderStatusChanged(OrderEvents.OrderStatusChanged e) {
        CustomerOrder o = e.order();
        if (o == null || o.user == null) return;
        BotHubConfig cfg = configService.load();
        if (!cfg.notifyCustomerProgress) return;
        Enums.OrderStatus st;
        try {
            st = Enums.OrderStatus.valueOf(e.to());
        } catch (Exception ex) {
            return;
        }
        String text = switch (st) {
            case CONFIRMED -> "✅ Đơn **" + o.code + "** đã được shop duyệt và đang đóng gói.";
            case SHIPPING -> "🚚 Đơn **" + o.code + "** đã bàn giao cho đơn vị vận chuyển.";
            case COMPLETED -> "🏁 Đơn **" + o.code + "** đã giao thành công. Cảm ơn bạn đã ủng hộ ARES Toys!";
            case CANCELLED -> "❌ Đơn **" + o.code + "** đã được huỷ." + (o.cancelReason == null ? "" : " Lý do: " + o.cancelReason);
            default -> "📦 Cập nhật đơn **" + o.code + "**: " + BotCommandRouter.statusVi(st);
        };
        Long uid = o.user.id;
        afterCommit(() -> notifyUserLinks(uid, BotReply.textOnly(text, false, "ORDER_" + st.name()), "ORDER_" + st.name()));
    }

    public void notifyLowStock(Product p) {
        if (p == null) return;
        BotHubConfig cfg = configService.load();
        if (!cfg.notifyAdminLowStock) return;
        BotReply msg = BotReply.textOnly(
                "⚠️ **Cảnh báo tồn kho thấp**\n• Sản phẩm: " + p.name + "\n• SKU: `" + p.sku + "`\n• Còn lại: **" + p.stock + "** sản phẩm",
                true,
                "LOW_STOCK"
        );
        runAsync(() -> broadcastToAdmins(msg, "LOW_STOCK"));
    }

    public List<Map<String, Object>> statusList() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (String p : List.of("TELEGRAM", "DISCORD", "ZALO")) {
            ChannelAdapter a = adapters.get(p);
            if (a != null) list.add(a.runtimeStatus());
        }
        return list;
    }

    public Map<String, Object> testPlatform(String platform, String chatId, String mode) {
        String key = BotCommandRouter.normalizePlatform(platform);
        ChannelAdapter adapter = adapters.get(key);
        if (adapter == null) return Map.of("ok", false, "error", "Không hỗ trợ nền tảng: " + key);
        BotReply reply;
        if ("SAMPLE_ORDER".equalsIgnoreCase(mode)) {
            CustomerOrder sample = orders.findAllByOrderByCreatedAtDesc().stream()
                    .filter(o -> o.status == Enums.OrderStatus.PENDING)
                    .findFirst()
                    .orElseGet(() -> orders.findAllByOrderByCreatedAtDesc().stream().findFirst().orElse(null));
            if (sample != null) {
                reply = router.buildSampleOrderCard(sample);
            } else {
                reply = new BotReply("🔔 **ĐƠN MẪU TEST**\nChưa có đơn hàng trong DB, bấm thử nút bên dưới:", router.adminButtonsFor(new CustomerOrder()), true, "SAMPLE_ORDER");
            }
        } else {
            reply = BotReply.textOnly("✅ Kết nối bot **" + key + "** với **ARES Toys** thành công! Bạn có thể nhắn `/help`, `/tra <mã đơn>`, hoặc `/stats` ngay tại đây.", true, "PING");
        }
        return adapter.testSend(chatId, reply);
    }

    @EventListener
    public void onReturnRequested(OrderEvents.ReturnRequested ev) {
        ReturnRequest req = ev.request();
        if (req == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (cfg.notifyAdminReturn) {
                BotReply adminMsg = new BotReply(
                        "↩️ **YÊU CẦU ĐỔI TRẢ #" + req.id + "**\n"
                                + "• Mã đơn: `" + safe(req.orderCode) + "`\n"
                                + "• Khách: " + safe(req.customerName) + "\n"
                                + "• Loại: **" + safe(req.kind) + "**\n"
                                + "• Lý do: " + safe(req.reason) + "\n"
                                + "• Hoàn dự kiến: **" + String.format("%,d", req.refundAmount) + " đ**",
                        router.returnButtonsFor(req),
                        true,
                        "RETURN_REQUESTED"
                );
                broadcastToAdmins(adminMsg, "RETURN_REQUESTED");
            }
            if (cfg.notifyCustomerProgress && req.user != null) {
                BotReply custMsg = BotReply.textOnly(
                        "↩️ **ARES Toys** đã tiếp nhận yêu cầu đổi trả **#" + req.id + "** cho đơn `" + safe(req.orderCode)
                                + "`. Shop sẽ xem xét và phản hồi sớm!",
                        false,
                        "RETURN_REQUESTED"
                );
                notifyUserLinks(req.user.id, custMsg, "RETURN_REQUESTED", "ORDERS");
            }
        });
    }

    @EventListener
    public void onReturnUpdated(OrderEvents.ReturnUpdated ev) {
        ReturnRequest req = ev.request();
        if (req == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (cfg.notifyCustomerProgress && req.user != null) {
                String msg = (ev.message() == null || ev.message().isBlank())
                        ? ("Cập nhật yêu cầu đổi trả #" + req.id + ": " + req.status)
                        : ev.message();
                BotReply custMsg = BotReply.textOnly(
                        "↩️ **Cập nhật đổi trả #" + req.id + "** (đơn `" + safe(req.orderCode) + "`)\n"
                                + "• Trạng thái: **" + req.status + "**\n• " + msg,
                        false,
                        "RETURN_UPDATED"
                );
                notifyUserLinks(req.user.id, custMsg, "RETURN_UPDATED", "ORDERS");
            }
        });
    }

    @EventListener
    public void onTicketCreated(OrderEvents.TicketCreated ev) {
        Ticket t = ev.ticket();
        if (t == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (!cfg.notifyAdminTicket) return;
            String snippet = ev.firstMessage() == null ? "" : ev.firstMessage().trim();
            if (snippet.length() > 300) snippet = snippet.substring(0, 300) + "...";
            String ordLine = (t.orderCode == null || t.orderCode.isBlank()) ? "" : ("\n• Đơn liên quan: `" + t.orderCode + "`");
            BotReply adminMsg = BotReply.textOnly(
                    "🎫 **PHIẾU HỖ TRỢ MỚI `" + safe(t.code) + "`**\n"
                            + "• Tiêu đề: **" + safe(t.subject) + "**\n"
                            + "• Nhóm: " + safe(t.category)
                            + ordLine
                            + (snippet.isBlank() ? "" : ("\n• Nội dung: " + snippet))
                            + "\n\n👉 Nhắn `/traloi " + safe(t.code) + " <nội dung>` để phản hồi nhanh.",
                    true,
                    "TICKET_CREATED"
            );
            broadcastToAdmins(adminMsg, "TICKET_CREATED");
        });
    }

    @EventListener
    public void onTicketReplied(OrderEvents.TicketReplied ev) {
        Ticket t = ev.ticket();
        if (t == null || t.user == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (!cfg.notifyCustomerProgress) return;
            String body = ev.replyContent() == null ? "" : ev.replyContent().trim();
            BotReply custMsg = BotReply.textOnly(
                    "💬 **Phản hồi hỗ trợ `" + safe(t.code) + "`**\n"
                            + "• Chủ đề: " + safe(t.subject) + "\n"
                            + "• Nội dung: " + body,
                    false,
                    "TICKET_REPLIED"
            );
            notifyUserLinks(t.user.id, custMsg, "TICKET_REPLIED", "ORDERS");
        });
    }

    @EventListener
    public void onAuctionOutbid(OrderEvents.AuctionOutbid ev) {
        Auction a = ev.auction();
        User u = ev.outbidUser();
        if (a == null || u == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (!cfg.notifyCustomerAuction) return;
            String img = (a.images != null && !a.images.isEmpty()) ? a.images.get(0) : null;
            BotReply custMsg = BotReply.withImage(
                    "🔨 **Bạn vừa bị vượt giá đấu giá!**\n"
                            + "• Phiên: **" + safe(a.title) + "** (#" + a.id + ")\n"
                            + "• Giá cao nhất mới: **" + String.format("%,d", ev.newAmount()) + " đ**\n"
                            + "👉 Vào trang Đấu giá ngay nếu muốn đặt giá tiếp!",
                    img,
                    List.of(),
                    false,
                    "AUCTION_OUTBID"
            );
            notifyUserLinks(u.id, custMsg, "AUCTION_OUTBID", "AUCTIONS");
        });
    }

    @EventListener
    public void onAuctionWon(OrderEvents.AuctionWon ev) {
        Auction a = ev.auction();
        User winner = ev.winner();
        if (a == null || winner == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (!cfg.notifyCustomerAuction) return;
            String img = (a.images != null && !a.images.isEmpty()) ? a.images.get(0) : null;
            BotReply custMsg = BotReply.withImage(
                    "🏆 **CHÚC MỪNG BẠN ĐÃ THẮNG ĐẤU GIÁ!**\n"
                            + "• Xe: **" + safe(a.title) + "**\n"
                            + "• Giá chốt: **" + String.format("%,d", ev.amount()) + " đ**\n"
                            + "• Mã đơn tự động: `" + safe(ev.orderCode()) + "`\n"
                            + "👉 Nhắn `/tra " + safe(ev.orderCode()) + "` hoặc vào mục Đơn hàng để thanh toán.",
                    img,
                    List.of(),
                    false,
                    "AUCTION_WON"
            );
            notifyUserLinks(winner.id, custMsg, "AUCTION_WON", "AUCTIONS");
        });
    }

    @EventListener
    public void onCustomerWatchAlert(OrderEvents.CustomerWatchAlert ev) {
        User u = ev.user();
        if (u == null) return;
        afterCommit(() -> {
            BotHubConfig cfg = configService.load();
            if (!cfg.notifyCustomerAlerts) return;
            BotReply custMsg = BotReply.textOnly(
                    "🔔 **" + safe(ev.title()) + "**\n" + safe(ev.body()),
                    false,
                    "WATCH_ALERT"
            );
            notifyUserLinks(u.id, custMsg, "WATCH_ALERT", "ALERTS");
        });
    }

    @Scheduled(fixedDelay = 15_000)
    public void processOutboxRetries() {
        if (!pollingEnabled || outbox == null) return;
        try {
            List<BotOutboxJob> due = outbox.findTop50ByStatusAndNextRetryAtLessThanEqualOrderByIdAsc(
                    "PENDING", LocalDateTime.now());
            for (BotOutboxJob job : due) {
                attemptOutboxJob(job);
            }
        } catch (Exception ignored) {}
    }

    public Map<String, Object> retryJob(Long id) {
        if (outbox == null) return Map.of("ok", false, "error", "Outbox chưa sẵn sàng");
        BotOutboxJob job = outbox.findById(id).orElse(null);
        if (job == null) return Map.of("ok", false, "error", "Không tìm thấy Outbox job #" + id);
        if ("FAILED".equalsIgnoreCase(job.status)) {
            job.status = "PENDING";
            job.attempts = 0;
        }
        boolean ok = attemptOutboxJob(job);
        return Map.of("ok", ok, "job", job);
    }

    @Scheduled(cron = "0 0 * * * *")
    public void scheduledDailyDigest() {
        if (!pollingEnabled) return;
        BotHubConfig cfg = configService.load();
        if (!cfg.dailyDigestEnabled) return;
        LocalDateTime now = LocalDateTime.now();
        if (now.getHour() != cfg.dailyDigestHour) return;
        int dayKey = now.getYear() * 1000 + now.getDayOfYear();
        if (lastDigestDateKey == dayKey) return;
        lastDigestDateKey = dayKey;
        BotReply digest = router.buildDailyDigestReply();
        broadcastToAdmins(digest, "DAILY_DIGEST");
    }

    public Map<String, Object> sendDailyDigestNow() {
        BotReply digest = router.buildDailyDigestReply();
        int sent = broadcastToAdmins(digest, "DAILY_DIGEST");
        return Map.of("ok", true, "delivered", sent, "text", digest.text());
    }

    @Scheduled(fixedDelay = 60_000)
    public void monitorZaloQrSession() {
        if (!pollingEnabled || zaloClient == null) return;
        try {
            BotHubConfig cfg = configService.load();
            if (!cfg.zalo.enabled || "BOT_API".equalsIgnoreCase(cfg.zalo.mode)) {
                lastZaloLoggedIn.set(false);
                return;
            }
            Map<String, Object> qr = zaloClient.qrStatus();
            boolean nowLoggedIn = Boolean.TRUE.equals(qr.get("loggedIn"));
            boolean wasLoggedIn = lastZaloLoggedIn.getAndSet(nowLoggedIn);
            if (wasLoggedIn && !nowLoggedIn && cfg.alertZaloSessionDrop) {
                String err = String.valueOf(qr.getOrDefault("lastError", "Phiên Zalo QR đã bị đăng xuất"));
                BotReply alert = BotReply.textOnly(
                        "🚨 **CẢNH BÁO ZALO QR MẤT KẾT NỐI**\n"
                                + "• Trạng thái: Phiên đăng nhập Zalo cá nhân vừa bị ngắt.\n"
                                + "• Chi tiết: " + err + "\n"
                                + "👉 Vui lòng mở **Admin → Cấu hình Bot Đa Kênh** để quét lại mã QR.",
                        true,
                        "ZALO_SESSION_DROP"
                );
                broadcastToAdminsSkippingPlatform(alert, "ZALO_SESSION_DROP", "ZALO");
                if (mail != null && mail.configured() && adminAlertEmail != null && !adminAlertEmail.isBlank()) {
                    mail.send(adminAlertEmail, "[ARES Bots] Cảnh báo Zalo QR vừa mất phiên đăng nhập", "ZALO_SESSION_DROP", alert.text());
                }
            }
        } catch (Exception ignored) {}
    }

    private int broadcastToAdmins(BotReply reply, String kind) {
        return broadcastToAdminsSkippingPlatform(reply, kind, null);
    }

    private int broadcastToAdminsSkippingPlatform(BotReply reply, String kind, String skipPlatform) {
        BotHubConfig cfg = configService.load();
        int delivered = 0;
        for (ChannelAdapter adapter : adapters.values()) {
            if (skipPlatform != null && skipPlatform.equalsIgnoreCase(adapter.platform())) continue;
            if (!adapter.isConfigured()) continue;
            PlatformConfig pc = configService.platformConfig(cfg, adapter.platform());
            Set<String> targets = new LinkedHashSet<>(configService.adminIds(pc));
            if (targets.isEmpty()) {
                links.findAllByOrderByLinkedAtDesc().stream()
                        .filter(l -> adapter.platform().equalsIgnoreCase(l.platform)
                                && l.user != null && !l.user.locked
                                && (l.user.role == Enums.Role.ADMIN || l.user.role == Enums.Role.STAFF))
                        .map(l -> l.chatId)
                        .filter(id -> id != null && !id.isBlank())
                        .forEach(targets::add);
            }
            for (String target : targets) {
                if (deliver(adapter, "ADMIN", target, reply, kind)) delivered++;
            }
        }
        return delivered;
    }

    private void notifyUserLinks(Long userId, BotReply reply, String kind) {
        notifyUserLinks(userId, reply, kind, "ORDERS");
    }

    private void notifyUserLinks(Long userId, BotReply reply, String kind, String prefType) {
        if (userId == null) return;
        for (BotChannelLink link : links.findByUserIdOrderByLinkedAtDesc(userId)) {
            if (!allowsPref(link, prefType)) continue;
            ChannelAdapter adapter = adapters.get(BotCommandRouter.normalizePlatform(link.platform));
            if (adapter == null || !adapter.isConfigured()) continue;
            deliver(adapter, "CUSTOMER", link.chatId, reply, kind);
        }
    }

    private boolean allowsPref(BotChannelLink link, String prefType) {
        if ("AUCTIONS".equalsIgnoreCase(prefType)) return link.notifyAuctions == null || link.notifyAuctions;
        if ("ALERTS".equalsIgnoreCase(prefType)) return link.notifyAlerts == null || link.notifyAlerts;
        return link.notifyOrders == null || link.notifyOrders;
    }

    private boolean deliver(ChannelAdapter adapter, String role, String chatId, BotReply reply, String kind) {
        BotOutboxJob job = null;
        if (outbox != null) {
            try {
                job = new BotOutboxJob();
                job.platform = adapter.platform();
                job.chatId = chatId;
                job.actorRole = role;
                job.kind = kind;
                job.text = reply.text() != null && reply.text().length() > 3900 ? reply.text().substring(0, 3900) : reply.text();
                job.imageUrl = reply.imageUrl();
                job.buttonsJson = serializeButtons(reply.buttons());
                job.status = "PENDING";
                job.attempts = 0;
                job.maxAttempts = 3;
                job.nextRetryAt = LocalDateTime.now();
                job = outbox.save(job);
            } catch (Exception ignored) { job = null; }
        }
        if (job != null) {
            return attemptOutboxJob(job, adapter, reply);
        }
        boolean sent = adapter.sendReply(chatId, reply);
        if (sent) recordBroadcast(adapter.platform(), role, chatId, reply.text(), kind);
        return sent;
    }

    private boolean attemptOutboxJob(BotOutboxJob job) {
        ChannelAdapter adapter = adapters.get(BotCommandRouter.normalizePlatform(job.platform));
        List<BotHubTypes.ActionButton> buttons = deserializeButtons(job.buttonsJson);
        BotReply reply = new BotReply(job.text, buttons, "ADMIN".equalsIgnoreCase(job.actorRole), job.kind, job.imageUrl);
        return attemptOutboxJob(job, adapter, reply);
    }

    private boolean attemptOutboxJob(BotOutboxJob job, ChannelAdapter adapter, BotReply reply) {
        if (adapter == null || !adapter.isConfigured()) {
            markJobFailedAttempt(job, "Nền tảng " + job.platform + " chưa sẵn sàng");
            return false;
        }
        boolean sent = false;
        String errMsg = null;
        try {
            sent = adapter.sendReply(job.chatId, reply);
            if (!sent) errMsg = "Adapter từ chối gửi (" + job.platform + ")";
        } catch (Exception e) {
            errMsg = e.getMessage();
        }
        if (sent) {
            job.attempts = job.attempts + 1;
            job.status = "SENT";
            job.sentAt = LocalDateTime.now();
            job.nextRetryAt = null;
            job.lastError = null;
            if (outbox != null) outbox.save(job);
            recordBroadcast(adapter.platform(), job.actorRole, job.chatId, reply.text(), job.kind);
            return true;
        }
        markJobFailedAttempt(job, errMsg);
        return false;
    }

    private void markJobFailedAttempt(BotOutboxJob job, String err) {
        job.attempts = job.attempts + 1;
        job.lastError = err != null && err.length() > 480 ? err.substring(0, 480) : err;
        int[] delays = {10, 30, 120};
        if (job.attempts >= job.maxAttempts) {
            job.status = "FAILED";
            job.nextRetryAt = null;
        } else {
            int sec = delays[Math.min(Math.max(0, job.attempts - 1), delays.length - 1)];
            job.status = "PENDING";
            job.nextRetryAt = LocalDateTime.now().plusSeconds(sec);
        }
        if (outbox != null) outbox.save(job);
    }

    private String serializeButtons(List<BotHubTypes.ActionButton> buttons) {
        if (buttons == null || buttons.isEmpty()) return null;
        try { return objectMapper.writeValueAsString(buttons); }
        catch (Exception e) { return null; }
    }

    private List<BotHubTypes.ActionButton> deserializeButtons(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); }
        catch (Exception e) { return List.of(); }
    }

    private void recordBroadcast(String platform, String role, String chatId, String text, String kind) {
        try {
            BotMessageLog entry = new BotMessageLog();
            entry.platform = platform;
            entry.direction = "BROADCAST";
            entry.actorRole = role;
            entry.chatId = chatId;
            entry.senderName = "ARES Dispatch";
            entry.messageText = text != null && text.length() > 3900 ? text.substring(0, 3900) : text;
            entry.actionTaken = kind;
            botLogs.save(entry);
        } catch (Exception ignored) {}
    }

    private void afterCommit(Runnable r) {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    if (executor != null) {
                        runAsync(r);
                    } else if (txManager != null) {
                        var tpl = new org.springframework.transaction.support.TransactionTemplate(txManager);
                        tpl.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                        try {
                            tpl.executeWithoutResult(status -> r.run());
                        } catch (Exception ex) {
                            log.warn("Bot dispatch afterCommit failed: {}", ex.getMessage());
                        }
                    } else {
                        runAsync(r);
                    }
                }
            });
        } else {
            runAsync(r);
        }
    }

    private void runAsync(Runnable r) {
        if (executor != null) {
            executor.execute(() -> {
                try { r.run(); } catch (Exception ex) { log.warn("Bot dispatch async failed: {}", ex.getMessage()); }
            });
        } else {
            try { r.run(); } catch (Exception ex) { log.warn("Bot dispatch sync failed: {}", ex.getMessage()); }
        }
    }

    private static String safe(String s) { return s == null || s.isBlank() ? "ARES" : s; }
}
