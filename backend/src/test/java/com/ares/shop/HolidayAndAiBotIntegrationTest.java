package com.ares.shop;

import com.ares.shop.model.Enums;
import com.ares.shop.model.Product;
import com.ares.shop.model.User;
import com.ares.shop.repo.ProductRepo;
import com.ares.shop.repo.UserRepo;
import com.ares.shop.security.JwtService;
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

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HolidayAndAiBotIntegrationTest {
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime() % 1_000_000_000L);

    @Autowired MockMvc mvc;
    @Autowired UserRepo users;
    @Autowired ProductRepo products;
    @Autowired JwtService jwt;
    final ObjectMapper json = new ObjectMapper();

    private String tokenFor(Enums.Role role) {
        User u = new User();
        u.email = "hol-" + SEQ.incrementAndGet() + "@test.ares";
        u.fullName = "Tester " + role.name();
        u.password = "x";
        u.role = role;
        return jwt.generate(users.save(u));
    }

    @Test
    void adminHolidayAppearanceSwitchAndValidation() throws Exception {
        String adminTok = tokenFor(Enums.Role.ADMIN);
        String userTok = tokenFor(Enums.Role.USER);

        mvc.perform(put("/api/admin/appearance")
                        .header("Authorization", "Bearer " + userTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("holiday", "christmas"))))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/admin/appearance")
                        .header("Authorization", "Bearer " + adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("holiday", "unknown_holiday"))))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/admin/appearance")
                        .header("Authorization", "Bearer " + adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "holiday", "christmas",
                                "holidayEffect", true,
                                "holidayIntensity", "high",
                                "holidayBanner", "Giáng Sinh An Lành Cùng ARES",
                                "holidayDecor", true,
                                "holidayCursor", true,
                                "assistant3d", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.holiday").value("christmas"))
                .andExpect(jsonPath("$.effectiveHoliday").value("christmas"))
                .andExpect(jsonPath("$.holidayIntensity").value("high"))
                .andExpect(jsonPath("$.holidayDecor").value(true))
                .andExpect(jsonPath("$.holidayCursor").value(true))
                .andExpect(jsonPath("$.assistant3d").value(true));

        mvc.perform(get("/api/public/appearance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectiveHoliday").value("christmas"))
                .andExpect(jsonPath("$.holidayBanner").value("Giáng Sinh An Lành Cùng ARES"));

        mvc.perform(delete("/api/admin/appearance").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.holiday").value("none"));
    }

    @Test
    void aiBot2ComparisonPriceFilterAndActions() throws Exception {
        String sid = "test-bot2-" + SEQ.incrementAndGet();

        // Scale comparison returns structured comparison table
        mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "so sánh tỷ lệ 1:64 và 1:18"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comparison.columns.length()").value(4))
                .andExpect(jsonPath("$.comparison.rows").isArray());

        // Price filter returns products <= 500000
        MvcResult priceRes = mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "xe dưới 500k"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode pNode = json.readTree(priceRes.getResponse().getContentAsString()).path("products");
        assertTrue(pNode.isArray() && !pNode.isEmpty());
        for (JsonNode p : pNode) {
            assertTrue(p.get("price").asLong() <= 500_000L);
        }

        // Garage & Shelf studio prompt returns actions
        mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "garage và kệ trưng bày ảo"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actions.length()").value(2));
    }

    @Test
    void aiBot2ContextProductAndFeedbackStats() throws Exception {
        String adminTok = tokenFor(Enums.Role.ADMIN);
        Product p = products.findAll().stream().filter(x -> x.active).findFirst().orElseThrow();
        String sid = "test-pdp-" + SEQ.incrementAndGet();

        MvcResult res = mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of(
                                "text", "xe này chất liệu và bảo hành thế nào?",
                                "productId", p.id,
                                "page", "/products/" + p.id
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").isString())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();

        JsonNode root = json.readTree(res.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        long logId = root.get("id").asLong();
        assertTrue(root.get("text").asText().contains(p.name));

        mvc.perform(post("/api/public/bot/{session}/feedback/{logId}", sid, logId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedback\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback").value(1));

        mvc.perform(get("/api/admin/bot/stats").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.helpfulCount").isNumber())
                .andExpect(jsonPath("$.satisfactionRate").isNumber());
    }

    @Test
    void adminAiConfigPersistence() throws Exception {
        String adminTok = tokenFor(Enums.Role.ADMIN);
        mvc.perform(post("/api/admin/bot/ai-config")
                        .header("Authorization", "Bearer " + adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "enabled", true,
                                "model", "gemini-2.5-flash",
                                "temperature", 0.65,
                                "memoryEnabled", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("gemini-2.5-flash"))
                .andExpect(jsonPath("$.temperature").value(0.65))
                .andExpect(jsonPath("$.memoryEnabled").value(true));
    }

    @Test
    void aiBotClientActionCommandsFor3dAssistant() throws Exception {
        Product p = products.findAll().stream().filter(x -> x.active).findFirst().orElseThrow();
        String sid = "test-cmd-" + SEQ.incrementAndGet();

        mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "thêm xe này vào giỏ", "productId", p.id))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commands[0].type").value("ADD_TO_CART"))
                .andExpect(jsonPath("$.commands[0].product.id").value(p.id));

        mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "lọc xe RC dưới 2 triệu"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commands[0].type").value("FILTER_PRODUCTS"))
                .andExpect(jsonPath("$.commands[0].query.type").value("RC"))
                .andExpect(jsonPath("$.commands[0].query.price").value("0-2000000"));

        mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "bật chế độ tối"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commands[0].type").value("SET_MODE"))
                .andExpect(jsonPath("$.commands[0].mode").value("dark"));

        mvc.perform(post("/api/public/bot/{session}", sid)
                        .characterEncoding("UTF-8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("text", "đưa tôi tới trang đấu giá"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commands[0].type").value("NAVIGATE"))
                .andExpect(jsonPath("$.commands[0].to").value("/auctions"));
    }
}
