package com.ares.shop.service.bot;

import com.ares.shop.model.AppSetting;
import com.ares.shop.model.User;
import com.ares.shop.repo.SettingRepo;
import com.ares.shop.repo.UserRepo;
import com.ares.shop.service.bot.BotHubTypes.BotHubConfig;
import com.ares.shop.service.bot.BotHubTypes.PlatformConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class BotConfigService {
    public static final String SETTING_KEY = "omnichannel_bot_config";
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final long PAIR_TTL_MS = 10 * 60_000L;

    private final SettingRepo settings;
    private final UserRepo users;
    private final Environment env;
    private final ObjectMapper json = new ObjectMapper();
    private final SecureRandom rng = new SecureRandom();
    private final Map<String, PairingTicket> pairingCodes = new ConcurrentHashMap<>();
    private final List<Runnable> reloadListeners = Collections.synchronizedList(new ArrayList<>());

    private record PairingTicket(Long userId, long expiresAt) {}

    public BotConfigService(SettingRepo settings, UserRepo users, Environment env) {
        this.settings = settings;
        this.users = users;
        this.env = env;
    }

    public void addReloadListener(Runnable listener) {
        reloadListeners.add(listener);
    }

    public BotHubConfig load() {
        BotHubConfig cfg = null;
        try {
            var opt = settings.findById(SETTING_KEY);
            if (opt.isPresent() && opt.get().v != null && !opt.get().v.isBlank()) {
                cfg = json.readValue(opt.get().v, BotHubConfig.class);
            }
        } catch (Exception ignored) {}
        if (cfg == null) cfg = new BotHubConfig();
        if (cfg.telegram == null) cfg.telegram = new PlatformConfig();
        if (cfg.discord == null) cfg.discord = new PlatformConfig();
        if (cfg.zalo == null) cfg.zalo = new PlatformConfig();
        if (cfg.zalo.mode == null || cfg.zalo.mode.isBlank()) cfg.zalo.mode = "PERSONAL_QR";

        applyEnvDefaults("telegram", cfg.telegram);
        applyEnvDefaults("discord", cfg.discord);
        applyEnvDefaults("zalo", cfg.zalo);
        return cfg;
    }

    private void applyEnvDefaults(String platform, PlatformConfig pc) {
        String prefix = "app.bots." + platform + ".";
        if ((pc.token == null || pc.token.isBlank())) {
            String envToken = env.getProperty(prefix + "token", "").trim();
            if (!envToken.isEmpty()) pc.token = envToken;
        }
        if ((pc.adminChatIds == null || pc.adminChatIds.isBlank())) {
            String envAdmin = env.getProperty(prefix + "admin-chat-id", "").trim();
            if (!envAdmin.isEmpty()) pc.adminChatIds = envAdmin;
        }
        if (!pc.enabled && "true".equalsIgnoreCase(env.getProperty(prefix + "enabled", "false"))) {
            pc.enabled = true;
        }
    }

    public PlatformConfig platformConfig(BotHubConfig cfg, String platform) {
        if (platform == null) return new PlatformConfig();
        return switch (platform.toUpperCase(Locale.ROOT)) {
            case "TELEGRAM" -> cfg.telegram;
            case "DISCORD" -> cfg.discord;
            case "ZALO" -> cfg.zalo;
            default -> new PlatformConfig();
        };
    }

    public List<String> adminIds(PlatformConfig pc) {
        if (pc == null || pc.adminChatIds == null || pc.adminChatIds.isBlank()) return List.of();
        return Arrays.stream(pc.adminChatIds.split("[,;\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public synchronized Map<String, Object> saveFromAdmin(Map<String, Object> body) {
        BotHubConfig cur = load();
        if (body.get("telegram") instanceof Map<?, ?> m) mergePlatform(cur.telegram, m);
        if (body.get("discord") instanceof Map<?, ?> m) mergePlatform(cur.discord, m);
        if (body.get("zalo") instanceof Map<?, ?> m) mergePlatform(cur.zalo, m);

        if (body.containsKey("customerLookupEnabled")) cur.customerLookupEnabled = asBool(body.get("customerLookupEnabled"), cur.customerLookupEnabled);
        if (body.containsKey("customerAiEnabled")) cur.customerAiEnabled = asBool(body.get("customerAiEnabled"), cur.customerAiEnabled);
        if (body.containsKey("adminApprovalEnabled")) cur.adminApprovalEnabled = asBool(body.get("adminApprovalEnabled"), cur.adminApprovalEnabled);
        if (body.containsKey("notifyAdminNewOrder")) cur.notifyAdminNewOrder = asBool(body.get("notifyAdminNewOrder"), cur.notifyAdminNewOrder);
        if (body.containsKey("notifyAdminPaid")) cur.notifyAdminPaid = asBool(body.get("notifyAdminPaid"), cur.notifyAdminPaid);
        if (body.containsKey("notifyAdminLowStock")) cur.notifyAdminLowStock = asBool(body.get("notifyAdminLowStock"), cur.notifyAdminLowStock);
        if (body.containsKey("notifyCustomerProgress")) cur.notifyCustomerProgress = asBool(body.get("notifyCustomerProgress"), cur.notifyCustomerProgress);
        if (body.containsKey("notifyAdminReturn")) cur.notifyAdminReturn = asBool(body.get("notifyAdminReturn"), cur.notifyAdminReturn);
        if (body.containsKey("notifyAdminTicket")) cur.notifyAdminTicket = asBool(body.get("notifyAdminTicket"), cur.notifyAdminTicket);
        if (body.containsKey("notifyCustomerAuction")) cur.notifyCustomerAuction = asBool(body.get("notifyCustomerAuction"), cur.notifyCustomerAuction);
        if (body.containsKey("notifyCustomerAlerts")) cur.notifyCustomerAlerts = asBool(body.get("notifyCustomerAlerts"), cur.notifyCustomerAlerts);
        if (body.containsKey("dailyDigestEnabled")) cur.dailyDigestEnabled = asBool(body.get("dailyDigestEnabled"), cur.dailyDigestEnabled);
        if (body.containsKey("dailyDigestHour")) cur.dailyDigestHour = asHour(body.get("dailyDigestHour"), cur.dailyDigestHour);
        if (body.containsKey("alertZaloSessionDrop")) cur.alertZaloSessionDrop = asBool(body.get("alertZaloSessionDrop"), cur.alertZaloSessionDrop);

        saveRaw(cur);
        reloadListeners.forEach(r -> {
            try { r.run(); } catch (Exception ignored) {}
        });
        return maskedView();
    }

    public synchronized void updateBotName(String platform, String botName) {
        if (botName == null || botName.isBlank()) return;
        BotHubConfig cur = load();
        PlatformConfig pc = platformConfig(cur, platform);
        if (!botName.equals(pc.botName)) {
            pc.botName = botName.trim();
            saveRaw(cur);
        }
    }

    private void saveRaw(BotHubConfig cfg) {
        try {
            AppSetting s = new AppSetting();
            s.k = SETTING_KEY;
            s.v = json.writeValueAsString(cfg);
            settings.save(s);
        } catch (Exception e) {
            throw new IllegalStateException("Không lưu được cấu hình Bot Hub", e);
        }
    }

    private void mergePlatform(PlatformConfig pc, Map<?, ?> m) {
        if (m.containsKey("enabled")) pc.enabled = asBool(m.get("enabled"), pc.enabled);
        if (m.get("mode") instanceof String md && !md.isBlank()) pc.mode = md.trim().toUpperCase(Locale.ROOT);
        if (asBool(m.get("clearToken"), false)) {
            pc.token = "";
            pc.botName = "";
        } else if (m.get("token") instanceof String t) {
            String trimmed = t.trim();
            if (!trimmed.isEmpty() && !trimmed.contains("***")) {
                pc.token = trimmed;
            }
        }
        if (m.get("adminChatIds") instanceof String ids) pc.adminChatIds = ids.trim();
        if (asBool(m.get("clearSecret"), false)) {
            pc.webhookSecret = "";
        } else if (m.get("webhookSecret") instanceof String sec) {
            String trimmed = sec.trim();
            if (!trimmed.isEmpty() && !trimmed.contains("***")) {
                pc.webhookSecret = trimmed;
            }
        }
    }

    private static boolean asBool(Object v, boolean def) {
        if (v instanceof Boolean b) return b;
        if (v == null) return def;
        return "true".equalsIgnoreCase(String.valueOf(v));
    }

    private static int asHour(Object v, int def) {
        try {
            int h = v instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(v).trim());
            return Math.max(0, Math.min(23, h));
        } catch (Exception e) {
            return def;
        }
    }

    public Map<String, Object> maskedView() {
        BotHubConfig cfg = load();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("telegram", maskPlatform(cfg.telegram));
        out.put("discord", maskPlatform(cfg.discord));
        out.put("zalo", maskPlatform(cfg.zalo));
        out.put("customerLookupEnabled", cfg.customerLookupEnabled);
        out.put("customerAiEnabled", cfg.customerAiEnabled);
        out.put("adminApprovalEnabled", cfg.adminApprovalEnabled);
        out.put("notifyAdminNewOrder", cfg.notifyAdminNewOrder);
        out.put("notifyAdminPaid", cfg.notifyAdminPaid);
        out.put("notifyAdminLowStock", cfg.notifyAdminLowStock);
        out.put("notifyCustomerProgress", cfg.notifyCustomerProgress);
        out.put("notifyAdminReturn", cfg.notifyAdminReturn);
        out.put("notifyAdminTicket", cfg.notifyAdminTicket);
        out.put("notifyCustomerAuction", cfg.notifyCustomerAuction);
        out.put("notifyCustomerAlerts", cfg.notifyCustomerAlerts);
        out.put("dailyDigestEnabled", cfg.dailyDigestEnabled);
        out.put("dailyDigestHour", cfg.dailyDigestHour);
        out.put("alertZaloSessionDrop", cfg.alertZaloSessionDrop);
        return out;
    }

    private Map<String, Object> maskPlatform(PlatformConfig pc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", pc.enabled);
        m.put("mode", pc.mode == null ? "" : pc.mode);
        m.put("hasToken", pc.token != null && !pc.token.isBlank());
        m.put("tokenPreview", maskToken(pc.token));
        m.put("adminChatIds", pc.adminChatIds == null ? "" : pc.adminChatIds);
        m.put("hasWebhookSecret", pc.webhookSecret != null && !pc.webhookSecret.isBlank());
        m.put("botName", pc.botName == null ? "" : pc.botName);
        return m;
    }

    private static String maskToken(String token) {
        if (token == null || token.isBlank()) return "";
        if (token.length() <= 10) return "******";
        return token.substring(0, 6) + "..." + token.substring(token.length() - 4);
    }

    public Map<String, Object> createPairingCode(User user) {
        long now = System.currentTimeMillis();
        pairingCodes.values().removeIf(t -> t.expiresAt() < now);
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS.charAt(rng.nextInt(CODE_CHARS.length())));
        }
        String code = sb.toString();
        pairingCodes.put(code, new PairingTicket(user.id, now + PAIR_TTL_MS));
        return Map.of(
                "code", code,
                "command", "/link " + code,
                "expiresInSeconds", PAIR_TTL_MS / 1000
        );
    }

    public Optional<User> consumePairingCode(String code) {
        if (code == null || code.isBlank()) return Optional.empty();
        String key = code.trim().toUpperCase(Locale.ROOT);
        PairingTicket ticket = pairingCodes.remove(key);
        if (ticket == null || ticket.expiresAt() < System.currentTimeMillis()) return Optional.empty();
        return users.findById(ticket.userId());
    }
}
