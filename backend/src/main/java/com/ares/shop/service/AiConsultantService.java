package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.web.AppearanceController;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Trợ lý AI ARES 2.0: hiểu ngữ cảnh trang đang xem, nhớ hội thoại nhiều lượt,
 * tra cứu tồn kho/Flash Sale/Đấu giá/Combo theo thời gian thực, so sánh cấu trúc
 * và hỗ trợ Google Gemini API + Ares Knowledge Engine nội bộ.
 */
@Service
public class AiConsultantService {
    private static final Logger log = LoggerFactory.getLogger(AiConsultantService.class);

    private final SettingRepo settingRepo;
    private final ProductRepo productRepo;
    private final PromotionRepo promoRepo;
    private final BotLogRepo botLogRepo;
    private final FlashSaleRepo flashSaleRepo;
    private final AuctionRepo auctionRepo;
    private final BundleRepo bundleRepo;
    private final OrderRepo orderRepo;
    private final ObjectMapper mapper;
    private final HttpClient http;

    @Value("${ares.ai.gemini-api-key:}")
    private String defaultApiKey;

    private static final String DEFAULT_MODEL = "gemini-3.8-flash";
    private static final List<String> AVAILABLE_MODELS = List.of("gemini-3.8-flash", "gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash");
    private static final String DEFAULT_SYSTEM_PROMPT =
            "Bạn là chuyên gia tư vấn xe mô hình tĩnh Diecast và xe điều khiển RC tại ARES Toys (ares.vn). "
            + "Bạn am hiểu sâu về các tỷ lệ (1:64, 1:43, 1:24, 1:18, 1:10), chất liệu hợp kim kẽm Zamak, sơn tĩnh điện, "
            + "xe RC drift/buggy/crawler, pin LiPo 2S/3S, và cách bảo quản mô hình sưu tầm. "
            + "Hãy trả lời bằng tiếng Việt tự nhiên, thân thiện, súc tích, gạch đầu dòng rõ ràng, luôn dựa trên dữ liệu kho hàng, Flash Sale và Đấu giá thực tế được cung cấp.";

    public record AiResult(
            String text,
            List<Map<String, Object>> products,
            List<String> quick,
            boolean aiPowered,
            String modelUsed,
            Map<String, Object> comparison,
            List<Map<String, Object>> highlights,
            List<Map<String, String>> actions,
            List<Map<String, Object>> commands
    ) {
        public AiResult(String text, List<Map<String, Object>> products, List<String> quick, boolean aiPowered, String modelUsed) {
            this(text, products, quick, aiPowered, modelUsed, null, List.of(), List.of(), List.of());
        }
        public AiResult(String text, List<Map<String, Object>> products, List<String> quick, boolean aiPowered, String modelUsed,
                        Map<String, Object> comparison, List<Map<String, Object>> highlights, List<Map<String, String>> actions) {
            this(text, products, quick, aiPowered, modelUsed, comparison, highlights, actions, List.of());
        }
    }

