package com.ares.shop.service.bot;

import com.ares.shop.service.bot.BotHubTypes.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Zalo Channel Adapter hỗ trợ 2 chế độ trên cùng 1 luồng Bot Hub:
 * 1) PERSONAL_QR: Đăng nhập bằng tài khoản Zalo cá nhân qua mã QR (bridge zca-js localhost:8787)
 *    -> Bot dùng chính tài khoản Zalo của bạn để nghe và trả lời tin nhắn 2 chiều.
 * 2) BOT_API: Zalo Bot Platform chính thức (bot-api.zaloplatforms.com) + Webhook.
 */
@Service
public class ZaloBotClient implements ChannelAdapter {
    private static final String BASE = "https://bot-api.zaloplatforms.com";

    private final BotConfigService configService;
    private final BotCommandRouter router;
    private final boolean pollingEnabled;
    private final String bridgeUrl;
    private final String bridgeSecret;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Thread pollThread;
    private volatile String lastError = "";
    private volatile LocalDateTime lastActivity;

    public ZaloBotClient(BotConfigService configService,
                         BotCommandRouter router,
                         @Value("${app.bots.polling.enabled:true}") boolean pollingEnabled,
                         @Value("${app.bots.zalo.bridge-url:http://127.0.0.1:8787}") String bridgeUrl,
                         @Value("${app.bots.zalo.bridge-secret:ares-local-zalo-bridge}") String bridgeSecret) {
        this.configService = configService;
        this.router = router;
        this.pollingEnabled = pollingEnabled;
        this.bridgeUrl = bridgeUrl == null ? "http://127.0.0.1:8787" : bridgeUrl.replaceFirst("/$", "");
        this.bridgeSecret = bridgeSecret == null ? "" : bridgeSecret;
    }

    @PostConstruct
    public void init() {
        configService.addReloadListener(this::reload);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        reload();
    }

    @PreDestroy
    public void shutdown() {
        stopPolling();
    }

    @Override
    public String platform() { return "ZALO"; }

    public String bridgeSecret() { return bridgeSecret; }

    private static boolean isPersonalMode(PlatformConfig pc) {
        return pc == null || pc.mode == null || pc.mode.isBlank() || "PERSONAL_QR".equalsIgnoreCase(pc.mode);
    }

    @Override
    public boolean isConfigured() {
        PlatformConfig pc = configService.load().zalo;
        if (!pc.enabled) return false;
        if (isPersonalMode(pc)) {
            if (!pollingEnabled) return true;
            Map<String, Object> st = qrStatus();
            return Boolean.TRUE.equals(st.get("loggedIn"));
        }
        return pc.token != null && !pc.token.isBlank();
    }

    @Override
    public boolean isRunning() {
        PlatformConfig pc = configService.load().zalo;
        if (isPersonalMode(pc)) {
            if (!pollingEnabled || !pc.enabled) return false;
            return Boolean.TRUE.equals(qrStatus().get("loggedIn"));
        }
        return running.get();
    }

    public synchronized void reload() {
        stopPolling();
        PlatformConfig pc = configService.load().zalo;
        if (!pollingEnabled || !pc.enabled) return;
        if (isPersonalMode(pc)) {
            Map<String, Object> st = qrStatus();
            if (Boolean.TRUE.equals(st.get("loggedIn")) && st.get("account") instanceof Map<?, ?> acc) {
                Object name = acc.get("name");
                if (name != null && !String.valueOf(name).isBlank()) {
                    configService.updateBotName("ZALO", String.valueOf(name));
                }
            }
            return;
        }
        if (pc.token == null || pc.token.isBlank()) return;
        fetchBotIdentity();
        running.set(true);
        Thread t = new Thread(this::pollLoop, "ares-zalo-bot");
        t.setDaemon(true);
        pollThread = t;
        t.start();
    }

    private void stopPolling() {
        running.set(false);
        Thread t = pollThread;
        pollThread = null;
        if (t != null) t.interrupt();
    }

    // ===== Personal Zalo QR Bridge Controls =====

