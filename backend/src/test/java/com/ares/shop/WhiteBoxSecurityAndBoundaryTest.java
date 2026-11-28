package com.ares.shop;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WhiteBoxSecurityAndBoundaryTest {
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime() % 1_000_000_000L);

    @Autowired MockMvc mvc;
    @Autowired UserRepo users;
    @Autowired ProductRepo products;
    @Autowired GiftCardRepo giftCards;
    @Autowired SettingRepo settings;
    @Autowired PasswordResetTokenRepo resetTokens;
    @Autowired PasswordEncoder enc;
    @Autowired JwtService jwt;
    @Autowired com.ares.shop.security.AuthRateLimitFilter rateLimitFilter;
    final ObjectMapper json = new ObjectMapper();

    private User makeUser(Enums.Role role) {
        User u = new User();
        u.email = "wb-" + role.name().toLowerCase() + "-" + SEQ.incrementAndGet() + "@test.ares";
        u.fullName = "WB " + role.name();
        u.password = enc.encode("Pass123!");
        u.role = role;
        return users.save(u);
    }

    @Test
    void errorHandlerSanitizesBadInputsWith4xxAndNoLeakage() throws Exception {
        String userTok = "Bearer " + jwt.generate(makeUser(Enums.Role.USER));

        // 1. Malformed JSON -> 400 (never 500)
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", not(containsString("Jackson"))));

        // 2. Invalid Enum value -> 400 (never 500 or enum class name leak)
        Product p = products.findAll().stream().filter(x -> x.active && x.stock > 0).findFirst().orElseThrow();
        mvc.perform(post("/api/orders")
                        .header("Authorization", userTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "buyerName", "WB Buyer",
                                "phone", "0909123456",
                                "shippingAddress", "123 Street District 1",
                                "city", "TP. Hồ Chí Minh",
                                "paymentMethod", "BITCOIN",
                                "items", List.of(Map.of("productId", p.id, "quantity", 1))))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", not(containsString("com.ares.shop"))));

        // 3. Missing required query parameter -> 400
        mvc.perform(get("/api/warranty"))
                .andExpect(status().isBadRequest());

        // 4. Path variable type mismatch -> 400
        mvc.perform(get("/api/products/not-a-number"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadAndStaffRbacEnforcedStrictly() throws Exception {
        String userTok = "Bearer " + jwt.generate(makeUser(Enums.Role.USER));
        String staffTok = "Bearer " + jwt.generate(makeUser(Enums.Role.STAFF));
        String adminTok = "Bearer " + jwt.generate(makeUser(Enums.Role.ADMIN));

        // Customer blocked from media library listing & deletion (403)
        mvc.perform(get("/api/uploads").header("Authorization", userTok)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/uploads/any.jpg").header("Authorization", userTok)).andExpect(status().isForbidden());
        mvc.perform(get("/api/uploads").header("Authorization", staffTok)).andExpect(status().isOk());

        // STAFF blocked from ADMIN_ONLY endpoints (403)
        mvc.perform(put("/api/admin/permissions").header("Authorization", staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("staff", List.of("pos")))))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/appearance").header("Authorization", staffTok)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"dark\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/jobs").header("Authorization", staffTok)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit").header("Authorization", staffTok)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/staff").header("Authorization", staffTok)).andExpect(status().isForbidden());

        // Dynamic StaffPermissionInterceptor toggle for trade & workshop
        MvcResult orig = mvc.perform(get("/api/admin/permissions").header("Authorization", adminTok))
                .andExpect(status().isOk()).andReturn();
        List<?> origStaff = json.readTree(orig.getResponse().getContentAsString()).get("staff").findValuesAsText("");

        mvc.perform(put("/api/admin/permissions").header("Authorization", adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("staff", List.of("pos")))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/trade").header("Authorization", staffTok)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/workshop").header("Authorization", staffTok)).andExpect(status().isForbidden());

        mvc.perform(put("/api/admin/permissions").header("Authorization", adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("staff", List.of("pos", "trade", "workshop")))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/trade").header("Authorization", staffTok)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/workshop").header("Authorization", staffTok)).andExpect(status().isOk());

        // Restore default all-enabled permissions setting
        settings.deleteById("staffPerms");
        assertNotNull(origStaff);
    }

    @Test
    void crossUserIdorAndPrivateResourceIsolation() throws Exception {
        User owner = makeUser(Enums.Role.USER);
        User other = makeUser(Enums.Role.USER);
        String ownerTok = "Bearer " + jwt.generate(owner);
        String otherTok = "Bearer " + jwt.generate(other);

        // Private PENDING_REVIEW trade listing hidden from other user & unauthenticated public (404)
        MvcResult trRes = mvc.perform(post("/api/trade").header("Authorization", ownerTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "title", "WB Secret Pending Car", "listingType", "TRADE", "askingPrice", 500000))))
                .andExpect(status().isOk()).andReturn();
        long tid = json.readTree(trRes.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/public/trade/{id}", tid)).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/trade/{id}", tid).header("Authorization", otherTok)).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/trade/{id}", tid).header("Authorization", ownerTok)).andExpect(status().isOk());
        mvc.perform(delete("/api/trade/{id}", tid).header("Authorization", otherTok)).andExpect(status().isForbidden());

        // Private RC custom build hidden from unauthenticated & other user (404)
        Product rc = products.findAll().stream().filter(p -> p.active && p.stock > 0 && "RC".equals(p.type)).findFirst().orElseThrow();
        MvcResult rcRes = mvc.perform(post("/api/rc-builds").header("Authorization", ownerTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "title", "Private RC Secret", "chassisProductId", rc.id, "isPublic", false))))
                .andExpect(status().isOk()).andReturn();
        String shareCode = json.readTree(rcRes.getResponse().getContentAsString()).get("shareCode").asText();
        mvc.perform(get("/api/public/rc-builder/share/{code}", shareCode)).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/rc-builder/share/{code}", shareCode).header("Authorization", otherTok)).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/rc-builder/share/{code}", shareCode).header("Authorization", ownerTok)).andExpect(status().isOk());

        // Customer order & support ticket IDOR isolation
        MvcResult ordRes = mvc.perform(post("/api/orders").header("Authorization", ownerTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "buyerName", "Owner", "phone", "0909111222", "shippingAddress", "123 Nguyen Hue District 1",
                                "city", "TP. Hồ Chí Minh", "paymentMethod", "COD",
                                "items", List.of(Map.of("productId", rc.id, "quantity", 1))))))
                .andExpect(status().isOk()).andReturn();
        String ocode = json.readTree(ordRes.getResponse().getContentAsString()).get("code").asText();
        mvc.perform(get("/api/orders/{code}", ocode).header("Authorization", otherTok)).andExpect(status().isNotFound());
        mvc.perform(post("/api/orders/{code}/cancel", ocode).header("Authorization", otherTok)).andExpect(status().isNotFound());
    }

    @Test
    void stateMachinesPaymentBypassAndBoundaryValidation() throws Exception {
        User u = makeUser(Enums.Role.USER);
        User admin = makeUser(Enums.Role.ADMIN);
        String uTok = "Bearer " + jwt.generate(u);
        String aTok = "Bearer " + jwt.generate(admin);
        Product p = products.findAll().stream().filter(x -> x.active && x.stock > 0).findFirst().orElseThrow();

        // Zero or negative quantity rejected (400)
        mvc.perform(post("/api/orders").header("Authorization", uTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "buyerName", "Boundary", "phone", "0909111333", "shippingAddress", "123 Le Loi District 1",
                                "city", "TP. Hồ Chí Minh", "paymentMethod", "COD",
                                "items", List.of(Map.of("productId", p.id, "quantity", 0))))))
                .andExpect(status().isBadRequest());

        int stockBeforeOrder = products.findById(p.id).orElseThrow().stock;
        // Place valid COD order -> test payment bypass 410, RMA on PENDING 400, idempotent double-cancel (no double restock!)
        MvcResult ordRes = mvc.perform(post("/api/orders").header("Authorization", uTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "buyerName", "Boundary", "phone", "0909111333", "shippingAddress", "123 Le Loi District 1",
                                "city", "TP. Hồ Chí Minh", "paymentMethod", "COD",
                                "items", List.of(Map.of("productId", p.id, "quantity", 1))))))
                .andExpect(status().isOk()).andReturn();
        String ocode = json.readTree(ordRes.getResponse().getContentAsString()).get("code").asText();

        mvc.perform(post("/api/orders/{code}/pay", ocode).header("Authorization", uTok)).andExpect(status().isGone());
        mvc.perform(post("/api/payment/sandbox-confirm/{code}", ocode).header("Authorization", uTok)).andExpect(status().isGone());
        mvc.perform(post("/api/orders/{code}/returns", ocode).header("Authorization", uTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("kind", "RETURN", "reason", "Attempt premature RMA request"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders/{code}/cancel", ocode).header("Authorization", uTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/api/orders/{code}/cancel", ocode).header("Authorization", uTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(stockBeforeOrder, products.findById(p.id).orElseThrow().stock, "Double cancel must not double-restock inventory");

        // Journal boundary validation (empty content on published article & invalid issueNumber=0)
        mvc.perform(post("/api/admin/journal").header("Authorization", aTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("title", "No Body", "published", true, "content", ""))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/journal").header("Authorization", aTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("title", "Zero Issue", "published", true, "content", "Valid body", "issueNumber", 0))))
                .andExpect(status().isBadRequest());

        // Gift card single redemption guard
        GiftCard gc = new GiftCard();
        gc.code = "GC-WB-" + SEQ.incrementAndGet();
        gc.initial = 100_000;
        gc.balance = 100_000;
        gc.active = true;
        gc.expiresAt = LocalDateTime.now().plusDays(10);
        giftCards.save(gc);

        mvc.perform(post("/api/account/giftcards/redeem").header("Authorization", uTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("code", gc.code))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added").value(100_000));
        mvc.perform(post("/api/account/giftcards/redeem").header("Authorization", uTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("code", gc.code))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void jwtRevocationRefreshEmailVerifyRateLimitAndObservabilityWork() throws Exception {
        User u = makeUser(Enums.Role.USER);
        String tok1 = jwt.generate(u);

        // 1. Refresh issues valid token & keeps session alive
        MvcResult refRes = mvc.perform(post("/api/auth/refresh").header("Authorization", "Bearer " + tok1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String tok2 = json.readTree(refRes.getResponse().getContentAsString()).get("token").asText();

        // 2. Password change bumps tokenVersion -> old tok1/tok2 rejected (401), returned new token accepted (200)
        MvcResult pwRes = mvc.perform(put("/api/account/password")
                        .header("Authorization", "Bearer " + tok2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("currentPassword", "Pass123!", "newPassword", "NewPass456!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String tok3 = json.readTree(pwRes.getResponse().getContentAsString()).get("token").asText();

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tok1)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tok3)).andExpect(status().isOk());

        // 3. Logout revokes tok3 -> 401 afterwards
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + tok3)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tok3)).andExpect(status().isUnauthorized());

        // 4. Optional email verification OTP roundtrip via login after password change
        MvcResult loginRes = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", u.email, "password", "NewPass456!"))))
                .andExpect(status().isOk())
                .andReturn();
        String tok4 = json.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/auth/verify-email/send").header("Authorization", "Bearer " + tok4)).andExpect(status().isOk());
        String otp = resetTokens.findByEmailIgnoreCaseAndUsedFalse("verify:" + u.email.toLowerCase()).get(0).code;
        mvc.perform(post("/api/auth/verify-email/confirm").header("Authorization", "Bearer " + tok4)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("code", otp))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true));

        // 5. Rate limiter triggers HTTP 429 + Retry-After after exceeding forgot-password quota on an isolated IP
        rateLimitFilter.clearBuckets();
        try {
            for (int i = 0; i < 10; i++) {
                mvc.perform(post("/api/auth/forgot-password")
                                .with(r -> { r.setRemoteAddr("10.99.88.77"); return r; })
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\":\"nobody@test.ares\"}"))
                        .andExpect(status().isOk());
            }
            mvc.perform(post("/api/auth/forgot-password")
                            .with(r -> { r.setRemoteAddr("10.99.88.77"); return r; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nobody@test.ares\"}"))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(header().string("Retry-After", "60"));
        } finally {
            rateLimitFilter.clearBuckets();
        }

        // 6. Actuator health & OpenAPI endpoints reachable
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.openapi").exists());
    }
}