    public AiConsultantService(SettingRepo settingRepo, ProductRepo productRepo, PromotionRepo promoRepo,
                               BotLogRepo botLogRepo, FlashSaleRepo flashSaleRepo, AuctionRepo auctionRepo,
                               BundleRepo bundleRepo, OrderRepo orderRepo, ObjectMapper mapper) {
        this.settingRepo = settingRepo;
        this.productRepo = productRepo;
        this.promoRepo = promoRepo;
        this.botLogRepo = botLogRepo;
        this.flashSaleRepo = flashSaleRepo;
        this.auctionRepo = auctionRepo;
        this.bundleRepo = bundleRepo;
        this.orderRepo = orderRepo;
        this.mapper = mapper;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    public static String norm(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9:. ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public boolean isEnabled() { return "true".equalsIgnoreCase(getSetting("ai_enabled", "true")); }
    public boolean isMemoryEnabled() { return "true".equalsIgnoreCase(getSetting("ai_memory_enabled", "true")); }

    public double getTemperature() {
        try {
            double t = Double.parseDouble(getSetting("ai_temperature", "0.7"));
            return Math.max(0.1, Math.min(1.2, t));
        } catch (Exception e) { return 0.7; }
    }

    public String getApiKey() {
        String k = getSetting("ai_api_key", "");
        if (k.isBlank()) k = Optional.ofNullable(defaultApiKey).orElse("");
        if (k.isBlank()) k = Optional.ofNullable(System.getenv("GEMINI_API_KEY")).orElse("");
        return k.trim();
    }

    public String getModel() { return getSetting("ai_model", DEFAULT_MODEL); }
    public String getSystemPrompt() { return getSetting("ai_system_prompt", DEFAULT_SYSTEM_PROMPT); }

    private String getSetting(String key, String def) {
        return settingRepo.findById(key).map(s -> s.v).filter(v -> v != null && !v.isBlank()).orElse(def);
    }

    private void setSetting(String key, String val) {
        AppSetting s = new AppSetting();
        s.k = key; s.v = val;
        settingRepo.save(s);
    }

    public Map<String, Object> getConfig() {
        String key = getApiKey();
        String masked = key.length() > 8 ? key.substring(0, 4) + "..." + key.substring(key.length() - 4) : (key.isBlank() ? "" : "****");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", isEnabled());
        m.put("provider", "Google Gemini");
        m.put("model", getModel());
        m.put("availableModels", AVAILABLE_MODELS);
        m.put("temperature", getTemperature());
        m.put("memoryEnabled", isMemoryEnabled());
        m.put("hasApiKey", !key.isBlank());
        m.put("maskedApiKey", masked);
        m.put("systemPrompt", getSystemPrompt());
        return m;
    }

    public void saveConfig(Map<String, Object> req) {
        if (req.containsKey("enabled")) setSetting("ai_enabled", String.valueOf(req.get("enabled")));
        if (req.containsKey("apiKey")) {
            String k = String.valueOf(req.get("apiKey")).trim();
            if (!k.contains("...")) setSetting("ai_api_key", k);
        }
        if (req.containsKey("model")) setSetting("ai_model", String.valueOf(req.get("model")).trim());
        if (req.containsKey("systemPrompt")) setSetting("ai_system_prompt", String.valueOf(req.get("systemPrompt")).trim());
        if (req.get("temperature") instanceof Number n) {
            double t = Math.max(0.1, Math.min(1.2, n.doubleValue()));
            setSetting("ai_temperature", String.valueOf(t));
        }
        if (req.containsKey("memoryEnabled")) setSetting("ai_memory_enabled", String.valueOf(Boolean.TRUE.equals(req.get("memoryEnabled"))));
    }

    public AiResult consult(String query, User user, String session) {
        return consult(query, user, session, null, null);
    }

    public AiResult consult(String query, User user, String session, Long currentProductId, String currentPage) {
        String q = Optional.ofNullable(query).orElse("").trim();
        List<BotLog> history = isMemoryEnabled() && session != null && !session.isBlank()
                ? botLogRepo.findTop100BySessionOrderByIdAsc(session)
                : List.of();
        if (history.size() > 6) history = history.subList(history.size() - 6, history.size());

        Product currentProduct = currentProductId != null ? productRepo.findById(currentProductId).filter(p -> p.active).orElse(null) : null;
        String activeHoliday = detectActiveHoliday();

        List<Map<String, Object>> matchedProducts = findRelevantProducts(q, history, currentProduct);
        List<String> dynamicQuick = buildFollowUpQuick(q, currentProduct, activeHoliday);
        List<Map<String, Object>> clientCommands = detectClientCommands(q, matchedProducts, currentProduct);

        // Nếu tắt AI, fallback về engine nội bộ vẫn trả lời thân thiện
        String apiKey = getApiKey();
        if (isEnabled() && !apiKey.isBlank()) {
            try {
                String aiText = callGeminiApi(q, apiKey, getModel(), matchedProducts, history, currentProduct, user, activeHoliday, currentPage);
                if (aiText != null && !aiText.isBlank()) {
                    var offline = buildStructuredConsultation(q, matchedProducts, currentProduct, user, activeHoliday, dynamicQuick, clientCommands);
                    return new AiResult(aiText.trim(),
                            offline.products().isEmpty() ? matchedProducts : offline.products(),
                            dynamicQuick, true, getModel(),
                            offline.comparison(), offline.highlights(), offline.actions(),
                            offline.commands().isEmpty() ? clientCommands : offline.commands());
                }
            } catch (Exception e) {
                log.warn("Gemini API fallback to Ares Knowledge Engine 2.0: {}", e.getMessage());
            }
        }

        return buildStructuredConsultation(q, matchedProducts, currentProduct, user, activeHoliday, dynamicQuick, clientCommands);
    }

    private String detectActiveHoliday() {
        try {
            var opt = settingRepo.findById("appearance");
            if (opt.isPresent()) {
                Map<?, ?> m = mapper.readValue(opt.get().v, Map.class);
                String h = m.get("holiday") == null ? "none" : m.get("holiday").toString();
                boolean auto = Boolean.TRUE.equals(m.get("holidayAuto"));
                return AppearanceController.resolveEffectiveHoliday(h, auto);
            }
        } catch (Exception ignored) {}
        return "none";
    }

    private String callGeminiApi(String userQuery, String apiKey, String model,
                                 List<Map<String, Object>> relatedProducts,
                                 List<BotLog> history, Product currentProduct,
                                 User user, String holiday, String page) throws Exception {
        StringBuilder sys = new StringBuilder(getSystemPrompt());
        if (holiday != null && !"none".equals(holiday)) {
            sys.append("\n[Không khí lễ hội đang bật trên showroom]: ").append(holidayLabel(holiday));
        }
        if (currentProduct != null) {
            sys.append("\n[Khách đang xem sản phẩm]: ").append(currentProduct.name)
               .append(" | SKU ").append(currentProduct.sku)
               .append(" | Giá ").append(MailService.vnd(currentProduct.price))
               .append(" | Tỷ lệ ").append(Objects.toString(currentProduct.scale, "N/A"))
               .append(" | Chất liệu ").append(Objects.toString(currentProduct.material, "Hợp kim/ABS"))
               .append(" | Tồn kho ").append(currentProduct.stock)
               .append(" | Bảo hành ").append(currentProduct.warrantyMonths).append(" tháng.");
        } else if (page != null && !page.isBlank()) {
            sys.append("\n[Trang khách đang xem]: ").append(page);
        }
        if (user != null) {
            sys.append("\n[Khách hàng]: ").append(Objects.toString(user.fullName, "Thành viên"))
               .append(" | Hạng VIP: ").append(Objects.toString(user.tier, "Đồng"))
               .append(" | Điểm: ").append(user.points);
        }
        var liveFlash = flashSaleRepo.findAllByOrderByStartTimeDesc().stream().filter(FlashSale::isLive).limit(3).toList();
        if (!liveFlash.isEmpty()) {
            sys.append("\n[Flash Sale đang chạy]: ")
               .append(liveFlash.stream().map(f -> f.productName + " còn " + MailService.vnd(f.salePrice)).collect(Collectors.joining("; ")));
        }
        var liveAuc = auctionRepo.findAllByOrderByEndTimeAsc().stream().filter(a -> !a.cancelled && a.getStatus() == Enums.AuctionStatus.LIVE).limit(3).toList();
        if (!liveAuc.isEmpty()) {
            sys.append("\n[Đấu giá đang mở]: ")
               .append(liveAuc.stream().map(a -> a.title + " giá hiện tại " + MailService.vnd(a.currentPrice)).collect(Collectors.joining("; ")));
        }
        sys.append("\n[Sản phẩm liên quan trong kho]:\n").append(buildCatalogSummary(relatedProducts));

        List<Map<String, Object>> contents = new ArrayList<>();
        for (BotLog h : history) {
            if (h.question != null && !h.question.isBlank()) {
                contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", h.question))));
            }
            if (h.answer != null && !h.answer.isBlank()) {
                String shortAns = h.answer.length() > 600 ? h.answer.substring(0, 600) + "..." : h.answer;
                contents.add(Map.of("role", "model", "parts", List.of(Map.of("text", shortAns))));
            }
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", userQuery))));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("system_instruction", Map.of("parts", List.of(Map.of("text", sys.toString()))));
        payload.put("contents", contents);
        payload.put("generationConfig", Map.of("temperature", getTemperature(), "maxOutputTokens", 900));

        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(12))
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404 && !DEFAULT_MODEL.equals(model)) {
            log.info("Gemini model {} returned 404; retrying with {}", model, DEFAULT_MODEL);
            String fallbackUrl = "https://generativelanguage.googleapis.com/v1beta/models/" + DEFAULT_MODEL + ":generateContent?key=" + apiKey;
            HttpRequest retryReq = HttpRequest.newBuilder()
                    .uri(URI.create(fallbackUrl))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(12))
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                    .build();
            response = http.send(retryReq, HttpResponse.BodyHandlers.ofString());
        }
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            JsonNode candidates = mapper.readTree(response.body()).path("candidates");
            if (candidates.isArray() && !candidates.isEmpty()) {
                JsonNode parts = candidates.get(0).path("content").path("parts");
                if (parts.isArray() && !parts.isEmpty()) return parts.get(0).path("text").asText();
            }
        } else {
            log.warn("Gemini API returned status {}: {}", response.statusCode(), response.body());
        }
        return null;
    }

    private String buildCatalogSummary(List<Map<String, Object>> products) {
        if (products == null || products.isEmpty()) {
            return "Cửa hàng có hơn 50 mẫu xe mô hình Diecast (Hot Wheels, Mini GT, Tomica, Kyosho, Bburago, Maisto) và xe RC (Traxxas, WLtoys, ARRMA) từ 189.000đ trở lên.";
        }
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> p : products) {
            sb.append("- ").append(p.get("name"))
              .append(" (Giá: ").append(MailService.vnd(((Number) p.get("price")).longValue()))
              .append(", Tỷ lệ: ").append(Objects.toString(p.get("scale"), "N/A"))
              .append(", ").append(Boolean.TRUE.equals(p.get("inStock")) ? "Còn hàng" : "Tạm hết")
              .append(")\n");
        }
        return sb.toString();
    }

    private AiResult buildStructuredConsultation(String query, List<Map<String, Object>> matched,
                                                 Product currentProduct, User user,
                                                 String holiday, List<String> quick,
                                                 List<Map<String, Object>> commands) {
        String n = norm(query);
        List<Map<String, String>> actions = new ArrayList<>();
        List<Map<String, Object>> highlights = new ArrayList<>();

        // 0. Lệnh thao tác trực tiếp trên trang từ khách hàng (giỏ hàng, điều hướng, lọc, chế độ sáng/tối, trợ lý 3D)
        if (!commands.isEmpty()) {
            StringBuilder cmdMsg = new StringBuilder();
            for (Map<String, Object> cmd : commands) {
                String label = Objects.toString(cmd.get("label"), "Đã thực hiện thao tác");
                if (!cmdMsg.isEmpty()) cmdMsg.append("\n");
                cmdMsg.append("- **").append(label).append("**");
            }
            if (commands.stream().anyMatch(c -> List.of("ADD_TO_CART", "OPEN_CART", "SET_MODE", "SET_THEME", "FILTER_PRODUCTS", "NAVIGATE", "SCROLL_HIGHLIGHT", "QUICK_VIEW", "ADD_WISHLIST", "ADD_COMPARE", "START_AGENT_CHECKOUT", "APPLY_BEST_PROMO", "CLEAR_CART", "UPDATE_CART_QTY").contains(c.get("type")))) {
                return new AiResult(
                        "Mình đã thực hiện ngay theo yêu cầu của bạn:\n" + cmdMsg + "\nNếu cần thêm thao tác hay chốt đơn nhanh, cứ nhắn cho mình nhé!",
                        matched, quick, true, "ARES Shopping Agent", null, highlights, actions, commands
                );
            }
        }

        // 1. Hỏi trực tiếp về sản phẩm đang xem trên PDP
        if (currentProduct != null && hasAny(n, "xe nay", "mau nay", "san pham nay", "em nay", "chiec nay", "tu van mau xe dang xem", "chat lieu", "bao hanh", "mo cua", "pin", "kich thuoc")) {
            StringBuilder sb = new StringBuilder();
            sb.append("Thông tin chi tiết **").append(currentProduct.name).append("**:\n");
            if (currentProduct.brand != null) sb.append("- **Thương hiệu:** ").append(currentProduct.brand.name).append("\n");
            if (currentProduct.scale != null) sb.append("- **Tỷ lệ:** ").append(currentProduct.scale).append("\n");
            sb.append("- **Giá bán:** ").append(MailService.vnd(currentProduct.price)).append(currentProduct.stock > 0 ? " (Còn " + currentProduct.stock + " sp)" : " (Tạm hết hàng)").append("\n");
            if (currentProduct.material != null && !currentProduct.material.isBlank()) sb.append("- **Chất liệu:** ").append(currentProduct.material).append("\n");
            sb.append("- **Bảo hành:** ").append(currentProduct.warrantyMonths > 0 ? currentProduct.warrantyMonths + " tháng chính hãng" : "Đổi mới 7 ngày nếu lỗi NSX").append("\n");
            if (!currentProduct.specs.isEmpty()) {
                sb.append("- **Thông số nổi bật:** ")
                  .append(currentProduct.specs.entrySet().stream().limit(3).map(e -> e.getKey() + ": " + e.getValue()).collect(Collectors.joining(" · ")))
                  .append("\n");
            }
            sb.append("Bạn có thể bấm nút **+ Giỏ** ngay hoặc xem thêm phụ kiện tương thích phía dưới trang nhé!");
            actions.add(Map.of("label", "Vào Garage sưu tầm", "to", "/garage"));
            return new AiResult(sb.toString(), List.of(toMap(currentProduct)), quick, true, "Ares AI Engine 2.0 (Page Context)", null, highlights, actions);
        }

        // 2. So sánh có bảng cấu trúc (tỷ lệ hoặc 2 mẫu/hãng)
        if (hasAny(n, "so sanh", " vs ", "khac nhau", "nen chon")) {
            Map<String, Object> scaleCmp = buildScaleComparison(n);
            if (scaleCmp != null) {
                return new AiResult(
                        "Dưới đây là bảng so sánh chi tiết các tỷ lệ phổ biến tại ARES Toys để bạn chọn đúng nhu cầu trưng bày hoặc làm quà:",
                        matched, quick, true, "Ares AI Engine 2.0", scaleCmp, highlights,
                        List.of(Map.of("label", "Phòng thiết kế Kệ Ảo", "to", "/shelf-studio"), Map.of("label", "Tìm mẫu phù hợp", "to", "/finder"))
                );
            }
            if (matched.size() >= 2) {
                var p1 = productRepo.findById(((Number) matched.get(0).get("id")).longValue()).orElse(null);
                var p2 = productRepo.findById(((Number) matched.get(1).get("id")).longValue()).orElse(null);
                if (p1 != null && p2 != null) {
                    Map<String, Object> prodCmp = buildProductComparison(p1, p2);
                    return new AiResult(
                            "Mình đã đặt **" + p1.name + "** và **" + p2.name + "** lên bàn cân theo dữ liệu thực tế tại ARES Toys:",
                            List.of(toMap(p1), toMap(p2)), quick, true, "Ares AI Engine 2.0", prodCmp, highlights,
                            List.of(Map.of("label", "Mở trang So sánh đầy đủ", "to", "/compare"))
                    );
                }
            }
        }

        // 3. Flash Sale trực tiếp từ DB
        if (hasAny(n, "flash sale", "giam soc", "dang sale", "khuyen mai hot", "san sale")) {
            var live = flashSaleRepo.findAllByOrderByStartTimeDesc().stream().filter(FlashSale::isLive).limit(4).toList();
            List<Map<String, Object>> saleProds = new ArrayList<>();
            for (FlashSale fs : live) {
                productRepo.findById(fs.productId).filter(p -> p.active).ifPresent(p -> {
                    Map<String, Object> pm = toMap(p);
                    pm.put("price", fs.salePrice);
                    saleProds.add(pm);
                    highlights.add(Map.of("tag", "FLASH SALE", "title", p.name, "sub", MailService.vnd(fs.salePrice) + " · Còn " + Math.max(0, fs.quota - fs.sold) + " suất", "to", "/products/" + p.id));
                });
            }
            actions.add(Map.of("label", "Xem trang Khuyến mãi", "to", "/promotions"));
            String txt = live.isEmpty()
                    ? "Hiện chưa có khung giờ Flash Sale nào đang chạy, nhưng bạn vẫn có thể săn nhiều combo tiết kiệm và voucher tại mục Khuyến mãi!"
                    : "Hiện đang có **" + live.size() + " mẫu Flash Sale** giá cực tốt tại ARES Toys. Bạn có thể bấm **+ Giỏ** trực tiếp trên thẻ bên dưới trước khi hết suất nhé:";
            return new AiResult(txt, saleProds.isEmpty() ? matched : saleProds, quick, true, "Ares AI Engine 2.0 (Live DB)", null, highlights, actions);
        }

        // 4. Đấu giá trực tiếp & Proxy Bid
        if (hasAny(n, "dau gia", "auction", "xe hiem", "proxy")) {
            var liveAuc = auctionRepo.findAllByOrderByEndTimeAsc().stream().filter(a -> !a.cancelled && a.getStatus() == Enums.AuctionStatus.LIVE).limit(3).toList();
            for (Auction a : liveAuc) {
                highlights.add(Map.of("tag", "ĐẤU GIÁ LIVE", "title", a.title, "sub", "Giá hiện tại: " + MailService.vnd(a.currentPrice) + " · " + a.bidCount + " lượt", "to", "/auctions/" + a.id));
            }
            actions.add(Map.of("label", "Vào sàn Đấu giá", "to", "/auctions"));
            String txt = liveAuc.isEmpty()
                    ? "Hiện chưa có phiên đấu giá đang mở, bạn có thể xem các phiên sắp diễn ra hoặc vừa kết thúc tại sàn Đấu giá ARES."
                    : "ARES Toys đang có **" + liveAuc.size() + " phiên đấu giá** xe hiếm trực tiếp. Mẹo hay: bạn có thể bật **Đặt giá trần tự động (Proxy Bid)** để hệ thống tự giữ giá giúp bạn!";
            return new AiResult(txt, matched, quick, true, "Ares AI Engine 2.0 (Live Auctions)", null, highlights, actions);
        }

        // 5. Garage & Phòng thiết kế Kệ Ảo
        if (hasAny(n, "garage", "ke trung bay", "ke ao", "tu kinh", "showroom ao", "sap xep ke")) {
            actions.add(Map.of("label", "Phòng thiết kế Kệ Ảo", "to", "/shelf-studio"));
            actions.add(Map.of("label", "Garage sưu tầm của tôi", "to", "/garage"));
            return new AiResult(
                    "ARES Toys có 2 công cụ dành riêng cho người sưu tầm:\n- **Garage Sưu Tầm (/garage):** Nhập tự động xe từ đơn hàng ARES, theo dõi chi phí mua vs giá trị thị trường và mở link Showroom công khai.\n- **Phòng Kệ Ảo (/shelf-studio):** Nhập kích thước kệ (cm), chọn tủ kính LED, xếp thử xe theo tỷ lệ chuẩn và xuất ảnh PNG.",
                    matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        // 6. Combo tiết kiệm
        if (hasAny(n, "combo", "tiet kiem", "mua kem")) {
            var activeBundles = bundleRepo.findByActiveTrueOrderBySortOrderAsc().stream().limit(3).toList();
            for (Bundle b : activeBundles) {
                highlights.add(Map.of("tag", "COMBO", "title", b.title, "sub", Objects.toString(b.description, "Mua kèm ưu đãi"), "to", "/bundles"));
            }
            actions.add(Map.of("label", "Xem tất cả Combo", "to", "/bundles"));
            return new AiResult(
                    activeBundles.isEmpty()
                            ? "Bạn có thể xem thêm các gói mua kèm giảm giá trong trang Combo ưu đãi."
                            : "Shop đang có **" + activeBundles.size() + " gói Combo ưu đãi** giúp tiết kiệm đáng kể khi mua cùng lúc nhiều mẫu xe:",
                    matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        // 7. Thanh toán / Sandbox
        if (hasAny(n, "thanh toan", "momo", "zalopay", "onepay", "vnpay", "cod", "tra gop")) {
            actions.add(Map.of("label", "Mở trang Thanh toán", "to", "/checkout"));
            return new AiResult(
                    "ARES Toys hỗ trợ đầy đủ các hình thức thanh toán bảo mật:\n- **Ví MoMo / ZaloPay / OnePAY (ATM, Visa/Mastercard, QR):** Chuyển thẳng sang cổng chính thức & tự động đối soát.\n- **COD:** Nhận hàng kiểm tra rồi mới thanh toán.\n- **Trả góp 0%:** Áp dụng cho đơn đủ điều kiện qua thẻ tín dụng.",
                    matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        // 8. Tài khoản / Điểm thưởng VIP
        if (hasAny(n, "diem thuong", "hang vip", "thanh vien", "don gan nhat", "tai khoan cua toi")) {
            if (user == null) {
                actions.add(Map.of("label", "Đăng nhập ngay", "to", "/login"));
                return new AiResult("Bạn vui lòng đăng nhập để mình kiểm tra hạng VIP, điểm thưởng và đơn hàng gần nhất của bạn nhé!", List.of(), quick, true, "Ares AI Engine 2.0", null, highlights, actions);
            }
            var recent = orderRepo.findByUserIdOrderByCreatedAtDesc(user.id).stream().limit(2).toList();
            for (CustomerOrder o : recent) {
                highlights.add(Map.of("tag", o.status.name(), "title", "Đơn " + o.code, "sub", MailService.vnd(o.total) + " · " + o.paymentStatus.name(), "to", "/orders/" + o.code));
            }
            actions.add(Map.of("label", "Mở trang Phần thưởng", "to", "/rewards"));
            return new AiResult(
                    "Chào **" + user.fullName + "**! Tài khoản của bạn hiện đạt hạng **" + Objects.toString(user.tier, "Đồng") + "** với **" + user.points + " điểm** và ví tín dụng **" + MailService.vnd(user.storeCredit != null ? user.storeCredit : 0L) + "**.",
                    List.of(), quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        // 9. Tỷ lệ riêng lẻ
        if (hasAny(n, "1:64", "1 64", "ty le 64")) {
            return new AiResult("Tỷ lệ **1:64** (dài ~7–8 cm) nhỏ gọn, lý tưởng để xếp cả đội hình trên bàn làm việc hoặc tủ mica. Tại ARES Toys nổi bật nhất là **Hot Wheels Premium** (lốp cao su Real Riders), **Mini GT** (cực kỳ sắc nét) và **Tomica**. Mình gợi ý vài mẫu đang hot bên dưới:", matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions);
        }
        if (hasAny(n, "1:18", "1 18", "ty le 18")) {
            return new AiResult("Tỷ lệ **1:18** (dài ~25–28 cm) là dòng trưng bày cao cấp: mở được 2–4 cửa, nắp capo thấy rõ động cơ, nội thất chi tiết và đánh lái vô-lăng. Rất hợp đặt tủ kính phòng khách hoặc tặng sếp/đối tác.", matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions);
        }

        // 10. Xe RC
        if (hasAny(n, "rc", "dieu khien", "drift", "crawler", "buggy")) {
            actions.add(Map.of("label", "Xem toàn bộ Xe RC", "to", "/products?type=RC"));
            return new AiResult(
                    "Xe điều khiển **RC** tại ARES Toys dùng sóng **2.4GHz** chống trùng kênh:\n- **RC Drift:** Trượt cua mượt trên sàn phẳng.\n- **RC Crawler 4WD:** Leo dốc, vượt đá địa hình.\n- **RC Buggy / Short Course:** Tốc độ cao 40–60+ km/h.\nShop có sẵn pin LiPo, sạc cân bằng và phụ tùng thay thế chính hãng.",
                    matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        // 11. Quà tặng / Lễ hội (Noel, Tết, Valentine...)
        if (hasAny(n, "qua", "tang", "noel", "giang sinh", "tet", "valentine", "ngan sach", "duoi", "tam")) {
            String greeting = (holiday != null && !"none".equals(holiday))
                    ? "Nhân dịp **" + holidayLabel(holiday) + "**, "
                    : "";
            StringBuilder sb = new StringBuilder();
            sb.append(greeting).append("ARES Toys gợi ý nhanh theo ngân sách của bạn:\n");
            sb.append("- **Dưới 500K:** Hot Wheels Premium, Mini GT 1:64, Tomica hợp kim.\n");
            sb.append("- **500K – 1.5 triệu:** Mô hình 1:24 Bburago/Maisto mở cửa hoặc xe RC Drift.\n");
            sb.append("- **Trên 1.5 triệu:** Tuyệt phẩm 1:18 mở full chi tiết hoặc RC Traxxas tốc độ cao.\n");
            if (!matched.isEmpty()) sb.append("Các mẫu khớp đúng tiêu chí của bạn được đính kèm bên dưới:");
            actions.add(Map.of("label", "Chọn Thẻ Quà Tặng", "to", "/gift-cards"));
            return new AiResult(sb.toString(), matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions);
        }

        // 12. Bảo quản / chất liệu
        if (hasAny(n, "chat lieu", "hop kim", "zamak", "bao quan", "ve sinh")) {
            return new AiResult(
                    "Mô hình Diecast tại ARES Toys đúc từ **hợp kim kẽm Zamak** đầm tay kèm sơn tĩnh điện nhiều lớp.\nMẹo giữ xe như mới:\n- Trưng trong hộp mica/tủ kính chống bụi ẩm.\n- Lau bằng khăn microfiber hoặc cọ lông mềm, tránh cồn.\n- Tránh ánh nắng gắt chiếu trực tiếp thời gian dài.",
                    matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        // 13. Khớp sản phẩm cụ thể
        if (!matched.isEmpty()) {
            Map<String, Object> top = matched.get(0);
            return new AiResult(
                    "Mình tìm thấy **" + matched.size() + " mẫu** phù hợp với yêu cầu của bạn tại ARES Toys (nổi bật nhất là **" + top.get("name") + "** — " + MailService.vnd(((Number) top.get("price")).longValue()) + "). Bạn có thể xem nhanh hoặc bấm **+ Giỏ** trực tiếp bên dưới!",
                    matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions
            );
        }

        return new AiResult(
                "Xin chào! Mình là **Chuyên gia AI ARES 2.0**. Bạn có thể hỏi mình bất cứ điều gì như:\n- *\"Gợi ý quà Noel dưới 1 triệu\"*\n- *\"So sánh tỷ lệ 1:64 và 1:18\"*\n- *\"Lọc xe RC dưới 2 triệu\"* hoặc *\"Flash sale hôm nay có gì?\"*",
                matched, quick, true, "Ares AI Engine 2.0", null, highlights, actions, commands
        );
    }

    private List<Map<String, Object>> detectClientCommands(String query, List<Map<String, Object>> matched, Product currentProduct) {
        String n = norm(query);
        List<Map<String, Object>> cmds = new ArrayList<>();

        Map<String, Object> targetProduct = currentProduct != null
                ? toMap(currentProduct)
                : matched.stream().filter(p -> Boolean.TRUE.equals(p.get("inStock"))).findFirst().orElse(matched.isEmpty() ? null : matched.get(0));

        // 1. Tính số lượng & ý định đặt hàng tự động (Agent Express Checkout)
        int parsedQty = 1;
        Matcher qm = Pattern.compile("(\\d+)\\s*(?:chiec|cai|bo|hop|mau|xe|sp|mon)").matcher(n);
        if (qm.find()) {
            try { parsedQty = Math.max(1, Math.min(10, Integer.parseInt(qm.group(1)))); } catch (Exception ignored) {}
        }

        boolean wantsCheckout = hasAny(n, "dat hang", "mua luon", "chot don", "dat luon", "thanh toan luon", "thanh toan gio", "dat mua", "dat cho toi", "mua giup", "len don", "dat ngay");
        boolean wantsAddCart = !wantsCheckout && hasAny(n, "them xe nay vao gio", "them vao gio", "cho vao gio", "dat giup", "bo vao gio", "mua xe nay");

        if ((wantsAddCart || wantsCheckout) && targetProduct != null) {
            cmds.add(Map.of(
                    "type", "ADD_TO_CART",
                    "product", targetProduct,
                    "quantity", parsedQty,
                    "label", "Thêm " + parsedQty + " × " + targetProduct.get("name") + " vào giỏ"
            ));
        }
        if (wantsCheckout) {
            Map<String, Object> parsed = extractOrderSlots(query, n);
            Map<String, Object> coCmd = new LinkedHashMap<>();
            coCmd.put("type", "START_AGENT_CHECKOUT");
            if (targetProduct != null) coCmd.put("product", targetProduct);
            coCmd.put("quantity", parsedQty);
            coCmd.put("parsed", parsed);
            coCmd.put("label", Boolean.TRUE.equals(parsed.get("autoSubmit"))
                    ? "Tự động lên đơn đặt hàng ngay theo thông tin bạn cung cấp"
                    : "Mở bảng điền nhanh & chốt đơn trực tiếp trong chat");
            cmds.add(coCmd);
        }

        if (hasAny(n, "ap ma", "san ma", "tim ma tot nhat", "ap voucher", "toi uu giam gia")) {
            cmds.add(Map.of("type", "APPLY_BEST_PROMO", "label", "Tự động kiểm tra & gợi ý mã giảm giá tốt nhất"));
        }
        if (hasAny(n, "xoa gio hang", "lam trong gio", "huy gio")) {
            cmds.add(Map.of("type", "CLEAR_CART", "label", "Đã làm trống giỏ hàng"));
        }
        if (hasAny(n, "tang so luong", "doi so luong") && parsedQty >= 1) {
            cmds.add(Map.of("type", "UPDATE_CART_QTY", "quantity", parsedQty, "label", "Cập nhật số lượng trong giỏ thành " + parsedQty));
        }

        // 2. Mở giỏ hàng
        if (hasAny(n, "mo gio", "xem gio", "kiem tra gio")) {
            cmds.add(Map.of("type", "OPEN_CART", "label", "Mở giỏ hàng nhanh"));
        }

        // 3. Xem nhanh / Yêu thích / So sánh
        if (hasAny(n, "xem nhanh") && targetProduct != null) {
            cmds.add(Map.of("type", "QUICK_VIEW", "productId", targetProduct.get("id"), "label", "Mở xem nhanh " + targetProduct.get("name")));
        }
        if (hasAny(n, "luu yeu thich", "them yeu thich", "tha tim", "them vao yeu thich") && targetProduct != null) {
            cmds.add(Map.of("type", "ADD_WISHLIST", "product", targetProduct, "label", "Lưu " + targetProduct.get("name") + " vào Yêu thích"));
        }
        if (hasAny(n, "them vao so sanh", "so sanh xe nay") && targetProduct != null) {
            cmds.add(Map.of("type", "ADD_COMPARE", "product", targetProduct, "label", "Thêm " + targetProduct.get("name") + " vào So sánh"));
        }

        // 4. Lọc danh mục sản phẩm theo yêu cầu
        if (hasAny(n, "loc ", "loc xe", "mo danh muc", "cho xem tat ca xe", "tim tren trang", "xem xe rc", "xem xe 1:64", "xem xe 1:18")) {
            Map<String, String> qParams = new LinkedHashMap<>();
            if (n.contains("rc") || n.contains("dieu khien")) qParams.put("type", "RC");
            else if (n.contains("trung bay")) qParams.put("type", "DISPLAY");
            else if (n.contains("phu kien") || n.contains("pin")) qParams.put("grp", "ACCESSORY");
            else if (n.contains("mo hinh")) qParams.put("type", "MODEL");

            if (n.contains("1:64") || n.contains("1 64")) qParams.put("scale", "1:64");
            else if (n.contains("1:24") || n.contains("1 24")) qParams.put("scale", "1:24");
            else if (n.contains("1:18") || n.contains("1 18")) qParams.put("scale", "1:18");
            else if (n.contains("1:10") || n.contains("1 10")) qParams.put("scale", "1:10");

            Matcher under = Pattern.compile("(?:duoi|<|toi da)\\s*(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?").matcher(n);
            Matcher range = Pattern.compile("(?:tu\\s*)?(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?\\s*(?:den|-)\\s*(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?").matcher(n);
            if (range.find()) {
                qParams.put("price", parseMoney(range.group(1), range.group(2)) + "-" + parseMoney(range.group(3), range.group(4)));
            } else if (under.find()) {
                qParams.put("price", "0-" + parseMoney(under.group(1), under.group(2)));
            }
            if (hasAny(n, "re nhat", "gia tang")) qParams.put("sort", "price_asc");
            else if (hasAny(n, "dat nhat", "gia giam")) qParams.put("sort", "price_desc");
            else if (hasAny(n, "moi nhat")) qParams.put("sort", "newest");
            else if (hasAny(n, "ban chay")) qParams.put("sort", "bestseller");
            if (n.contains("con hang")) qParams.put("inStock", "1");

            cmds.add(Map.of("type", "FILTER_PRODUCTS", "query", qParams, "label", "Áp dụng bộ lọc trên trang Sản phẩm"));
        }

        // 5. Điều hướng tới các trang chức năng
        if (hasAny(n, "dua toi toi", "mo trang", "chuyen den trang", "vao trang", "di toi")) {
            String dest = null, lbl = null;
            if (hasAny(n, "thanh toan", "checkout")) { dest = "/checkout"; lbl = "Mở trang Thanh toán"; }
            else if (hasAny(n, "flash sale", "khuyen mai", "uu dai")) { dest = "/promotions"; lbl = "Mở trang Ưu đãi & Flash Sale"; }
            else if (hasAny(n, "dau gia", "auction")) { dest = "/auctions"; lbl = "Mở sàn Đấu giá"; }
            else if (hasAny(n, "ke ao", "ke trung bay")) { dest = "/shelf-studio"; lbl = "Mở Phòng thiết kế Kệ Ảo"; }
            else if (hasAny(n, "garage")) { dest = "/garage"; lbl = "Mở Garage Sưu tầm"; }
            else if (hasAny(n, "yeu thich")) { dest = "/wishlist"; lbl = "Mở Danh sách Yêu thích"; }
            else if (hasAny(n, "so sanh")) { dest = "/compare"; lbl = "Mở trang So sánh xe"; }
            else if (hasAny(n, "combo", "bundle")) { dest = "/bundles"; lbl = "Mở trang Combo ưu đãi"; }
            else if (hasAny(n, "qua tang", "gift card")) { dest = "/gift-cards"; lbl = "Mở Thẻ quà tặng"; }
            else if (hasAny(n, "ho tro", "support")) { dest = "/support"; lbl = "Mở Trung tâm Hỗ trợ"; }
            else if (hasAny(n, "trang chu", "home")) { dest = "/"; lbl = "Về Trang chủ"; }
            if (dest != null) cmds.add(Map.of("type", "NAVIGATE", "to", dest, "label", lbl));
        }

        // 6. Chế độ Sáng/Tối & Phiên bản giao diện
        if (hasAny(n, "che do toi", "dark mode", "bat nen toi")) {
            cmds.add(Map.of("type", "SET_MODE", "mode", "dark", "label", "Bật chế độ Tối (Dark mode)"));
        } else if (hasAny(n, "che do sang", "light mode", "bat nen sang")) {
            cmds.add(Map.of("type", "SET_MODE", "mode", "light", "label", "Bật chế độ Sáng (Light mode)"));
        }
        if (hasAny(n, "giao dien 2.0", "giao dien 2 0", "theme v2")) {
            cmds.add(Map.of("type", "SET_THEME", "theme", "v2", "label", "Chuyển sang giao diện 2.0 Racing Poster"));
        } else if (hasAny(n, "giao dien 1.0", "giao dien 1 0", "theme v1")) {
            cmds.add(Map.of("type", "SET_THEME", "theme", "v1", "label", "Chuyển sang giao diện 1.0 Collector Studio"));
        }

        // 7. Cuộn & Highlight vùng trang / hành vi Trợ lý 3D
        if (hasAny(n, "len dau trang", "cuon len dau")) {
            cmds.add(Map.of("type", "SCROLL_HIGHLIGHT", "target", "top", "label", "Cuộn lên đầu trang"));
        } else if (hasAny(n, "chi cho flash sale", "flash sale o dau")) {
            cmds.add(Map.of("type", "SCROLL_HIGHLIGHT", "target", "flash", "label", "Chỉ tới khu vực Flash Sale"));
        } else if (hasAny(n, "chi cho tim kiem", "o tim kiem o dau")) {
            cmds.add(Map.of("type", "SCROLL_HIGHLIGHT", "target", "search", "label", "Chỉ tới thanh tìm kiếm"));
        } else if (hasAny(n, "cuon xuong danh gia")) {
            cmds.add(Map.of("type", "SCROLL_HIGHLIGHT", "target", "reviews", "label", "Cuộn xuống phần Đánh giá"));
        }

        return cmds;
    }

    private Map<String, Object> extractOrderSlots(String rawQuery, String normQuery) {
        Map<String, Object> parsed = new LinkedHashMap<>();
        String q = Optional.ofNullable(rawQuery).orElse("");
        Matcher pm = Pattern.compile("\\b(0\\d{9})\\b").matcher(normQuery);
        if (pm.find()) parsed.put("phone", pm.group(1));

        Matcher em = Pattern.compile("([a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})").matcher(q);
        if (em.find()) parsed.put("email", em.group(1));

        String pay = "COD";
        if (hasAny(normQuery, "chuyen khoan", "vietqr", "ngan hang", "bank qr", "qr")) pay = "BANK_QR";
        else if (normQuery.contains("momo")) pay = "MOMO";
        else if (normQuery.contains("vnpay")) pay = "VNPAY";
        else if (normQuery.contains("zalopay")) pay = "ZALOPAY";
        parsed.put("paymentMethod", pay);

        String detectedCity = "";
        if (hasAny(normQuery, "tp hcm", "tphcm", "ho chi minh", "sai gon", "sg", "hcm")) detectedCity = "TP. Hồ Chí Minh";
        else if (hasAny(normQuery, "ha noi", "hn")) detectedCity = "Hà Nội";
        else {
            for (String c : com.ares.shop.web.CatalogController.cities()) {
                if (normQuery.contains(norm(c))) { detectedCity = c; break; }
            }
        }
        if (!detectedCity.isEmpty()) parsed.put("city", detectedCity);

        Matcher am = Pattern.compile("(?i)(?:giao về|giao đến|địa chỉ|ship về|nhận tại|giao tới)\\s+([^,.;\\n]{5,120})").matcher(q);
        if (am.find()) parsed.put("shippingAddress", am.group(1).trim());

        Matcher nm = Pattern.compile("(?i)(?:tên|người nhận|cho anh|cho chị|khách)\\s+([^,.;0-9\\n]{2,45})").matcher(q);
        if (nm.find()) parsed.put("buyerName", nm.group(1).trim());

        boolean autoSubmit = hasAny(normQuery, "dat luon", "chot don luon", "chot luon")
                && parsed.containsKey("phone")
                && parsed.containsKey("shippingAddress");
        parsed.put("autoSubmit", autoSubmit);
        return parsed;
    }

    private Map<String, Object> buildScaleComparison(String n) {
        boolean mentionsTwoScales = (n.contains("64") && (n.contains("18") || n.contains("24") || n.contains("43")))
                || (n.contains("18") && (n.contains("24") || n.contains("43")))
                || n.contains("cac ty le");
        if (!mentionsTwoScales) return null;
        Map<String, Object> cmp = new LinkedHashMap<>();
        cmp.put("title", "So sánh các tỷ lệ mô hình phổ biến");
        cmp.put("columns", List.of("Tiêu chí", "1:64 (Bỏ túi)", "1:24 (Trung)", "1:18 (Showroom)"));
        cmp.put("rows", List.of(
                List.of("Chiều dài", "7 – 8 cm", "18 – 20 cm", "25 – 28 cm"),
                List.of("Chi tiết mở", "Hiếm mở cửa", "Mở 2 cửa, capo", "Mở full cửa + động cơ"),
                List.of("Khoảng giá", "150K – 600K", "400K – 1.2Tr", "1.5Tr – 8Tr+"),
                List.of("Phù hợp nhất", "Bàn làm việc, chơi số lượng", "Mới chơi, quà tặng", "Tủ kính cao cấp, tặng sếp")
        ));
        return cmp;
    }

    private Map<String, Object> buildProductComparison(Product p1, Product p2) {
        Map<String, Object> cmp = new LinkedHashMap<>();
        cmp.put("title", "So sánh 2 mẫu xe");
        cmp.put("columns", List.of("Tiêu chí", shortName(p1.name), shortName(p2.name)));
        cmp.put("rows", List.of(
                List.of("Giá bán", MailService.vnd(p1.price), MailService.vnd(p2.price)),
                List.of("Thương hiệu", p1.brand != null ? p1.brand.name : "—", p2.brand != null ? p2.brand.name : "—"),
                List.of("Tỷ lệ / Loại", Objects.toString(p1.scale, p1.type), Objects.toString(p2.scale, p2.type)),
                List.of("Tồn kho", p1.stock > 0 ? "Còn " + p1.stock : "Hết hàng", p2.stock > 0 ? "Còn " + p2.stock : "Hết hàng"),
                List.of("Bảo hành", p1.warrantyMonths + " tháng", p2.warrantyMonths + " tháng")
        ));
        return cmp;
    }

    private static String shortName(String s) {
        if (s == null) return "Mẫu xe";
        return s.length() <= 22 ? s : s.substring(0, 20) + "…";
    }

    private List<Map<String, Object>> findRelevantProducts(String q, List<BotLog> history, Product currentProduct) {
        String n = norm(q);
        // Nếu hỏi follow-up ngắn ("rẻ hơn", "mẫu khác", "còn nữa không") -> mượn ngữ cảnh câu trước
        if (hasAny(n, "re hon", "mau khac", "con mau nao", "loai khac") && !history.isEmpty()) {
            String prev = norm(history.get(history.size() - 1).question);
            if (!prev.isBlank()) n = n + " " + prev;
        }

        List<String> words = Arrays.stream(n.split(" "))
                .filter(w -> w.length() > 1 && !STOP.contains(w))
                .toList();

        Long minPrice = null, maxPrice = null;
        Matcher range = Pattern.compile("(?:tu\\s*)?(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?\\s*(?:den|-)\\s*(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?").matcher(n);
        if (range.find()) {
            minPrice = parseMoney(range.group(1), range.group(2));
            maxPrice = parseMoney(range.group(3), range.group(4));
        } else {
            Matcher under = Pattern.compile("(?:duoi|<|toi da|tam)\\s*(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?").matcher(n);
            if (under.find()) {
                long v = parseMoney(under.group(1), under.group(2));
                if (n.contains("tam ")) { minPrice = Math.round(v * 0.65); maxPrice = Math.round(v * 1.3); }
                else maxPrice = v;
            }
            Matcher over = Pattern.compile("(?:tren|>|tu)\\s*(\\d+(?:[.,]\\d+)?)\\s*(k|tr|trieu)?").matcher(n);
            if (over.find() && maxPrice == null) minPrice = parseMoney(over.group(1), over.group(2));
        }

        boolean sortPriceAsc = hasAny(n, "re nhat", "re hon", "gia mem", "thap nhat");
        boolean sortPriceDesc = hasAny(n, "dat nhat", "cao cap nhat", "xin nhat");
        boolean wantGiftFallback = hasAny(n, "qua", "tang", "noel", "giang sinh", "tet", "valentine");

        final Long fMin = minPrice, fMax = maxPrice;
        List<Product> activeList = productRepo.findAll().stream()
                .filter(p -> p.active && (fMin == null || p.price >= fMin) && (fMax == null || p.price <= fMax))
                .toList();

        List<Map.Entry<Product, Long>> scored = activeList.stream().map(p -> {
            String hay = norm(p.name + " " + (p.brand == null ? "" : p.brand.name) + " " + p.type + " " + p.scale + " " + p.grp + " " + Objects.toString(p.description, ""));
            long sc = words.stream().filter(hay::contains).count();
            if (words.isEmpty() && (fMin != null || fMax != null || sortPriceAsc || sortPriceDesc || wantGiftFallback)) sc = 1;
            if (wantGiftFallback && p.stock > 0 && sc == 0) sc = p.featured ? 2 : 1;
            if (currentProduct != null && !p.id.equals(currentProduct.id) && p.type != null && p.type.equals(currentProduct.type) && sc > 0) sc++;
            return Map.entry(p, sc);
        }).filter(e -> e.getValue() > 0).toList();

        Comparator<Map.Entry<Product, Long>> cmp;
        if (sortPriceAsc) cmp = Comparator.comparingLong(e -> e.getKey().price);
        else if (sortPriceDesc) cmp = Comparator.<Map.Entry<Product, Long>>comparingLong(e -> e.getKey().price).reversed();
        else cmp = (a, b) -> a.getValue().equals(b.getValue()) ? Integer.compare(b.getKey().sold, a.getKey().sold) : Long.compare(b.getValue(), a.getValue());

        return scored.stream().sorted(cmp).limit(4).map(e -> toMap(e.getKey())).collect(Collectors.toList());
    }

    private static long parseMoney(String numStr, String unit) {
        double v = Double.parseDouble(numStr.replace(',', '.'));
        if ("k".equals(unit)) return Math.round(v * 1_000);
        if (unit != null) return Math.round(v * 1_000_000);
        return v < 1000 ? Math.round(v * 1_000_000) : Math.round(v);
    }

    private Map<String, Object> toMap(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.id);
        m.put("name", p.name);
        m.put("price", p.price);
        m.put("image", p.images.isEmpty() ? "" : p.images.get(0));
        m.put("stock", p.stock);
        m.put("inStock", p.stock > 0);
        m.put("scale", p.scale);
        m.put("brand", p.brand != null ? p.brand.name : "");
        return m;
    }

    private List<String> buildFollowUpQuick(String q, Product currentProduct, String holiday) {
        String n = norm(q);
        List<String> list = new ArrayList<>();
        if (currentProduct != null) list.add("Tư vấn mẫu xe đang xem");
        if (n.contains("rc") || n.contains("dieu khien")) {
            list.addAll(List.of("Xe RC dưới 2 triệu", "Flash sale hôm nay", "So sánh tỷ lệ 1:64 và 1:18", "Gặp nhân viên"));
            return list;
        }
        if (n.contains("ty le") || n.contains("so sanh")) {
            list.addAll(List.of("Xe 1:64 dưới 500k", "Xe 1:18 mở full cửa", "Thiết kế Kệ Ảo", "Flash sale hôm nay"));
            return list;
        }
        if (holiday != null && !"none".equals(holiday)) {
            list.add("Gợi ý quà " + holidayLabel(holiday) + " dưới 1tr");
        }
        list.addAll(List.of("Flash sale hôm nay", "Phiên đấu giá đang mở", "So sánh tỷ lệ 1:64 và 1:18", "Garage & Kệ Ảo", "Gặp nhân viên"));
        return list.stream().distinct().limit(5).toList();
    }

    private static boolean hasAny(String n, String... ks) {
        for (String k : ks) if (n.contains(k)) return true;
        return false;
    }

    private static String holidayLabel(String h) {
        return switch (h) {
            case "christmas" -> "Giáng Sinh / Noel";
            case "tet" -> "Tết Nguyên Đán";
            case "spring" -> "Mùa Xuân / Hoa Đào";
            case "valentine" -> "Valentine 14/2";
            case "midautumn" -> "Tết Trung Thu";
            case "halloween" -> "Halloween";
            case "national" -> "Lễ 30/4 – 2/9";
            case "blackfriday" -> "Black Friday";
            case "kitty" -> "Hello Kitty Racing";
            default -> "Ngày lễ";
        };
    }

    private static final Set<String> STOP = Set.of(
            "cho", "toi", "minh", "ban", "shop", "co", "khong", "la", "gi", "nao", "the", "voi", "mot",
            "can", "muon", "tim", "mua", "xem", "ve", "cua", "va", "hay", "duoc", "nhe", "a", "oi", "em",
            "anh", "chi", "hoi", "o", "dau", "bao", "nhieu", "gia", "san", "pham", "loai", "nhung", "cac"
    );
}