    @SuppressWarnings("unchecked")
    public Map<String, Object> qrStatus() {
        if (!pollingEnabled) {
            return Map.of("bridgeOnline", false, "loggedIn", false, "state", "TEST_DISABLED");
        }
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(bridgeUrl + "/status"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            Map<String, Object> data = json.readValue(resp.body(), Map.class);
            if (Boolean.TRUE.equals(data.get("loggedIn")) && data.get("account") instanceof Map<?, ?> acc) {
                Object name = acc.get("name");
                if (name != null && !String.valueOf(name).isBlank()) {
                    configService.updateBotName("ZALO", String.valueOf(name));
                }
            }
            return data;
        } catch (Exception e) {
            return Map.of(
                    "bridgeOnline", false,
                    "loggedIn", false,
                    "state", "BRIDGE_OFFLINE",
                    "lastError", "Zalo QR Bridge (cổng 8787) chưa chạy"
            );
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> qrStart() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(bridgeUrl + "/qr/start"))
                    .timeout(Duration.ofSeconds(15))
                    .header("X-Bridge-Secret", bridgeSecret)
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            return json.readValue(resp.body(), Map.class);
        } catch (Exception e) {
            return Map.of(
                    "bridgeOnline", false,
                    "loggedIn", false,
                    "state", "BRIDGE_OFFLINE",
                    "lastError", "Không kết nối được Zalo QR Bridge tại " + bridgeUrl
            );
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> qrLogout() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(bridgeUrl + "/logout"))
                    .timeout(Duration.ofSeconds(6))
                    .header("X-Bridge-Secret", bridgeSecret)
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            return json.readValue(resp.body(), Map.class);
        } catch (Exception e) {
            return Map.of("bridgeOnline", false, "loggedIn", false, "lastError", e.getMessage());
        }
    }

    public BotReply handlePersonalEvent(JsonNode evt) {
        if (evt == null) return null;
        String chatId = evt.path("chatId").asText("").trim();
        String fromId = evt.path("externalUserId").asText(chatId).trim();
        String senderName = evt.path("senderName").asText(fromId);
        String text = evt.path("text").asText("").trim();
        if (chatId.isBlank() || text.isBlank()) return null;
        lastActivity = LocalDateTime.now();
        return router.handle(new IncomingBotMessage("ZALO", chatId, fromId, senderName, text, null, false));
    }

    // ===== Official Bot API Polling & Webhook =====

    private void fetchBotIdentity() {
        try {
            String token = configService.load().zalo.token;
            JsonNode res = callApi(token, "getMe", Map.of(), Duration.ofSeconds(10));
            if (res != null && res.path("ok").asBoolean(false)) {
                JsonNode r = res.path("result");
                String name = r.path("account_name").asText(r.path("name").asText(r.path("username").asText("")));
                if (!name.isBlank()) configService.updateBotName("ZALO", name);
                lastError = "";
            }
        } catch (Exception e) {
            lastError = e.getMessage();
        }
    }

    private void pollLoop() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                PlatformConfig pc = configService.load().zalo;
                if (!pc.enabled || isPersonalMode(pc) || pc.token == null || pc.token.isBlank()) break;
                JsonNode res = callApi(pc.token, "getUpdates", Map.of("timeout", 20), Duration.ofSeconds(28));
                if (res != null && res.path("ok").asBoolean(false)) {
                    lastError = "";
                    JsonNode result = res.path("result");
                    if (result.isArray()) {
                        for (JsonNode item : result) processEvent(pc.token, item);
                    } else if (result.isObject() && !result.isEmpty()) {
                        processEvent(pc.token, result);
                    }
                } else if (res != null && !res.path("description").asText("").isBlank()) {
                    lastError = res.path("description").asText();
                    Thread.sleep(4000);
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                lastError = e.getMessage();
                try { Thread.sleep(4000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
            }
        }
        running.set(false);
    }

    public BotReply handleWebhookUpdate(JsonNode payload) {
        PlatformConfig pc = configService.load().zalo;
        return processEvent(pc.token, payload);
    }

    private BotReply processEvent(String token, JsonNode evt) {
        if (evt == null || evt.isMissingNode() || evt.isNull()) return null;
        JsonNode msg = evt.path("message");
        String text = msg.path("text").asText(evt.path("text").asText("")).trim();
        if (text.isBlank()) return null;

        String chatId = msg.path("chat").path("id").asText("");
        String fromId = msg.path("from").path("id").asText("");
        String senderName = msg.path("from").path("display_name").asText(msg.path("from").path("name").asText(""));
        if (chatId.isBlank()) {
            fromId = evt.path("sender").path("id").asText(fromId);
            chatId = fromId;
        }
        if (chatId.isBlank()) return null;
        if (fromId.isBlank()) fromId = chatId;

        lastActivity = LocalDateTime.now();
        BotReply reply = router.handle(new IncomingBotMessage("ZALO", chatId, fromId, senderName, text, null, false));
        if (token != null && !token.isBlank()) {
            sendViaBotApi(token, chatId, reply);
        }
        return reply;
    }

    @Override
    public boolean sendReply(String chatId, BotReply reply) {
        PlatformConfig pc = configService.load().zalo;
        if (!pc.enabled || chatId == null || chatId.isBlank()) return false;
        if (isPersonalMode(pc)) {
            return sendViaPersonalBridge(chatId.trim(), reply);
        }
        if (pc.token == null || pc.token.isBlank()) return false;
        return sendViaBotApi(pc.token, chatId.trim(), reply);
    }

    @Override
    public Map<String, Object> testSend(String chatId, BotReply reply) {
        PlatformConfig pc = configService.load().zalo;
        String target = (chatId == null || chatId.isBlank()) ? firstId(pc.adminChatIds) : chatId.trim();
        if (isPersonalMode(pc)) {
            Map<String, Object> qr = qrStatus();
            if (!Boolean.TRUE.equals(qr.get("loggedIn"))) {
                return Map.of("ok", false, "error", "Hãy bấm 'Tạo mã QR đăng nhập Zalo' và quét bằng tài khoản Zalo trước.");
            }
            if (target.isBlank() && qr.get("account") instanceof Map<?, ?> acc && acc.get("uid") != null) {
                target = String.valueOf(acc.get("uid"));
            }
            if (target.isBlank()) {
                return Map.of("ok", false, "error", "Nhập Zalo Chat ID hoặc Admin ID nhận thử (hoặc nhắn /id vào bot).");
            }
            boolean ok = sendViaPersonalBridge(target, reply);
            return ok ? Map.of("ok", true, "chatId", target, "botName", pc.botName == null ? "" : pc.botName)
                      : Map.of("ok", false, "error", lastError.isBlank() ? "Không gửi được qua Zalo QR Bridge" : lastError);
        }
        if (pc.token == null || pc.token.isBlank()) return Map.of("ok", false, "error", "Chưa nhập Zalo Bot Token");
        if (target.isBlank()) return Map.of("ok", false, "error", "Nhập Zalo Chat ID nhận thử hoặc Admin Chat ID");
        fetchBotIdentity();
        boolean ok = sendViaBotApi(pc.token, target, reply);
        return ok ? Map.of("ok", true, "chatId", target, "botName", pc.botName == null ? "" : pc.botName)
                  : Map.of("ok", false, "error", lastError.isBlank() ? "Zalo Bot API từ chối gửi tin" : lastError);
    }

    @Override
    public Map<String, Object> runtimeStatus() {
        PlatformConfig pc = configService.load().zalo;
        boolean personal = isPersonalMode(pc);
        if (personal) {
            Map<String, Object> qr = qrStatus();
            boolean loggedIn = Boolean.TRUE.equals(qr.get("loggedIn"));
            String err = lastError.isBlank() ? String.valueOf(qr.getOrDefault("lastError", "")) : lastError;
            String act = lastActivity != null ? lastActivity.toString() : String.valueOf(qr.getOrDefault("lastActivity", ""));
            return Map.of(
                    "platform", "ZALO",
                    "enabled", pc.enabled,
                    "configured", loggedIn,
                    "running", pc.enabled && loggedIn,
                    "mode", "Tài khoản cá nhân (QR)",
                    "botName", pc.botName == null ? "" : pc.botName,
                    "lastError", err == null ? "" : err,
                    "lastActivity", act == null ? "" : act
            );
        }
        return Map.of(
                "platform", "ZALO",
                "enabled", pc.enabled,
                "configured", pc.token != null && !pc.token.isBlank(),
                "running", running.get(),
                "mode", pollingEnabled ? "Zalo Bot API (Token)" : "Webhook",
                "botName", pc.botName == null ? "" : pc.botName,
                "lastError", lastError,
                "lastActivity", lastActivity == null ? "" : lastActivity.toString()
        );
    }

    private boolean sendViaPersonalBridge(String chatId, BotReply reply) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("chatId", chatId);
            payload.put("text", formatZaloText(reply));
            if (reply.imageUrl() != null && reply.imageUrl().startsWith("http")) {
                payload.put("imageUrl", reply.imageUrl());
            }
            String raw = json.writeValueAsString(payload);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(bridgeUrl + "/send"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("X-Bridge-Secret", bridgeSecret)
                    .POST(HttpRequest.BodyPublishers.ofString(raw))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            JsonNode n = json.readTree(resp.body());
            boolean ok = resp.statusCode() >= 200 && resp.statusCode() < 300 && n.path("ok").asBoolean(false);
            if (!ok) lastError = n.path("error").asText("Zalo QR send failed");
            else lastError = "";
            return ok;
        } catch (Exception e) {
            lastError = e.getMessage();
            return false;
        }
    }

    private boolean sendViaBotApi(String token, String chatId, BotReply reply) {
        try {
            String formatted = formatZaloText(reply);
            JsonNode res = callApi(token, "sendMessage", Map.of(
                    "chat_id", chatId,
                    "text", formatted
            ), Duration.ofSeconds(10));
            boolean ok = res != null && res.path("ok").asBoolean(false);
            if (!ok && res != null) lastError = res.path("description").asText("Zalo sendMessage failed");
            else if (ok) lastError = "";
            return ok;
        } catch (Exception e) {
            lastError = e.getMessage();
            return false;
        }
    }

    public static String formatZaloText(BotReply reply) {
        StringBuilder sb = new StringBuilder(reply.text() == null ? "" : reply.text().replace("**", ""));
        if (reply.buttons() != null && !reply.buttons().isEmpty()) {
            sb.append("\n\n⚡ Lệnh nhanh (copy gửi lại):\n");
            for (ActionButton b : reply.buttons()) {
                String cmd = buttonToCommand(b.actionCode());
                if (cmd != null) sb.append("• ").append(b.label()).append(": ").append(cmd).append("\n");
            }
        }
        String text = sb.toString().trim();
        return text.length() > 1950 ? text.substring(0, 1950) : text;
    }

    private static String buttonToCommand(String actionCode) {
        if (actionCode == null) return null;
        if ("CMD:DONCHO".equals(actionCode)) return "/doncho";
        if ("CMD:STATS".equals(actionCode)) return "/stats";
        if ("CMD:RETURNS".equals(actionCode)) return "/doitra";
        if ("CMD:TICKETS".equals(actionCode)) return "/ticket";
        if (actionCode.startsWith("ORD:")) {
            String[] p = actionCode.split(":", 3);
            if (p.length == 3) {
                return switch (p[1]) {
                    case "CONFIRM" -> "/duyet " + p[2];
                    case "RECONCILE" -> "/tra " + p[2];
                    case "SHIP" -> "/giao " + p[2];
                    case "COMPLETE" -> "/hoanthanh " + p[2];
                    case "PAID" -> "/paid " + p[2];
                    case "CANCEL" -> "/huy " + p[2];
                    default -> null;
                };
            }
        }
        if (actionCode.startsWith("RET:")) {
            String[] p = actionCode.split(":", 3);
            if (p.length == 3) {
                return switch (p[1]) {
                    case "APPROVE" -> "/duyetdoitra " + p[2];
                    case "REJECT" -> "/tuchoidoitra " + p[2];
                    case "REFUND" -> "/hoantien " + p[2];
                    default -> null;
                };
            }
        }
        return null;
    }

    private JsonNode callApi(String token, String method, Map<String, Object> body, Duration timeout) throws Exception {
        String raw = json.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/bot" + token + "/" + method))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(raw))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        return json.readTree(resp.body());
    }

    private static String firstId(String csv) {
        if (csv == null) return "";
        for (String p : csv.split("[,;\\s]+")) {
            if (!p.isBlank()) return p.trim();
        }
        return "";
    }
}
