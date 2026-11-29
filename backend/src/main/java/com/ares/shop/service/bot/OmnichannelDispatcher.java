package com.ares.shop.service.bot;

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

    @EventListener
    public void onOrderPlaced(OrderEvents.OrderPlaced e) {
        CustomerOrder o = e.order();
        if (o == null) return;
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
        if (cfg.notifyAdminPaid) {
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

    private void broadcastToAdmins(BotReply reply, String kind) {
        BotHubConfig cfg = configService.load();
        for (ChannelAdapter adapter : adapters.values()) {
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
                boolean sent = adapter.sendReply(target, reply);
                if (sent) recordBroadcast(adapter.platform(), "ADMIN", target, reply.text(), kind);
            }
        }
    }

    private void notifyUserLinks(Long userId, BotReply reply, String kind) {
        if (userId == null) return;
        for (BotChannelLink link : links.findByUserIdOrderByLinkedAtDesc(userId)) {
            ChannelAdapter adapter = adapters.get(BotCommandRouter.normalizePlatform(link.platform));
            if (adapter == null || !adapter.isConfigured()) continue;
            boolean sent = adapter.sendReply(link.chatId, reply);
            if (sent) recordBroadcast(adapter.platform(), "CUSTOMER", link.chatId, reply.text(), kind);
        }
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
                    runAsync(r);
                }
            });
        } else {
            runAsync(r);
        }
    }

    private void runAsync(Runnable r) {
        if (executor != null) {
            executor.execute(() -> {
                try { r.run(); } catch (Exception ignored) {}
            });
        } else {
            try { r.run(); } catch (Exception ignored) {}
        }
    }

    private static String safe(String s) { return s == null || s.isBlank() ? "ARES" : s; }
}
