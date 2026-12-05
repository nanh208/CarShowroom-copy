package com.ares.shop.service.bot;

import com.ares.shop.service.bot.BotHubTypes.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class DiscordBotClient implements ChannelAdapter {
    private static final Logger log = LoggerFactory.getLogger(DiscordBotClient.class);
    private static final String API = "https://discord.com/api/v10";
    private static final String GATEWAY = "wss://gateway.discord.gg/?v=10&encoding=json";
    private static final int FULL_INTENTS = 1 | 512 | 4096 | 32768; // Guilds + GuildMessages + DMs + MessageContent
    private static final int BASE_INTENTS = 1 | 512 | 4096;

    private final BotConfigService configService;
    private final BotCommandRouter router;
    private final boolean pollingEnabled;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ExecutorService workers = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "ares-discord-worker");
        t.setDaemon(true);
        return t;
    });

    private final AtomicBoolean active = new AtomicBoolean(false);
    private volatile WebSocket ws;
    private volatile ScheduledExecutorService heartbeatExec;
    private volatile Long lastSeq;
    private volatile String botUserId = "";
    private volatile String applicationId = "";
    private volatile String lastError = "";
    private volatile LocalDateTime lastActivity;
    private volatile int intents = FULL_INTENTS;

    public DiscordBotClient(BotConfigService configService,
                            BotCommandRouter router,
                            @Value("${app.bots.polling.enabled:true}") boolean pollingEnabled) {
        this.configService = configService;
        this.router = router;
        this.pollingEnabled = pollingEnabled;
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
        disconnect();
        workers.shutdownNow();
    }

    @Override
    public String platform() { return "DISCORD"; }

    @Override
    public boolean isConfigured() {
        PlatformConfig pc = configService.load().discord;
        return pc.enabled && pc.token != null && !pc.token.isBlank();
    }

    @Override
    public boolean isRunning() { return active.get(); }

    public synchronized void reload() {
        disconnect();
        if (!pollingEnabled || !isConfigured()) return;
        intents = FULL_INTENTS;
        fetchBotIdentity();
        connectGateway();
    }

    private synchronized void disconnect() {
        active.set(false);
        if (heartbeatExec != null) {
            heartbeatExec.shutdownNow();
            heartbeatExec = null;
        }
        if (ws != null) {
            try { ws.sendClose(WebSocket.NORMAL_CLOSURE, "reload"); } catch (Exception ignored) {}
            ws = null;
        }
    }

    private void fetchBotIdentity() {
        try {
            String token = configService.load().discord.token;
            HttpResponse<String> resp = rest("GET", "/users/@me", token, null);
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                JsonNode n = json.readTree(resp.body());
                botUserId = n.path("id").asText("");
                String username = n.path("username").asText("");
                if (!username.isBlank()) configService.updateBotName("DISCORD", "@" + username);
                lastError = "";
            } else {
                lastError = "HTTP " + resp.statusCode() + ": " + resp.body();
            }
        } catch (Exception e) {
            lastError = e.getMessage();
        }
    }

    private void connectGateway() {
        PlatformConfig pc = configService.load().discord;
        if (!pc.enabled || pc.token == null || pc.token.isBlank()) return;
        String token = pc.token;
        try {
            StringBuilder frameBuf = new StringBuilder();
            http.newWebSocketBuilder().buildAsync(URI.create(GATEWAY), new WebSocket.Listener() {
                @Override
                public void onOpen(WebSocket webSocket) {
                    ws = webSocket;
                    active.set(true);
                    webSocket.request(1);
                }

                @Override
                public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                    frameBuf.append(data);
                    if (last) {
                        String msg = frameBuf.toString();
                        frameBuf.setLength(0);
                        workers.execute(() -> onGatewayFrame(token, webSocket, msg));
                    }
                    webSocket.request(1);
                    return null;
                }

                @Override
                public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                    active.set(false);
                    if (heartbeatExec != null) heartbeatExec.shutdownNow();
                    if (statusCode == 4014 && intents == FULL_INTENTS) {
                        intents = BASE_INTENTS;
                        lastError = "Discord chưa bật Message Content Intent (chỉ nhận DM/mention/nút bấm).";
                        workers.execute(() -> connectGateway());
                    } else if (statusCode != 1000 && isConfigured() && pollingEnabled) {
                        lastError = "Gateway closed (" + statusCode + "): " + reason;
                        workers.execute(() -> {
                            try { Thread.sleep(5000); } catch (InterruptedException ignored) { return; }
                            if (isConfigured()) connectGateway();
                        });
                    }
                    return null;
                }

                @Override
                public void onError(WebSocket webSocket, Throwable error) {
                    active.set(false);
                    lastError = error.getMessage();
                }
            });
        } catch (Exception e) {
            active.set(false);
            lastError = e.getMessage();
        }
    }

    private void onGatewayFrame(String token, WebSocket socket, String payload) {
        try {
            JsonNode root = json.readTree(payload);
            int op = root.path("op").asInt(-1);
            if (!root.path("s").isNull() && !root.path("s").isMissingNode()) {
                lastSeq = root.path("s").asLong();
            }
            if (op == 10) {
                long interval = Math.max(5000, root.path("d").path("heartbeat_interval").asLong(41250));
                startHeartbeat(socket, interval);
                sendIdentify(socket, token);
                return;
            }
            if (op == 0) {
                String t = root.path("t").asText("");
                JsonNode d = root.path("d");
                if ("READY".equals(t)) {
                    botUserId = d.path("user").path("id").asText(botUserId);
                    String appId = d.path("application").path("id").asText(applicationId);
                    applicationId = appId;
                    String name = d.path("user").path("username").asText("");
                    if (!name.isBlank()) configService.updateBotName("DISCORD", "@" + name);
                    lastError = intents == BASE_INTENTS
                            ? "Đã kết nối (nên bật Message Content Intent trong Discord Developer Portal để đọc lệnh text trong kênh)."
                            : "";
                    if (appId != null && !appId.isBlank()) {
                        workers.execute(() -> registerSlashCommands(token, appId));
                    }
                } else if ("MESSAGE_CREATE".equals(t)) {
                    handleMessageCreate(token, d);
                } else if ("INTERACTION_CREATE".equals(t)) {
                    handleInteraction(token, d);
                }
            }
        } catch (Exception e) {
            lastError = e.getMessage();
        }
    }

    private void startHeartbeat(WebSocket socket, long intervalMs) {
        if (heartbeatExec != null) heartbeatExec.shutdownNow();
        heartbeatExec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ares-discord-hb");
            t.setDaemon(true);
            return t;
        });
        heartbeatExec.scheduleAtFixedRate(() -> {
            try {
                Map<String, Object> hb = new HashMap<>();
                hb.put("op", 1);
                hb.put("d", lastSeq);
                socket.sendText(json.writeValueAsString(hb), true);
            } catch (Exception ignored) {}
        }, intervalMs / 2, intervalMs, TimeUnit.MILLISECONDS);
    }

    private void sendIdentify(WebSocket socket, String token) throws Exception {
        Map<String, Object> identify = Map.of(
                "op", 2,
                "d", Map.of(
                        "token", token,
                        "intents", intents,
                        "properties", Map.of("os", "windows", "browser", "ares-shop", "device", "ares-shop")
                )
        );
        socket.sendText(json.writeValueAsString(identify), true);
    }

    private void handleMessageCreate(String token, JsonNode d) {
        if (d.path("author").path("bot").asBoolean(false)) return;
        String channelId = d.path("channel_id").asText("");
        String authorId = d.path("author").path("id").asText("");
        String authorName = d.path("author").path("username").asText(authorId);
        String content = d.path("content").asText("").trim();
        boolean isDm = d.path("guild_id").isMissingNode() || d.path("guild_id").isNull();
        boolean isAdminRoom = configService.adminIds(configService.load().discord).contains(channelId);
        boolean isCommand = content.startsWith("/") || content.startsWith("!")
                || (!botUserId.isBlank() && content.contains("<@" + botUserId + ">"))
                || content.toUpperCase(Locale.ROOT).matches(".*\\b(TS|AU)\\d{8,}\\b.*");
        if (!isDm && !isAdminRoom && !isCommand) return;
        if (content.isBlank()) return;
        String clean = botUserId.isBlank() ? content : content.replace("<@" + botUserId + ">", "").replace("<@!" + botUserId + ">", "").trim();
        if (clean.isBlank()) clean = "/help";
        lastActivity = LocalDateTime.now();
        BotReply reply = router.handle(new IncomingBotMessage("DISCORD", channelId, authorId, authorName, clean, null, false));
        sendToChannel(token, channelId, reply);
    }

    private void registerSlashCommands(String token, String appId) {
        try {
            List<Map<String, Object>> cmds = List.of(
                    Map.of("name", "help", "description", "Xem hướng dẫn & danh sách lệnh ARES Toys"),
                    Map.of("name", "id", "description", "Lấy Discord ID để liên kết tài khoản ARES"),
                    Map.of("name", "tra", "description", "Tra cứu đơn hàng theo mã",
                            "options", List.of(Map.of("name", "ma_don", "description", "Mã đơn hàng (VD: TS20260405001)", "type", 3, "required", true))),
                    Map.of("name", "hotro", "description", "Gửi phiếu hỗ trợ tới CSKH ARES",
                            "options", List.of(Map.of("name", "noi_dung", "description", "Nội dung cần hỗ trợ", "type", 3, "required", true))),
                    Map.of("name", "doncho", "description", "[Admin] Danh sách đơn hàng đang chờ duyệt"),
                    Map.of("name", "doitra", "description", "[Admin] Danh sách yêu cầu đổi trả / hoàn tiền"),
                    Map.of("name", "ticket", "description", "[Admin] Phiếu hỗ trợ khách hàng đang mở"),
                    Map.of("name", "kho", "description", "[Admin] Kiểm tra sản phẩm tồn kho thấp"),
                    Map.of("name", "stats", "description", "[Admin] Báo cáo tổng quan & doanh thu hôm nay")
            );
            rest("PUT", "/applications/" + appId + "/commands", token, cmds);
        } catch (Exception ignored) {}
    }

    private void handleInteraction(String token, JsonNode d) {
        int type = d.path("type").asInt(0);
        if (type != 2 && type != 3) return;
        String interactionId = d.path("id").asText("");
        String interactionToken = d.path("token").asText("");
        String channelId = d.path("channel_id").asText("");
        JsonNode userNode = d.path("member").path("user").isMissingNode() ? d.path("user") : d.path("member").path("user");
        String userId = userNode.path("id").asText("");
        String username = userNode.path("username").asText(userId);
        lastActivity = LocalDateTime.now();

        BotReply reply;
        int respType = 4;
        if (type == 2) {
            String name = d.path("data").path("name").asText("");
            StringBuilder cmd = new StringBuilder("/").append(name);
            JsonNode opts = d.path("data").path("options");
            if (opts.isArray() && !opts.isEmpty()) {
                String arg = opts.get(0).path("value").asText("").trim();
                if (!arg.isBlank()) cmd.append(" ").append(arg);
            }
            reply = router.handle(new IncomingBotMessage("DISCORD", channelId, userId, username, cmd.toString(), null, false));
        } else {
            String customId = d.path("data").path("custom_id").asText("");
            reply = router.handle(new IncomingBotMessage("DISCORD", channelId, userId, username, "", customId, false));
            respType = (customId.startsWith("ORD:") || customId.startsWith("RET:")) ? 7 : 4;
        }
        try {
            Map<String, Object> msgData = buildDiscordPayload(reply, respType == 7);
            rest("POST", "/interactions/" + interactionId + "/" + interactionToken + "/callback",
                    token, Map.of("type", respType, "data", msgData));
        } catch (Exception e) {
            lastError = e.getMessage();
        }
    }

    @Override
    public boolean sendReply(String chatId, BotReply reply) {
        PlatformConfig pc = configService.load().discord;
        if (!pc.enabled || pc.token == null || pc.token.isBlank() || chatId == null || chatId.isBlank()) return false;
        return sendToChannel(pc.token, chatId.trim(), reply);
    }

    @Override
    public Map<String, Object> testSend(String chatId, BotReply reply) {
        PlatformConfig pc = configService.load().discord;
        if (pc.token == null || pc.token.isBlank()) return Map.of("ok", false, "error", "Chưa nhập Discord Bot Token");
        String target = (chatId == null || chatId.isBlank()) ? firstId(pc.adminChatIds) : chatId.trim();
        if (target.isBlank()) return Map.of("ok", false, "error", "Nhập Discord Channel ID nhận thử hoặc Admin Channel ID");
        fetchBotIdentity();
        boolean ok = sendToChannel(pc.token, target, reply);
        return ok ? Map.of("ok", true, "chatId", target, "botName", pc.botName == null ? "" : pc.botName)
                  : Map.of("ok", false, "error", lastError.isBlank() ? "Discord API từ chối gửi tin" : lastError);
    }

    @Override
    public Map<String, Object> runtimeStatus() {
        PlatformConfig pc = configService.load().discord;
        return Map.of(
                "platform", "DISCORD",
                "enabled", pc.enabled,
                "configured", pc.token != null && !pc.token.isBlank(),
                "running", active.get(),
                "mode", "Gateway WebSocket + REST",
                "botName", pc.botName == null ? "" : pc.botName,
                "lastError", lastError,
                "lastActivity", lastActivity == null ? "" : lastActivity.toString()
        );
    }

    private boolean sendToChannel(String token, String channelId, BotReply reply) {
        try {
            Map<String, Object> body = buildDiscordPayload(reply, false);
            HttpResponse<String> r = rest("POST", "/channels/" + channelId + "/messages", token, body);
            if (r.statusCode() >= 200 && r.statusCode() < 300) {
                lastError = "";
                return true;
            }
            lastError = "HTTP " + r.statusCode() + ": " + r.body();
            return false;
        } catch (Exception e) {
            lastError = e.getMessage();
            return false;
        }
    }

    private Map<String, Object> buildDiscordPayload(BotReply reply, boolean includeEmptyComponents) {
        Map<String, Object> embed = new LinkedHashMap<>();
        embed.put("description", trimEmbed(reply.text()));
        embed.put("color", resolveEmbedColor(reply.actionTaken()));
        if (reply.imageUrl() != null && reply.imageUrl().startsWith("http")) {
            embed.put("thumbnail", Map.of("url", reply.imageUrl()));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", "");
        body.put("embeds", List.of(embed));
        List<Map<String, Object>> comps = buttonComponents(reply.buttons());
        if (!comps.isEmpty() || includeEmptyComponents) {
            body.put("components", comps);
        }
        return body;
    }

    private int resolveEmbedColor(String actionTaken) {
        String a = actionTaken == null ? "" : actionTaken.toUpperCase(Locale.ROOT);
        if (a.contains("CONFIRM") || a.contains("PAID") || a.contains("APPROVE")
                || a.contains("REFUND") || a.contains("RESTOCK") || a.contains("COMPLETE") || a.contains("WON")) {
            return 0x22c55e;
        }
        if (a.contains("CANCEL") || a.contains("REJECT") || a.contains("DROP")
                || a.contains("OUTBID") || a.contains("LOW_STOCK")) {
            return 0xef4444;
        }
        return 0x38bdf8;
    }

    private static String trimEmbed(String s) {
        if (s == null) return "";
        return s.length() > 3950 ? s.substring(0, 3950) : s;
    }

    private List<Map<String, Object>> buttonComponents(List<ActionButton> buttons) {
        if (buttons == null || buttons.isEmpty()) return List.of();
        List<Map<String, Object>> btns = new ArrayList<>();
        for (ActionButton b : buttons.stream().limit(5).toList()) {
            int style = switch (b.style()) {
                case "SUCCESS" -> 3;
                case "DANGER" -> 4;
                case "SECONDARY" -> 2;
                default -> 1;
            };
            btns.add(Map.of("type", 2, "style", style, "label", b.label(), "custom_id", b.actionCode()));
        }
        return List.of(Map.of("type", 1, "components", btns));
    }

    private HttpResponse<String> rest(String method, String path, String token, Object body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder()
                .uri(URI.create(API + path))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bot " + token)
                .header("User-Agent", "DiscordBot (https://ares.vn, 1.0)")
                .header("Content-Type", "application/json");
        if ("GET".equals(method)) {
            b.GET();
        } else {
            b.method(method, HttpRequest.BodyPublishers.ofString(body == null ? "{}" : json.writeValueAsString(body)));
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String trimDiscord(String s) {
        if (s == null) return "";
        return s.length() > 1950 ? s.substring(0, 1950) : s;
    }

    private static String firstId(String csv) {
        if (csv == null) return "";
        for (String p : csv.split("[,;\\s]+")) {
            if (!p.isBlank()) return p.trim();
        }
        return "";
    }
}
