package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.bot.*;
import com.ares.shop.service.bot.BotHubTypes.*;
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
}
