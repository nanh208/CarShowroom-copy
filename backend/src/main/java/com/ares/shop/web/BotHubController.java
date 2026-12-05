package com.ares.shop.web;

import com.ares.shop.model.BotChannelLink;
import com.ares.shop.model.BotMessageLog;
import com.ares.shop.model.BotOutboxJob;
import com.ares.shop.model.User;
import com.ares.shop.repo.BotChannelLinkRepo;
import com.ares.shop.repo.BotMessageLogRepo;
import com.ares.shop.repo.BotOutboxJobRepo;
import com.ares.shop.service.bot.*;
import com.ares.shop.service.bot.BotHubTypes.*;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
public class BotHubController {
    private final BotConfigService configService;
    private final BotCommandRouter router;
    private final OmnichannelDispatcher dispatcher;
    private final TelegramBotClient telegram;
    private final ZaloBotClient zalo;
    private final BotChannelLinkRepo links;
    private final BotMessageLogRepo botLogs;
    @Autowired(required = false) private BotOutboxJobRepo outbox;

    public BotHubController(BotConfigService configService,
                            BotCommandRouter router,
                            OmnichannelDispatcher dispatcher,
                            TelegramBotClient telegram,
                            ZaloBotClient zalo,
                            BotChannelLinkRepo links,
                            BotMessageLogRepo botLogs) {
        this.configService = configService;
        this.router = router;
        this.dispatcher = dispatcher;
        this.telegram = telegram;
        this.zalo = zalo;
        this.links = links;
        this.botLogs = botLogs;
    }

    // ===== Public Webhooks =====

