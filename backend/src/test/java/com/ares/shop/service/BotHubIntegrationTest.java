package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.bot.*;
import com.ares.shop.service.bot.BotHubTypes.*;
import com.ares.shop.service.payment.PaymentConfirmationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class BotHubIntegrationTest {
    @Autowired BotCommandRouter router;
    @Autowired BotConfigService configService;
    @Autowired ZaloBotClient zaloClient;
    @Autowired BotChannelLinkRepo links;
    @Autowired UserRepo users;
    @Autowired OrderRepo orders;
    @Autowired TicketRepo tickets;
    @Autowired ReturnRepo returns;
    @Autowired ProductRepo products;
    @Autowired StockRepo stocks;
    @Autowired AuditRepo audits;
    @Autowired BotOutboxJobRepo outboxJobs;
    @Autowired OmnichannelDispatcher dispatcher;
    @Autowired PaymentConfirmationService paymentConfirm;

    private CustomerOrder sampleOrder(User owner, String code) {
        CustomerOrder o = new CustomerOrder();
        o.code = code;
        o.user = owner;
        o.buyerName = owner.fullName;
        o.phone = "0901234567";
        o.email = owner.email;
        o.shippingAddress = "123 Lê Lợi, Q1, TP.HCM";
        o.paymentMethod = Enums.PaymentMethod.COD;
        o.paymentStatus = Enums.PaymentStatus.UNPAID;
        o.status = Enums.OrderStatus.PENDING;
        o.subtotal = 450_000;
        o.total = 450_000;
        return orders.save(o);
    }

    @Test
    void roleSeparationCustomerLookupAndAdminApprovalFlow() {
        User customer = new User();
        customer.email = "botcust@example.com";
        customer.fullName = "Khách Test Bot";
        customer.phone = "0901234567";
        customer.role = Enums.Role.USER;
        customer = users.save(customer);

        User admin = new User();
        admin.email = "botadmin@example.com";
        admin.fullName = "Admin Test Bot";
        admin.role = Enums.Role.ADMIN;
        admin = users.save(admin);

        CustomerOrder o = sampleOrder(customer, "TS26112999880001");

        // 1. Unlinked customer cannot run /duyet or /stats
        BotReply denied = router.handle(new IncomingBotMessage("ZALO", "z-cust-1", "z-cust-1", "Guest", "/duyet " + o.code, null, false));
        assertFalse(denied.adminResponse());
        assertEquals("DENIED", denied.actionTaken());
        assertEquals(Enums.OrderStatus.PENDING, orders.findByCode(o.code).orElseThrow().status);

        // 2. Unlinked customer lookup hides private totals until phone verified
        BotReply masked = router.handle(new IncomingBotMessage("ZALO", "z-cust-1", "z-cust-1", "Guest", "/tra " + o.code, null, false));
        assertFalse(masked.text().contains("123 Lê Lợi"));
        BotReply withPhone = router.handle(new IncomingBotMessage("ZALO", "z-cust-1", "z-cust-1", "Guest", "/tra " + o.code + " 0901234567", null, false));
        assertTrue(withPhone.text().contains("450.000"));

        // 3. Customer links ZALO via OTP code -> sees own order via /don, still denied admin commands
        String custCode = String.valueOf(configService.createPairingCode(customer).get("code"));
        BotReply linkedCust = router.handle(new IncomingBotMessage("ZALO", "z-cust-1", "z-cust-1", "Khách Zalo", "/link " + custCode, null, false));
        assertFalse(linkedCust.adminResponse());
        assertEquals("LINK_SUCCESS", linkedCust.actionTaken());
        assertTrue(router.handle(new IncomingBotMessage("ZALO", "z-cust-1", "z-cust-1", "Khách Zalo", "/don", null, false)).text().contains(o.code));
        assertEquals("DENIED", router.handle(new IncomingBotMessage("ZALO", "z-cust-1", "z-cust-1", "Khách Zalo", "/stats", null, false)).actionTaken());

        // 4. Admin links TELEGRAM via OTP code -> unlocks /doncho, inline approval, and /paid
        String adminCode = String.valueOf(configService.createPairingCode(admin).get("code"));
        BotReply linkedAdmin = router.handle(new IncomingBotMessage("TELEGRAM", "tg-adm-1", "tg-adm-1", "Boss", "/link " + adminCode, null, false));
        assertTrue(linkedAdmin.adminResponse());
        assertEquals("LINK_SUCCESS", linkedAdmin.actionTaken());

        BotReply pendingList = router.handle(new IncomingBotMessage("TELEGRAM", "tg-adm-1", "tg-adm-1", "Boss", "/doncho", null, false));
        assertTrue(pendingList.text().contains(o.code));
        assertFalse(pendingList.buttons().isEmpty());

        // Approve order via inline callback button
        BotReply confirmed = router.handle(new IncomingBotMessage("TELEGRAM", "tg-adm-1", "tg-adm-1", "Boss", "", "ORD:CONFIRM:" + o.code, false));
        assertTrue(confirmed.adminResponse());
        assertEquals(Enums.OrderStatus.CONFIRMED, orders.findByCode(o.code).orElseThrow().status);

        // Mark paid via Discord admin channel whitelist
        configService.saveFromAdmin(Map.of("discord", Map.of("adminChatIds", "dc-ops-room")));
        BotReply paid = router.handle(new IncomingBotMessage("DISCORD", "dc-ops-room", "dc-user-9", "Staff Discord", "/paid " + o.code, null, false));
        assertTrue(paid.adminResponse());
        assertEquals(Enums.PaymentStatus.PAID, orders.findByCode(o.code).orElseThrow().paymentStatus);

        // Zalo formatter renders quick commands for buttons
        String zaloFormatted = ZaloBotClient.formatZaloText(confirmed);
        assertTrue(zaloFormatted.contains("/giao " + o.code));
    }

    @Test
    void configServiceMasksAndPreservesTokens() {
        configService.saveFromAdmin(Map.of(
                "zalo", Map.of("enabled", true, "token", "zalo-secret-token-123456", "adminChatIds", "z1,z2")
        ));
        Map<String, Object> view = configService.maskedView();
        @SuppressWarnings("unchecked")
        Map<String, Object> zalo = (Map<String, Object>) view.get("zalo");
        assertEquals(true, zalo.get("enabled"));
        assertEquals(true, zalo.get("hasToken"));
        assertFalse(String.valueOf(zalo.get("tokenPreview")).contains("secret-token"));

        // Saving with blank token preserves existing secret
        configService.saveFromAdmin(Map.of("zalo", Map.of("enabled", true, "token", "")));
        assertEquals("zalo-secret-token-123456", configService.load().zalo.token);

        // clearToken wipes secret
        configService.saveFromAdmin(Map.of("zalo", Map.of("clearToken", true, "enabled", false)));
        assertEquals("", configService.load().zalo.token);
    }

    @Test
    void personalZaloEventRoutesLookupAndAdminCommands() throws Exception {
        User u = new User();
        u.email = "personalzalo@example.com";
        u.fullName = "Zalo Personal Test";
        u.phone = "0988777666";
        u = users.save(u);
        CustomerOrder o = sampleOrder(u, "TS26112999880002");

        configService.saveFromAdmin(Map.of("zalo", Map.of("enabled", true, "mode", "PERSONAL_QR", "adminChatIds", "z-adm-room")));
        var mapper = new ObjectMapper();

        // Customer DM lookup
        var custEvt = mapper.readTree("{\"chatId\":\"z-user-42\",\"externalUserId\":\"z-user-42\",\"senderName\":\"Minh\",\"text\":\"/tra " + o.code + " 0901234567\"}");
        BotReply custReply = zaloClient.handlePersonalEvent(custEvt);
        assertNotNull(custReply);
        assertFalse(custReply.adminResponse());
        assertTrue(custReply.text().contains(o.code));

        // Admin room approves order via Zalo personal message
        var admEvt = mapper.readTree("{\"chatId\":\"z-adm-room\",\"externalUserId\":\"z-adm-uid\",\"senderName\":\"Chủ Shop\",\"text\":\"/duyet " + o.code + "\"}");
        BotReply admReply = zaloClient.handlePersonalEvent(admEvt);
        assertNotNull(admReply);
        assertTrue(admReply.adminResponse());
        assertEquals(Enums.OrderStatus.CONFIRMED, orders.findByCode(o.code).orElseThrow().status);
    }

    @Test
    void customerSupportAndAdminReturnInventoryAuditFlow() {
        User customer = new User();
        customer.email = "botops-cust@example.com";
        customer.fullName = "Khách Nghiệp Vụ";
        customer.role = Enums.Role.USER;
        customer = users.save(customer);

        User admin = new User();
        admin.email = "botops-adm@example.com";
        admin.fullName = "Admin Nghiệp Vụ";
        admin.role = Enums.Role.ADMIN;
        admin = users.save(admin);

        Product p = new Product();
        p.name = "Porsche 911 GT3 Bot Test";
        p.sku = "BOT-TEST-01";
        p.price = 290_000;
        p.stock = 2;
        p = products.save(p);

        CustomerOrder o = sampleOrder(customer, "TS26112999880009");

        ReturnRequest rr = new ReturnRequest();
        rr.order = o;
        rr.orderCode = o.code;
        rr.user = customer;
        rr.customerName = customer.fullName;
        rr.kind = "REFUND";
        rr.reason = "Lỗi bánh xe";
        rr.refundAmount = 290_000;
        rr.status = Enums.ReturnStatus.PENDING;
        rr = returns.save(rr);

        // Link both accounts
        String cCode = String.valueOf(configService.createPairingCode(customer).get("code"));
        router.handle(new IncomingBotMessage("ZALO", "z-ops-cust", "z-ops-cust", "Khách", "/link " + cCode, null, false));
        String aCode = String.valueOf(configService.createPairingCode(admin).get("code"));
        router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/link " + aCode, null, false));

        // 1. Customer opens support ticket via /hotro
        BotReply ticketRes = router.handle(new IncomingBotMessage("ZALO", "z-ops-cust", "z-ops-cust", "Khách", "/hotro Cần hỗ trợ đơn hàng", null, false));
        assertFalse(ticketRes.adminResponse());
        assertEquals("TICKET_CREATED", ticketRes.actionTaken());
        Ticket createdTicket = tickets.findByUserIdOrderByUpdatedAtDesc(customer.id).get(0);

        // Admin views tickets and replies
        BotReply admTickets = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/ticket", null, false));
        assertTrue(admTickets.adminResponse());
        assertTrue(admTickets.text().contains(createdTicket.code));

        BotReply admReplied = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/traloi " + createdTicket.code + " Đã kiểm tra xong", null, false));
        assertTrue(admReplied.adminResponse());
        assertEquals("TICKET_REPLIED", admReplied.actionTaken());
        assertEquals(Enums.TicketStatus.ANSWERED, tickets.findByCode(createdTicket.code).orElseThrow().status);

        // 2. Admin lists returns, approves, and refunds (with AuditLog + idempotency check)
        BotReply retList = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/doitra", null, false));
        assertTrue(retList.text().contains("#" + rr.id));

        BotReply approved = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "", "RET:APPROVE:" + rr.id, false));
        assertEquals("RETURN_APPROVED", approved.actionTaken());
        assertEquals(Enums.ReturnStatus.APPROVED, returns.findById(rr.id).orElseThrow().status);

        long auditsBefore = audits.count();
        BotReply refunded = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "", "RET:REFUND:" + rr.id, false));
        assertEquals("RETURN_REFUNDED", refunded.actionTaken());
        assertEquals(Enums.ReturnStatus.REFUNDED, returns.findById(rr.id).orElseThrow().status);
        assertTrue(audits.count() > auditsBefore);

        // Idempotent call returns RETURN_UNCHANGED without duplicating AuditLog
        BotReply refundAgain = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "", "RET:REFUND:" + rr.id, false));
        assertEquals("RETURN_UNCHANGED", refundAgain.actionTaken());

        // 3. Inventory check & restock via /kho and /nhapkho
        BotReply lowStockAll = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/kho", null, false));
        assertEquals("INV_LOOKUP", lowStockAll.actionTaken());
        BotReply lowStock = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/kho BOT-TEST-01", null, false));
        assertTrue(lowStock.text().contains("BOT-TEST-01"));

        long stockMovsBefore = stocks.count();
        BotReply restocked = router.handle(new IncomingBotMessage("TELEGRAM", "tg-ops-adm", "tg-ops-adm", "Boss", "/nhapkho BOT-TEST-01 +5", null, false));
        assertEquals("INV_RESTOCKED", restocked.actionTaken());
        assertEquals(7, products.findById(p.id).orElseThrow().stock);
        assertTrue(stocks.count() > stockMovsBefore);

        // 4. Daily digest summary
        BotReply digest = router.buildDailyDigestReply();
        assertEquals("DAILY_DIGEST", digest.actionTaken());
        assertFalse(digest.text().isBlank());
    }

    @Test
    void outboxRetryBackoffAndLinkPreferences() {
        User u = new User();
        u.email = "outbox-prefs@example.com";
        u.fullName = "Outbox Pref User";
        u = users.save(u);

        String code = String.valueOf(configService.createPairingCode(u).get("code"));
        router.handle(new IncomingBotMessage("TELEGRAM", "tg-pref-1", "tg-pref-1", "User Pref", "/link " + code, null, false));

        BotChannelLink savedLink = links.findByUserIdOrderByLinkedAtDesc(u.id).get(0);
        assertTrue(Boolean.TRUE.equals(savedLink.notifyOrders));
        assertTrue(Boolean.TRUE.equals(savedLink.notifyAuctions));
        assertTrue(Boolean.TRUE.equals(savedLink.notifyAlerts));
        savedLink.notifyAuctions = false;
        links.save(savedLink);
        assertFalse(links.findById(savedLink.id).orElseThrow().notifyAuctions);

        // Disable Telegram so delivery deterministically fails and triggers retry backoff -> FAILED after 3 attempts
        configService.saveFromAdmin(Map.of("telegram", Map.of("enabled", false)));
        BotOutboxJob job = new BotOutboxJob();
        job.platform = "TELEGRAM";
        job.chatId = "tg-pref-1";
        job.actorRole = "CUSTOMER";
        job.kind = "ORDER_TEST";
        job.text = "Tin nhắn test retry";
        job.status = "PENDING";
        job.attempts = 0;
        job.maxAttempts = 3;
        job = outboxJobs.save(job);

        Map<String, Object> r1 = dispatcher.retryJob(job.id);
        assertEquals(false, r1.get("ok"));
        BotOutboxJob after1 = outboxJobs.findById(job.id).orElseThrow();
        assertEquals(1, after1.attempts);
        assertEquals("PENDING", after1.status);
        assertNotNull(after1.nextRetryAt);

        dispatcher.retryJob(job.id);
        BotOutboxJob after2 = outboxJobs.findById(job.id).orElseThrow();
        assertEquals(2, after2.attempts);
        assertEquals("PENDING", after2.status);

        dispatcher.retryJob(job.id);
        BotOutboxJob after3 = outboxJobs.findById(job.id).orElseThrow();
        assertEquals(3, after3.attempts);
        assertEquals("FAILED", after3.status);
        assertNull(after3.nextRetryAt);
    }

    @Test
    void unpaidOnlineOrderGuardReconcileAndCodCompletionPaymentSync() {
        User customer = new User();
        customer.email = "payguard-cust@example.com";
        customer.fullName = "Khách Thanh Toán";
        customer.role = Enums.Role.USER;
        customer = users.save(customer);

        User admin = new User();
        admin.email = "payguard-adm@example.com";
        admin.fullName = "Admin Thanh Toán";
        admin.role = Enums.Role.ADMIN;
        admin = users.save(admin);

        String aCode = String.valueOf(configService.createPairingCode(admin).get("code"));
        router.handle(new IncomingBotMessage("TELEGRAM", "tg-pay-adm", "tg-pay-adm", "Boss Pay", "/link " + aCode, null, false));

        // 1. Unpaid PENDING online order shows standard ORD:CONFIRM button (no awaiting-payment button)
        CustomerOrder onlineOrder = sampleOrder(customer, "TS26120399880011");
        onlineOrder.paymentMethod = Enums.PaymentMethod.ZALOPAY;
        onlineOrder.transactionRef = "ZALOPAY-PENDING:261203_" + onlineOrder.code + "_test";
        onlineOrder = orders.save(onlineOrder);

        final String onlineCode = onlineOrder.code;
        var btns = router.adminButtonsFor(onlineOrder);
        assertTrue(btns.stream().anyMatch(b -> b.actionCode().equals("ORD:CONFIRM:" + onlineCode)));
        assertFalse(btns.stream().anyMatch(b -> b.actionCode().equals("ORD:RECONCILE:" + onlineCode)));

        // Reconcile button reports unpaid cleanly while still pending
        BotReply recUnpaid = router.handle(new IncomingBotMessage("TELEGRAM", "tg-pay-adm", "tg-pay-adm", "Boss Pay", "", "ORD:RECONCILE:" + onlineOrder.code, false));
        assertEquals("RECONCILED_UNPAID", recUnpaid.actionTaken());

        // Attempting to COMPLETE an unpaid online order via bot is rejected and stays UNPAID
        onlineOrder.status = Enums.OrderStatus.SHIPPING;
        orders.save(onlineOrder);
        BotReply blockedComplete = router.handle(new IncomingBotMessage("TELEGRAM", "tg-pay-adm", "tg-pay-adm", "Boss Pay", "", "ORD:COMPLETE:" + onlineOrder.code, false));
        assertEquals("ACTION_REJECTED", blockedComplete.actionTaken());
        assertEquals(Enums.PaymentStatus.UNPAID, orders.findByCode(onlineOrder.code).orElseThrow().paymentStatus);

        // 2. When gateway confirms payment, order flips to PAID + CONFIRMED and bot lookup reflects PAID
        var res = paymentConfirm.applyGateway("ZALOPAY", "ZP-LIVE-9991", onlineOrder.code, onlineOrder.total, "{}", Enums.PaymentMethod.ZALOPAY);
        assertEquals(PaymentConfirmationService.Result.APPLIED, res);
        CustomerOrder paidOrder = orders.findByCode(onlineOrder.code).orElseThrow();
        assertEquals(Enums.PaymentStatus.PAID, paidOrder.paymentStatus);

        // 3. COD order completed via bot marks PAID automatically
        CustomerOrder codOrder = sampleOrder(customer, "TS26120399880012");
        codOrder.paymentMethod = Enums.PaymentMethod.COD;
        codOrder.status = Enums.OrderStatus.SHIPPING;
        codOrder = orders.save(codOrder);

        BotReply codCompleted = router.handle(new IncomingBotMessage("TELEGRAM", "tg-pay-adm", "tg-pay-adm", "Boss Pay", "", "ORD:COMPLETE:" + codOrder.code, false));
        assertEquals("ADMIN_COMPLETE", codCompleted.actionTaken());
        CustomerOrder codAfter = orders.findByCode(codOrder.code).orElseThrow();
        assertEquals(Enums.OrderStatus.COMPLETED, codAfter.status);
        assertEquals(Enums.PaymentStatus.PAID, codAfter.paymentStatus);
    }

    @Test
    void unpaidOnlineGatewayOrderSuppressesNewOrderUntilPaid() {
        User customer = new User();
        customer.email = "gate-suppress-cust@example.com";
        customer.fullName = "Khách Gateway";
        customer.role = Enums.Role.USER;
        customer = users.save(customer);

        CustomerOrder onlineOrder = sampleOrder(customer, "TS26120499880021");
        onlineOrder.paymentMethod = Enums.PaymentMethod.ZALOPAY;
        onlineOrder = orders.save(onlineOrder);

        CustomerOrder codOrder = sampleOrder(customer, "TS26120499880022");
        codOrder.paymentMethod = Enums.PaymentMethod.COD;
        codOrder = orders.save(codOrder);

        configService.saveFromAdmin(Map.of(
                "zalo", Map.of("enabled", true, "mode", "PERSONAL_QR", "adminChatIds", "z-gate-adm"),
                "telegram", Map.of("enabled", false),
                "discord", Map.of("enabled", false),
                "notifyAdminNewOrder", true,
                "notifyAdminPaid", true
        ));
        try {
            final String onlineCode = onlineOrder.code;
            final String codCode = codOrder.code;

            // 1. Unpaid online-gateway order must NOT dispatch NEW_ORDER to admin bot
            dispatcher.onOrderPlaced(new OrderEvents.OrderPlaced(onlineOrder));
            assertFalse(outboxJobs.findAll().stream().anyMatch(j ->
                    "NEW_ORDER".equals(j.kind) && j.text != null && j.text.contains(onlineCode)));

            // 2. COD order DOES dispatch NEW_ORDER immediately
            dispatcher.onOrderPlaced(new OrderEvents.OrderPlaced(codOrder));
            assertTrue(outboxJobs.findAll().stream().anyMatch(j ->
                    "NEW_ORDER".equals(j.kind) && j.text != null && j.text.contains(codCode)));

            // 3. Online-gateway order DOES dispatch PAYMENT_CONFIRMED once gateway confirms payment
            var res = paymentConfirm.applyGateway("ZALOPAY", "ZP-GATE-1001", onlineCode, onlineOrder.total, "{}", Enums.PaymentMethod.ZALOPAY);
            assertEquals(PaymentConfirmationService.Result.APPLIED, res);
            assertTrue(outboxJobs.findAll().stream().anyMatch(j ->
                    "PAYMENT_CONFIRMED".equals(j.kind) && j.text != null && j.text.contains(onlineCode)));
        } finally {
            configService.saveFromAdmin(Map.of("zalo", Map.of("enabled", false)));
        }
    }
}
