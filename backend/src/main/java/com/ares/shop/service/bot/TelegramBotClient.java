package com.ares.shop.service.bot;

import com.ares.shop.service.bot.BotHubTypes.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class TelegramBotClient implements ChannelAdapter {
    private static final Logger log = LoggerFactory.getLogger(TelegramBotClient.class);

    private final BotConfigService configService;
    private final BotCommandRouter router;
    private final boolean pollingEnabled;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Thread pollThread;
    private volatile long offset = 0;
    private volatile String lastError = "";
    private volatile LocalDateTime lastActivity;

    public TelegramBotClient(BotConfigService configService,
                             BotCommandRouter router,
                             @Value("${app.bots.polling.enabled:true}") boolean pollingEnabled) {
        this.configService = configService;
        this.router = router;
        this.pollingEnabled = pollingEnabled;
    }

    @PostConstruct
    public void init() {
        configService.addReloadListener(this::reload);
        reload();
    }

    @PreDestroy
    public void shutdown() {
        stopPolling();
    }

    @Override
    public String platform() { return "TELEGRAM"; }

    @Override
    public boolean isConfigured() {
        PlatformConfig pc = configService.load().telegram;
        return pc.enabled && pc.token != null && !pc.token.isBlank();
    }

    @Override
    public boolean isRunning() { return running.get(); }

    public synchronized void reload() {
        stopPolling();
        if (!pollingEnabled || !isConfigured()) return;
        fetchBotIdentity();
        running.set(true);
        Thread t = new Thread(this::pollLoop, "ares-telegram-bot");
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

    private void fetchBotIdentity() {
        try {
            String token = configService.load().telegram.token;
            JsonNode res = callApi(token, "getMe", Map.of(), Duration.ofSeconds(10));
            if (res != null && res.path("ok").asBoolean(false)) {
                String username = res.path("result").path("username").asText("");
                if (!username.isBlank()) configService.updateBotName("TELEGRAM", "@" + username);
                lastError = "";
            }
        } catch (Exception e) {
            lastError = e.getMessage();
        }
    }

    private void pollLoop() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                PlatformConfig pc = configService.load().telegram;
                if (!pc.enabled || pc.token == null || pc.token.isBlank()) break;
                Map<String, Object> body = Map.of(
                        "offset", offset,
                        "timeout", 20,
                        "allowed_updates", List.of("message", "callback_query")
                );
                JsonNode res = callApi(pc.token, "getUpdates", body, Duration.ofSeconds(28));
                if (res != null && res.path("ok").asBoolean(false)) {
                    lastError = "";
                    for (JsonNode upd : res.path("result")) {
                        long uid = upd.path("update_id").asLong(0);
                        if (uid >= offset) offset = uid + 1;
                        processUpdate(pc.token, upd);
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

    public BotReply handleWebhookUpdate(JsonNode upd) {
        PlatformConfig pc = configService.load().telegram;
        return processUpdate(pc.token, upd);
    }

    private BotReply processUpdate(String token, JsonNode upd) {
        if (upd == null) return null;
        lastActivity = LocalDateTime.now();

        JsonNode cb = upd.path("callback_query");
        if (!cb.isMissingNode() && !cb.isNull()) {
            String cbId = cb.path("id").asText("");
            String data = cb.path("data").asText("");
            JsonNode msg = cb.path("message");
            String chatId = msg.path("chat").path("id").asText("");
            long messageId = msg.path("message_id").asLong(0);
            String fromId = cb.path("from").path("id").asText(chatId);
            String sender = displayName(cb.path("from"));
            BotReply reply = router.handle(new IncomingBotMessage("TELEGRAM", chatId, fromId, sender, "", data, false));
            if (token != null && !token.isBlank()) {
                safeCall(token, "answerCallbackQuery", Map.of("callback_query_id", cbId, "text", "Đã xử lý"));
                if (data.startsWith("ORD:") && messageId > 0) {
                    editMessage(token, chatId, messageId, reply);
                } else {
                    sendReplyWithToken(token, chatId, reply);
                }
            }
            return reply;
        }

        JsonNode msg = upd.path("message");
        if (msg.isMissingNode() || msg.isNull()) return null;
        String text = msg.path("text").asText("");
        if (text.isBlank()) return null;
        String chatId = msg.path("chat").path("id").asText("");
        String fromId = msg.path("from").path("id").asText(chatId);
        String sender = displayName(msg.path("from"));
        BotReply reply = router.handle(new IncomingBotMessage("TELEGRAM", chatId, fromId, sender, text, null, false));
        if (token != null && !token.isBlank()) {
            sendReplyWithToken(token, chatId, reply);
        }
        return reply;
    }

    @Override
    public boolean sendReply(String chatId, BotReply reply) {
        PlatformConfig pc = configService.load().telegram;
        if (!pc.enabled || pc.token == null || pc.token.isBlank() || chatId == null || chatId.isBlank()) return false;
        return sendReplyWithToken(pc.token, chatId.trim(), reply);
    }

    @Override
    public Map<String, Object> testSend(String chatId, BotReply reply) {
        PlatformConfig pc = configService.load().telegram;
        if (pc.token == null || pc.token.isBlank()) return Map.of("ok", false, "error", "Chưa nhập Telegram Bot Token");
        String target = (chatId == null || chatId.isBlank()) ? firstId(pc.adminChatIds) : chatId.trim();
        if (target.isBlank()) return Map.of("ok", false, "error", "Nhập Chat ID nhận thử hoặc Admin Chat ID");
        fetchBotIdentity();
        boolean ok = sendReplyWithToken(pc.token, target, reply);
        return ok ? Map.of("ok", true, "chatId", target, "botName", pc.botName == null ? "" : pc.botName)
                  : Map.of("ok", false, "error", lastError.isBlank() ? "Telegram API từ chối gửi tin" : lastError);
    }

    @Override
    public Map<String, Object> runtimeStatus() {
        PlatformConfig pc = configService.load().telegram;
        return Map.of(
                "platform", "TELEGRAM",
                "enabled", pc.enabled,
                "configured", pc.token != null && !pc.token.isBlank(),
                "running", running.get(),
                "mode", pollingEnabled ? "Long-Polling" : "Webhook",
                "botName", pc.botName == null ? "" : pc.botName,
                "lastError", lastError,
                "lastActivity", lastActivity == null ? "" : lastActivity.toString()
        );
    }

    private boolean sendReplyWithToken(String token, String chatId, BotReply reply) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chat_id", chatId);
        payload.put("text", cleanText(reply.text()));
        payload.put("parse_mode", "Markdown");
        Map<String, Object> markup = inlineKeyboard(reply.buttons());
        if (markup != null) payload.put("reply_markup", markup);
        JsonNode res = safeCall(token, "sendMessage", payload);
        if (res != null && res.path("ok").asBoolean(false)) {
            lastError = "";
            return true;
        }
        // Retry without Markdown parse_mode in case content had unescaped symbols
        payload.remove("parse_mode");
        JsonNode retry = safeCall(token, "sendMessage", payload);
        boolean ok = retry != null && retry.path("ok").asBoolean(false);
        if (!ok && retry != null) lastError = retry.path("description").asText("Send failed");
        return ok;
    }

    private void editMessage(String token, String chatId, long messageId, BotReply reply) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chat_id", chatId);
        payload.put("message_id", messageId);
        payload.put("text", cleanText(reply.text()));
        payload.put("parse_mode", "Markdown");
        Map<String, Object> markup = inlineKeyboard(reply.buttons());
        if (markup != null) payload.put("reply_markup", markup);
        JsonNode res = safeCall(token, "editMessageText", payload);
        if (res == null || !res.path("ok").asBoolean(false)) {
            sendReplyWithToken(token, chatId, reply);
        }
    }

    private Map<String, Object> inlineKeyboard(List<ActionButton> buttons) {
        if (buttons == null || buttons.isEmpty()) return null;
        List<List<Map<String, String>>> rows = new ArrayList<>();
        List<Map<String, String>> row = new ArrayList<>();
        for (ActionButton b : buttons) {
            row.add(Map.of("text", b.label(), "callback_data", b.actionCode()));
            if (row.size() == 2) {
                rows.add(row);
                row = new ArrayList<>();
            }
        }
        if (!row.isEmpty()) rows.add(row);
        return Map.of("inline_keyboard", rows);
    }

    private JsonNode safeCall(String token, String method, Map<String, Object> body) {
        try {
            return callApi(token, method, body, Duration.ofSeconds(10));
        } catch (Exception e) {
            lastError = e.getMessage();
            return null;
        }
    }

    private JsonNode callApi(String token, String method, Map<String, Object> body, Duration timeout) throws Exception {
        String raw = json.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.telegram.org/bot" + token + "/" + method))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(raw))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        return json.readTree(resp.body());
    }

    private static String displayName(JsonNode from) {
        String u = from.path("username").asText("");
        String f = (from.path("first_name").asText("") + " " + from.path("last_name").asText("")).trim();
        return !u.isBlank() ? "@" + u : f;
    }

    private static String cleanText(String s) {
        if (s == null) return "";
        String t = s.replace("**", "*");
        return t.length() > 3900 ? t.substring(0, 3900) : t;
    }

    private static String firstId(String csv) {
        if (csv == null) return "";
        for (String p : csv.split("[,;\\s]+")) {
            if (!p.isBlank()) return p.trim();
        }
        return "";
    }
}