    @PostMapping("/api/public/bots/telegram/webhook")
    public Map<String, Object> telegramWebhook(@RequestHeader(value = "X-Telegram-Bot-Api-Secret-Token", required = false) String secret,
                                               @RequestBody JsonNode body) {
        String expected = configService.load().telegram.webhookSecret;
        if (expected != null && !expected.isBlank() && !expected.equals(secret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Webhook secret không hợp lệ");
        }
        BotReply reply = telegram.handleWebhookUpdate(body);
        return Map.of("ok", true, "handled", reply != null);
    }

    @PostMapping("/api/public/bots/zalo/webhook")
    public Map<String, Object> zaloWebhook(@RequestHeader(value = "X-Bot-Api-Secret-Token", required = false) String secret,
                                           @RequestBody JsonNode body) {
        String expected = configService.load().zalo.webhookSecret;
        if (expected != null && !expected.isBlank() && !expected.equals(secret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Zalo webhook secret không hợp lệ");
        }
        BotReply reply = zalo.handleWebhookUpdate(body);
        return Map.of("ok", true, "handled", reply != null, "reply", reply == null ? "" : reply.text());
    }

    @PostMapping("/api/public/bots/zalo/personal-event")
    public Map<String, Object> zaloPersonalEvent(@RequestHeader(value = "X-Bridge-Secret", required = false) String secret,
                                                 @RequestBody JsonNode body) {
        if (!zalo.bridgeSecret().equals(secret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bridge secret không hợp lệ");
        }
        if (!configService.load().zalo.enabled) {
            return Map.of("ok", true, "handled", false, "reply", "");
        }
        BotReply reply = zalo.handlePersonalEvent(body);
        return Map.of(
                "ok", true,
                "handled", reply != null,
                "reply", reply == null ? "" : ZaloBotClient.formatZaloText(reply),
                "imageUrl", reply == null || reply.imageUrl() == null ? "" : reply.imageUrl()
        );
    }

    // ===== Customer & Staff Self-Linking =====

    @GetMapping("/api/account/bot-links")
    public Map<String, Object> myBotLinks() {
        User u = Current.user();
        List<Map<String, Object>> items = links.findByUserIdOrderByLinkedAtDesc(u.id).stream().map(this::linkView).toList();
        return Map.of(
                "links", items,
                "role", u.role.name(),
                "bots", dispatcher.statusList()
        );
    }

    @PostMapping("/api/account/bot-links/code")
    public Map<String, Object> generateLinkCode() {
        return configService.createPairingCode(Current.user());
    }

    @PutMapping("/api/account/bot-links/{id}/prefs")
    public Map<String, Object> updateMyLinkPrefs(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        User u = Current.user();
        BotChannelLink link = links.findById(id)
                .filter(l -> l.user != null && l.user.id.equals(u.id))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy liên kết"));
        if (body != null) {
            if (body.containsKey("notifyOrders")) link.notifyOrders = boolVal(body.get("notifyOrders"), true);
            if (body.containsKey("notifyAuctions")) link.notifyAuctions = boolVal(body.get("notifyAuctions"), true);
            if (body.containsKey("notifyAlerts")) link.notifyAlerts = boolVal(body.get("notifyAlerts"), true);
            links.save(link);
        }
        return linkView(link);
    }

    @DeleteMapping("/api/account/bot-links/{id}")
    public void unlinkMine(@PathVariable Long id) {
        User u = Current.user();
        BotChannelLink link = links.findById(id)
                .filter(l -> l.user != null && l.user.id.equals(u.id))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy liên kết"));
        links.delete(link);
    }

    // ===== Admin Bot Hub =====

    @GetMapping("/api/admin/bots/config")
    public Map<String, Object> getConfig() {
        return configService.maskedView();
    }

    @PutMapping("/api/admin/bots/config")
    public Map<String, Object> saveConfig(@RequestBody Map<String, Object> body) {
        return configService.saveFromAdmin(body);
    }

    @GetMapping("/api/admin/bots/status")
    public List<Map<String, Object>> status() {
        return dispatcher.statusList();
    }

    @GetMapping("/api/admin/bots/zalo/qr/status")
    public Map<String, Object> zaloQrStatus() {
        return zalo.qrStatus();
    }

    @PostMapping("/api/admin/bots/zalo/qr/start")
    public Map<String, Object> zaloQrStart() {
        configService.saveFromAdmin(Map.of("zalo", Map.of("enabled", true, "mode", "PERSONAL_QR")));
        return zalo.qrStart();
    }

    @PostMapping("/api/admin/bots/zalo/qr/logout")
    public Map<String, Object> zaloQrLogout() {
        return zalo.qrLogout();
    }

    @PostMapping("/api/admin/bots/test")
    public Map<String, Object> testSend(@RequestBody Map<String, String> body) {
        String platform = body == null ? "TELEGRAM" : body.getOrDefault("platform", "TELEGRAM");
        String chatId = body == null ? "" : body.getOrDefault("chatId", "");
        String mode = body == null ? "PING" : body.getOrDefault("mode", "PING");
        return dispatcher.testPlatform(platform, chatId, mode);
    }

    @PostMapping("/api/admin/bots/simulate")
    public BotReply simulate(@RequestBody Map<String, Object> body) {
        String platform = String.valueOf(body.getOrDefault("platform", "ZALO"));
        String chatId = String.valueOf(body.getOrDefault("chatId", "sim-chat-1"));
        String extId = String.valueOf(body.getOrDefault("externalUserId", chatId));
        String senderName = String.valueOf(body.getOrDefault("senderName", Current.user().fullName));
        String text = body.get("text") == null ? "" : String.valueOf(body.get("text"));
        String cb = body.get("callbackData") == null ? null : String.valueOf(body.get("callbackData"));
        boolean asAdmin = Boolean.TRUE.equals(body.get("asAdmin")) || "true".equalsIgnoreCase(String.valueOf(body.get("asAdmin")));
        return router.handle(new IncomingBotMessage(platform, chatId, extId, senderName, text, cb, asAdmin));
    }

    @GetMapping("/api/admin/bots/links")
    public List<Map<String, Object>> allLinks() {
        return links.findAllByOrderByLinkedAtDesc().stream().map(this::linkView).toList();
    }

    @DeleteMapping("/api/admin/bots/links/{id}")
    public void deleteLink(@PathVariable Long id) {
        links.deleteById(id);
    }

    @GetMapping("/api/admin/bots/logs")
    public List<BotMessageLog> logs(@RequestParam(required = false) String platform,
                                    @RequestParam(required = false) String role,
                                    @RequestParam(required = false) String q) {
        String pf = platform == null ? "" : platform.trim().toUpperCase(Locale.ROOT);
        String rl = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        String kw = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        return botLogs.findTop100ByOrderByCreatedAtDesc().stream()
                .filter(m -> pf.isBlank() || pf.equalsIgnoreCase(m.platform))
                .filter(m -> rl.isBlank() || rl.equalsIgnoreCase(m.actorRole))
                .filter(m -> kw.isBlank()
                        || (m.messageText != null && m.messageText.toLowerCase(Locale.ROOT).contains(kw))
                        || (m.senderName != null && m.senderName.toLowerCase(Locale.ROOT).contains(kw))
                        || (m.chatId != null && m.chatId.toLowerCase(Locale.ROOT).contains(kw))
                        || (m.actionTaken != null && m.actionTaken.toLowerCase(Locale.ROOT).contains(kw)))
                .toList();
    }

    @GetMapping("/api/admin/bots/outbox")
    public Map<String, Object> outboxList() {
        if (outbox == null) {
            return Map.of("jobs", List.of(), "pending", 0, "failed", 0, "sent", 0);
        }
        List<BotOutboxJob> jobs = outbox.findTop100ByOrderByCreatedAtDesc();
        return Map.of(
                "jobs", jobs,
                "pending", outbox.countByStatus("PENDING"),
                "failed", outbox.countByStatus("FAILED"),
                "sent", outbox.countByStatus("SENT")
        );
    }

    @PostMapping("/api/admin/bots/outbox/{id}/retry")
    public Map<String, Object> retryOutbox(@PathVariable Long id) {
        return dispatcher.retryJob(id);
    }

    @PostMapping("/api/admin/bots/digest/send")
    public Map<String, Object> sendDigestNow() {
        return dispatcher.sendDailyDigestNow();
    }

    private Map<String, Object> linkView(BotChannelLink l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.id);
        m.put("platform", l.platform);
        m.put("externalUserId", l.externalUserId);
        m.put("chatId", l.chatId);
        m.put("externalName", l.externalName);
        m.put("linkedAt", l.linkedAt);
        m.put("notifyOrders", l.notifyOrders == null || l.notifyOrders);
        m.put("notifyAuctions", l.notifyAuctions == null || l.notifyAuctions);
        m.put("notifyAlerts", l.notifyAlerts == null || l.notifyAlerts);
        if (l.user != null) {
            m.put("userId", l.user.id);
            m.put("userEmail", l.user.email);
            m.put("userName", l.user.fullName);
            m.put("userRole", l.user.role.name());
        }
        return m;
    }

    private static boolean boolVal(Object v, boolean def) {
        if (v instanceof Boolean b) return b;
        if (v == null) return def;
        return Boolean.parseBoolean(String.valueOf(v));
    }
}
