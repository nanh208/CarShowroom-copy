package com.ares.shop.payment;

import com.ares.shop.model.CustomerOrder;
import com.ares.shop.model.Enums;
import com.ares.shop.model.GiftCard;
import com.ares.shop.model.User;
import com.ares.shop.repo.EmailLogRepo;
import com.ares.shop.repo.GiftCardRepo;
import com.ares.shop.repo.OrderRepo;
import com.ares.shop.repo.UserRepo;
import com.ares.shop.security.JwtService;
import com.ares.shop.service.payment.Hmac;
import com.ares.shop.service.payment.OnePaySandboxService;
import com.ares.shop.service.payment.ZaloPaySandboxService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SandboxGatewayIntegrationTest {
    private static final String ZALOPAY_KEY2 = "trMrHtvjo6myautxDUiAcYsVtaeQ8nhf";
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime() % 1_000_000_000L);

    @Autowired MockMvc mvc;
    @Autowired OrderRepo orders;
    @Autowired UserRepo users;
    @Autowired GiftCardRepo giftCards;
    @Autowired EmailLogRepo emailLogs;
    @Autowired JwtService jwt;
    final ObjectMapper json = new ObjectMapper();

    private User testUser() {
        String email = "sandbox-" + SEQ.incrementAndGet() + "@test.ares";
        User u = new User();
        u.email = email;
        u.fullName = "Khach Sandbox";
        u.password = "x";
        u.role = Enums.Role.USER;
        return users.save(u);
    }

    private CustomerOrder newOrder(User u, long total, Enums.PaymentMethod method) {
        CustomerOrder o = new CustomerOrder();
        o.code = "TS98" + String.format("%012d", SEQ.incrementAndGet() % 1_000_000_000_000L);
        o.user = u;
        o.buyerName = u.fullName;
        o.email = u.email;
        o.total = total;
        o.subtotal = total;
        o.paymentMethod = method;
        return orders.save(o);
    }

    private static Map<String, String> parseQuery(String url) {
        Map<String, String> map = new HashMap<>();
        String q = URI.create(url).getRawQuery();
        if (q == null) return map;
        for (String pair : q.split("&")) {
            String[] kv = pair.split("=", 2);
            map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return map;
    }

    @Test
    void configExposesZaloPayAndOnePayWithoutDevSimulate() throws Exception {
        mvc.perform(get("/api/payment/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zalopay").value(true))
                .andExpect(jsonPath("$.onepay").value(true))
                .andExpect(jsonPath("$.zaloPaySandbox").value(true))
                .andExpect(jsonPath("$.onePaySandbox").value(true))
                .andExpect(jsonPath("$.devSimulate").value(false));
    }

    @Test
    void onePayCreateUrlAndSignedReturnFlowWithOriginPreservation() throws Exception {
        User u = testUser();
        CustomerOrder o = newOrder(u, 320_000L, Enums.PaymentMethod.ONEPAY);
        String token = jwt.generate(u);

        MvcResult created = mvc.perform(post("/api/payment/onepay/create-url")
                        .header("Authorization", "Bearer " + token)
                        .with(req -> { req.setRemoteAddr("0:0:0:0:0:0:0:1"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderCode\":\"" + o.code + "\",\"channel\":\"DOMESTIC\",\"returnOrigin\":\"http://localhost:5174\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderCode").value(o.code))
                .andReturn();

        JsonNode body = json.readTree(created.getResponse().getContentAsString());
        String paymentUrl = body.path("paymentUrl").asText();
        String merchTxnRef = body.path("merchTxnRef").asText();
        assertTrue(paymentUrl.startsWith("https://mtf.onepay.vn/paygate/vpcpay.op?"));
        Map<String, String> urlParams = parseQuery(paymentUrl);
        assertEquals("127.0.0.1", urlParams.get("vpc_TicketNo"));
        assertEquals("32000000", urlParams.get("vpc_Amount"));
        assertTrue(urlParams.get("vpc_ReturnURL").endsWith("/api/payment/onepay/return"));
        assertEquals("DOMESTIC", urlParams.get("vpc_CardList"));

        CustomerOrder saved = orders.findByCode(o.code).orElseThrow();
        assertEquals("ONEPAY-PENDING:" + merchTxnRef, saved.transactionRef);

        // 1) Tampered hash -> invalid, remains UNPAID
        Map<String, String> ret = new TreeMap<>();
        ret.put("vpc_Merchant", "TESTONEPAY");
        ret.put("vpc_AccessCode", "6BEB2546");
        ret.put("vpc_Command", "pay");
        ret.put("vpc_Version", "2");
        ret.put("vpc_MerchTxnRef", merchTxnRef);
        ret.put("vpc_OrderInfo", o.code);
        ret.put("vpc_Amount", "32000000");
        ret.put("vpc_TxnResponseCode", "0");
        ret.put("vpc_TransactionNo", "OP" + SEQ.incrementAndGet());
        ret.put("vpc_SecureHash", "BADHASH");

        mvc.perform(get("/api/payment/onepay/return").param("vpc_Merchant", ret.get("vpc_Merchant"))
                        .param("vpc_AccessCode", ret.get("vpc_AccessCode"))
                        .param("vpc_Command", ret.get("vpc_Command"))
                        .param("vpc_Version", ret.get("vpc_Version"))
                        .param("vpc_MerchTxnRef", ret.get("vpc_MerchTxnRef"))
                        .param("vpc_OrderInfo", ret.get("vpc_OrderInfo"))
                        .param("vpc_Amount", ret.get("vpc_Amount"))
                        .param("vpc_TxnResponseCode", ret.get("vpc_TxnResponseCode"))
                        .param("vpc_TransactionNo", ret.get("vpc_TransactionNo"))
                        .param("vpc_SecureHash", ret.get("vpc_SecureHash")))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5174/orders/" + o.code + "?gw=onepay&pay_status=invalid"));
        assertEquals(Enums.PaymentStatus.UNPAID, orders.findByCode(o.code).orElseThrow().paymentStatus);

        // 2) Valid hash but failed response code -> failed, remains UNPAID
        ret.put("vpc_TxnResponseCode", "99");
        ret.put("vpc_SecureHash", OnePaySandboxService.signature(ret));
        var failReq = get("/api/payment/onepay/return");
        ret.forEach(failReq::param);
        mvc.perform(failReq)
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5174/orders/" + o.code + "?gw=onepay&pay_status=failed"));
        assertEquals(Enums.PaymentStatus.UNPAID, orders.findByCode(o.code).orElseThrow().paymentStatus);

        // 3) Valid hash + wrong amount -> failed, remains UNPAID
        ret.put("vpc_TxnResponseCode", "0");
        ret.put("vpc_Amount", "10000000");
        ret.put("vpc_SecureHash", OnePaySandboxService.signature(ret));
        var mismatchReq = get("/api/payment/onepay/return");
        ret.forEach(mismatchReq::param);
        mvc.perform(mismatchReq)
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5174/orders/" + o.code + "?gw=onepay&pay_status=failed"));
        assertEquals(Enums.PaymentStatus.UNPAID, orders.findByCode(o.code).orElseThrow().paymentStatus);

        // 4) Valid hash + code 0 + exact amount (fresh transactionNo) -> PAID & CONFIRMED, redirects back to origin 5174
        ret.put("vpc_Amount", "32000000");
        ret.put("vpc_TransactionNo", "OP" + SEQ.incrementAndGet());
        ret.put("vpc_SecureHash", OnePaySandboxService.signature(ret));
        var okReq = get("/api/payment/onepay/return");
        ret.forEach(okReq::param);
        mvc.perform(okReq)
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5174/orders/" + o.code + "?gw=onepay&pay_status=success&auto_home=1"));

        CustomerOrder paid = orders.findByCode(o.code).orElseThrow();
        assertEquals(Enums.PaymentStatus.PAID, paid.paymentStatus);
        assertEquals(Enums.OrderStatus.CONFIRMED, paid.status);
        assertEquals(320_000L, paid.paidAmount);

        // 5) Duplicate return is idempotent
        var dupReq = get("/api/payment/onepay/return");
        ret.forEach(dupReq::param);
        mvc.perform(dupReq).andExpect(status().isFound());
        assertEquals(320_000L, orders.findByCode(o.code).orElseThrow().paidAmount);
    }

    @Test
    void zaloPayIpnSignatureVerificationAndIdempotency() throws Exception {
        User u = testUser();
        CustomerOrder o = newOrder(u, 250_000L, Enums.PaymentMethod.ZALOPAY);
        String appTransId = "261126_" + o.code + "_abcd";
        assertEquals(o.code, ZaloPaySandboxService.orderCodeOf(appTransId));

        String data = json.writeValueAsString(Map.of(
                "app_id", 2554,
                "app_trans_id", appTransId,
                "zp_trans_id", "ZP" + SEQ.incrementAndGet(),
                "amount", 250_000L
        ));
        String validMac = Hmac.sha256Hex(ZALOPAY_KEY2, data);

        // Invalid MAC rejected
        mvc.perform(post("/api/payment/zalopay/ipn")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("data", data, "mac", "0000"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.return_code").value(-1));
        assertEquals(Enums.PaymentStatus.UNPAID, orders.findByCode(o.code).orElseThrow().paymentStatus);

        // Valid MAC marks PAID
        String body = json.writeValueAsString(Map.of("data", data, "mac", validMac));
        mvc.perform(post("/api/payment/zalopay/ipn")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.return_code").value(1));

        CustomerOrder paid = orders.findByCode(o.code).orElseThrow();
        assertEquals(Enums.PaymentStatus.PAID, paid.paymentStatus);
        assertEquals(Enums.OrderStatus.CONFIRMED, paid.status);

        // Duplicate IPN stays idempotent
        mvc.perform(post("/api/payment/zalopay/ipn")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.return_code").value(1));
        assertEquals(250_000L, orders.findByCode(o.code).orElseThrow().paidAmount);
    }

    @Test
    void giftCardOnePaySandboxActivatesCardOnlyAfterSignedReturn() throws Exception {
        User u = testUser();
        String token = jwt.generate(u);

        MvcResult created = mvc.perform(post("/api/payment/giftcard/create-url")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":500000,\"recipientEmail\":\"friend@ares.test\",\"message\":\"Tang ban\",\"gateway\":\"ONEPAY\",\"returnOrigin\":\"http://localhost:5174\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gateway").value("ONEPAY"))
                .andReturn();

        JsonNode res = json.readTree(created.getResponse().getContentAsString());
        String gcCode = res.path("code").asText();
        String paymentUrl = res.path("paymentUrl").asText();
        Map<String, String> urlParams = parseQuery(paymentUrl);
        String merchTxnRef = urlParams.get("vpc_MerchTxnRef");

        GiftCard inactive = giftCards.findByCodeIgnoreCase(gcCode).orElseThrow();
        assertFalse(inactive.active);

        Map<String, String> ret = new TreeMap<>();
        ret.put("vpc_Merchant", "TESTONEPAY");
        ret.put("vpc_AccessCode", "6BEB2546");
        ret.put("vpc_Command", "pay");
        ret.put("vpc_Version", "2");
        ret.put("vpc_MerchTxnRef", merchTxnRef);
        ret.put("vpc_OrderInfo", gcCode);
        ret.put("vpc_Amount", "50000000");
        ret.put("vpc_TxnResponseCode", "0");
        ret.put("vpc_TransactionNo", "GCOP" + SEQ.incrementAndGet());
        ret.put("vpc_SecureHash", "WRONG");

        var badReq = get("/api/payment/giftcard/onepay/return");
        ret.forEach(badReq::param);
        mvc.perform(badReq)
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5174/gift-cards?gc_status=invalid&code=" + gcCode));
        assertFalse(giftCards.findByCodeIgnoreCase(gcCode).orElseThrow().active);

        ret.put("vpc_SecureHash", OnePaySandboxService.signature(ret));
        var okReq = get("/api/payment/giftcard/onepay/return");
        ret.forEach(okReq::param);
        mvc.perform(okReq)
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5174/gift-cards?gc_status=success&code=" + gcCode));

        GiftCard activated = giftCards.findByCodeIgnoreCase(gcCode).orElseThrow();
        assertTrue(activated.active);
        assertFalse(emailLogs.findTop50ByToAddrIgnoreCaseOrderByCreatedAtDesc("friend@ares.test").isEmpty());
    }

    @Test
    void moMoSupportsWebChannelsAndRejectsTamperedReturn() throws Exception {
        assertTrue(com.ares.shop.service.MoMoService.supportsRequestType("payWithATM"));
        assertTrue(com.ares.shop.service.MoMoService.supportsRequestType("payWithCC"));
        assertTrue(com.ares.shop.service.MoMoService.supportsRequestType("captureWallet"));
        assertTrue(com.ares.shop.service.MoMoService.supportsRequestType(""));
        assertFalse(com.ares.shop.service.MoMoService.supportsRequestType("invalidType"));

        User u = testUser();
        CustomerOrder o = newOrder(u, 180_000L, Enums.PaymentMethod.MOMO);
        o.transactionRef = "MOMO-PENDING:" + o.code + "_1731200000000";
        orders.save(o);

        mvc.perform(get("/api/payment/momo/return")
                        .param("orderId", o.code + "_BAD")
                        .param("resultCode", "0")
                        .param("signature", "BADSIG"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:5173/orders/" + o.code + "?gw=momo&pay_status=invalid"));
        assertEquals(Enums.PaymentStatus.UNPAID, orders.findByCode(o.code).orElseThrow().paymentStatus);
    }

    @Test
    void unpaidOwnerCanSwitchPaymentMethodAndPaidOrderIsBlocked() throws Exception {
        User u = testUser();
        String token = jwt.generate(u);
        CustomerOrder o = newOrder(u, 250_000L, Enums.PaymentMethod.MOMO);
        o.transactionRef = "MOMO-PENDING:" + o.code + "_1731200000001";
        orders.save(o);

        mvc.perform(post("/api/orders/" + o.code + "/payment-method")
                        .header("Authorization", "Bearer " + token)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"ZALOPAY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentMethod").value("ZALOPAY"));

        CustomerOrder switched = orders.findByCode(o.code).orElseThrow();
        assertEquals(Enums.PaymentMethod.ZALOPAY, switched.paymentMethod);
        assertNull(switched.transactionRef);

        switched.paymentStatus = Enums.PaymentStatus.PAID;
        switched.paidAmount = 250_000L;
        orders.save(switched);

        mvc.perform(post("/api/orders/" + o.code + "/payment-method")
                        .header("Authorization", "Bearer " + token)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void preserves127OriginAndBlocksCompletingUnpaidOnlineOrder() throws Exception {
        User u = testUser();
        String custToken = jwt.generate(u);
        CustomerOrder onePayOrder = newOrder(u, 220_000L, Enums.PaymentMethod.ONEPAY);

        MvcResult created = mvc.perform(post("/api/payment/onepay/create-url")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderCode\":\"" + onePayOrder.code + "\",\"channel\":\"DOMESTIC\",\"returnOrigin\":\"http://127.0.0.1:5173\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String merchTxnRef = json.readTree(created.getResponse().getContentAsString()).path("merchTxnRef").asText();

        Map<String, String> ret = new TreeMap<>();
        ret.put("vpc_Merchant", "TESTONEPAY");
        ret.put("vpc_AccessCode", "6BEB2546");
        ret.put("vpc_Command", "pay");
        ret.put("vpc_Version", "2");
        ret.put("vpc_MerchTxnRef", merchTxnRef);
        ret.put("vpc_OrderInfo", onePayOrder.code);
        ret.put("vpc_Amount", "22000000");
        ret.put("vpc_TxnResponseCode", "0");
        ret.put("vpc_TransactionNo", "OP127" + SEQ.incrementAndGet());
        ret.put("vpc_SecureHash", OnePaySandboxService.signature(ret));
        var okReq = get("/api/payment/onepay/return");
        ret.forEach(okReq::param);
        mvc.perform(okReq)
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://127.0.0.1:5173/orders/" + onePayOrder.code + "?gw=onepay&pay_status=success&auto_home=1"));

        // Unpaid ZALOPAY order in SHIPPING status must NOT silently flip to PAID when admin attempts COMPLETED
        User admin = new User();
        admin.email = "admin-payguard-" + SEQ.incrementAndGet() + "@test.ares";
        admin.fullName = "Admin Guard";
        admin.password = "x";
        admin.role = Enums.Role.ADMIN;
        admin = users.save(admin);
        String adminToken = jwt.generate(admin);

        CustomerOrder unpaidOnline = newOrder(u, 350_000L, Enums.PaymentMethod.ZALOPAY);
        unpaidOnline.status = Enums.OrderStatus.SHIPPING;
        unpaidOnline = orders.save(unpaidOnline);

        mvc.perform(patch("/api/admin/orders/" + unpaidOnline.id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isBadRequest());

        CustomerOrder after = orders.findByCode(unpaidOnline.code).orElseThrow();
        assertEquals(Enums.PaymentStatus.UNPAID, after.paymentStatus);
        assertEquals(Enums.OrderStatus.SHIPPING, after.status);
    }
}
