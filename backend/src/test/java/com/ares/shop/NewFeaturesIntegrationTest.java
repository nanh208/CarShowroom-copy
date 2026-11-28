package com.ares.shop;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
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
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NewFeaturesIntegrationTest {
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime() % 1_000_000_000L);

    @Autowired MockMvc mvc;
    @Autowired UserRepo users;
    @Autowired ProductRepo products;
    @Autowired AuctionRepo auctions;
    @Autowired PasswordResetTokenRepo resetTokens;
    @Autowired PriceHistoryRepo priceHistory;
    @Autowired PasswordEncoder enc;
    @Autowired JwtService jwt;
    final ObjectMapper json = new ObjectMapper();

    private User makeUser(Enums.Role role, String rawPass) {
        User u = new User();
        u.email = "feat-" + SEQ.incrementAndGet() + "@test.ares";
        u.fullName = "Tester " + role.name();
        u.password = enc.encode(rawPass);
        u.role = role;
        return users.save(u);
    }

    @Test
    void journalDraftIsPrivateAndCanBePublishedIntoAnIssue() throws Exception {
        String token = "Bearer " + jwt.generate(makeUser(Enums.Role.ADMIN, "NewsPass123!"));
        var draft = Map.of("title", "Bản thảo " + SEQ.incrementAndGet(), "category", "CAR_STORIES",
                "content", "Nội dung bài báo.", "published", false, "issueNumber", 7);
        var created = mvc.perform(post("/api/admin/journal").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(draft)))
                .andExpect(status().isOk()).andReturn();
        JsonNode row = json.readTree(created.getResponse().getContentAsString());
        long id = row.get("id").asLong();
        String slug = row.get("slug").asText();

        mvc.perform(get("/api/public/journal/{slug}", slug)).andExpect(status().isNotFound());
        mvc.perform(post("/api/public/journal/{slug}/like", slug)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/journal/{id}", id).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").value("Nội dung bài báo."))
                .andExpect(jsonPath("$.viewsCount").value(0));

        var publication = new java.util.HashMap<String, Object>(draft);
        publication.put("published", true);
        mvc.perform(put("/api/admin/journal/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(publication)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/public/journal/{slug}", slug))
                .andExpect(status().isOk()).andExpect(jsonPath("$.issueNumber").value(7))
                .andExpect(jsonPath("$.category").value("CAR_STORIES"));
    }

    @Test
    void forgotAndResetPasswordFlow() throws Exception {
        User u = makeUser(Enums.Role.USER, "OldPass123!");
        mvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", u.email))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        var tokens = resetTokens.findByEmailIgnoreCaseAndUsedFalse(u.email);
        assertEquals(1, tokens.size());
        String otp = tokens.get(0).code;

        mvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", u.email, "code", otp, "newPassword", "NewPass456!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", u.email, "password", "OldPass123!"))))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", u.email, "password", "NewPass456!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void priceHistoryAndCompatibleAccessories() throws Exception {
        Product p = products.findAll().stream().filter(x -> x.active && "TOY".equals(x.grp)).findFirst().orElseThrow();
        long origPrice = p.price;
        User admin = makeUser(Enums.Role.ADMIN, "Admin123!");
        String token = jwt.generate(admin);

        // Bulk price update triggers PriceHistory entry
        mvc.perform(post("/api/admin/products/bulk")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("ids", java.util.List.of(p.id), "mode", "SET", "value", origPrice + 50000))))
                .andExpect(status().isOk());

        assertFalse(priceHistory.findTop60ByProductIdOrderByRecordedAtAsc(p.id).isEmpty());

        mvc.perform(get("/api/products/{id}/price-history", p.id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").isArray())
                .andExpect(jsonPath("$.lowestPrice").isNumber());

        mvc.perform(get("/api/products/{id}/compatible", p.id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        // Restore original price
        mvc.perform(post("/api/admin/products/bulk")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("ids", java.util.List.of(p.id), "mode", "SET", "value", origPrice))))
                .andExpect(status().isOk());
    }

    @Test
    void adminSmartSearchProtectedAndFunctional() throws Exception {
        mvc.perform(get("/api/admin/search").param("q", "Porsche"))
                .andExpect(status().isUnauthorized());

        User admin = makeUser(Enums.Role.ADMIN, "Admin123!");
        String token = jwt.generate(admin);
        mvc.perform(get("/api/admin/search").param("q", "Porsche")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders").isArray())
                .andExpect(jsonPath("$.products").isArray())
                .andExpect(jsonPath("$.customers").isArray())
                .andExpect(jsonPath("$.tickets").isArray())
                .andExpect(jsonPath("$.auctions").isArray());
    }

    @Test
    void collectorGarageAndPublicShowroom() throws Exception {
        User collector = makeUser(Enums.Role.USER, "User123!");
        String token = jwt.generate(collector);
        Product p = products.findAll().stream().filter(x -> x.active).findFirst().orElseThrow();
        String slug = "garage-" + SEQ.incrementAndGet();

        MvcResult created = mvc.perform(post("/api/account/garage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "productId", p.id,
                                "title", "Custom R34 Bayside Blue",
                                "scale", "1:18",
                                "conditionGrade", "MINT_SEALED",
                                "shelfName", "Tủ JDM",
                                "purchasePrice", 1500000,
                                "estimatedValue", 2200000,
                                "forTrade", true
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long itemId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/account/garage").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.totalCount").value(1))
                .andExpect(jsonPath("$.stats.totalEstimatedValue").value(2200000))
                .andExpect(jsonPath("$.setProgress").isArray());

        // Private initially -> 404
        mvc.perform(put("/api/account/garage/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("slug", slug, "title", "JDM Vault", "bio", "Rare cars", "isPublic", true))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/public/garage/{slug}", slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.title").value("JDM Vault"))
                .andExpect(jsonPath("$.items.length()").value(1));

        mvc.perform(delete("/api/account/garage/{id}", itemId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void auctionProxyAutoBidding() throws Exception {
        Auction a = new Auction();
        a.title = "Test Rare Countach " + SEQ.incrementAndGet();
        a.brandName = "Kyosho";
        a.startPrice = 1_000_000;
        a.currentPrice = 1_000_000;
        a.minIncrement = 100_000;
        a.startTime = LocalDateTime.now().minusMinutes(5);
        a.endTime = LocalDateTime.now().plusHours(1);
        a = auctions.save(a);

        User u1 = makeUser(Enums.Role.USER, "U1pass!");
        User u2 = makeUser(Enums.Role.USER, "U2pass!");
        User u3 = makeUser(Enums.Role.USER, "U3pass!");
        String t1 = jwt.generate(u1);
        String t2 = jwt.generate(u2);
        String t3 = jwt.generate(u3);

        // User 1 sets auto-bid ceiling 2,000,000 -> auto places opening bid at startPrice (1,000,000)
        mvc.perform(post("/api/auctions/{id}/auto-bid", a.id)
                        .header("Authorization", "Bearer " + t1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 2_000_000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leading").value(true))
                .andExpect(jsonPath("$.currentPrice").value(1_000_000));

        // User 2 manually bids 1,200,000 -> User 1 automatically counter-bids 1,300,000
        mvc.perform(post("/api/auctions/{id}/bids", a.id)
                        .header("Authorization", "Bearer " + t2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 1_200_000))))
                .andExpect(status().isOk());

        MvcResult det1 = mvc.perform(get("/api/auctions/{id}", a.id).header("Authorization", "Bearer " + t1))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode n1 = json.readTree(det1.getResponse().getContentAsString());
        assertEquals(1_300_000L, n1.get("auction").get("currentPrice").asLong());
        assertTrue(n1.get("leading").asBoolean());
        assertEquals(2_000_000L, n1.get("myMaxBid").asLong());

        // User 3 sets higher ceiling 2,500,000 -> wins lead at 2,100,000
        mvc.perform(post("/api/auctions/{id}/auto-bid", a.id)
                        .header("Authorization", "Bearer " + t3)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 2_500_000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leading").value(true))
                .andExpect(jsonPath("$.currentPrice").value(2_100_000));
    }
}
