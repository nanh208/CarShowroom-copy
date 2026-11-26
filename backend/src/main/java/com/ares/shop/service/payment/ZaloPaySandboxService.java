package com.ares.shop.service.payment;

import com.ares.shop.web.ApiException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Published ZaloPay Sandbox merchant (APP_ID 2554). Supports both standalone sandbox sessions and real shop orders. */
@Service
public class ZaloPaySandboxService {
    // ZaloPay explicitly publishes this merchant and signing key for integration before registration.
    // https://developer.zalopay.vn/v2/start/ (Thông tin tích hợp Merchant dùng thử)
    private static final int APP_ID = 2554;
    private static final String SAMPLE_KEY = "sdngKKJmqEMzvh5QQcdD2A9XBSKUNaYn";
    private static final String USER_LABEL = "ARES_Sandbox";
    private static final String BASE_URL = "https://sb-openapi.zalopay.vn";
    private static final Set<String> CHECKOUT_HOSTS = Set.of("qcgateway.zalopay.vn", "sbgateway.zalopay.vn");
    private static final DateTimeFormatter REFERENCE_DATE = DateTimeFormatter.ofPattern("yyMMdd")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private static final Duration VALIDITY = Duration.ofMinutes(15);
    private static final Duration RETENTION = Duration.ofHours(24);
    private static final Duration QUERY_INTERVAL = Duration.ofSeconds(4);
    private static final Pattern CODE_IN_TRANS = Pattern.compile("(TS|AU)\\d{14}|POS\\d{12,15}|GC[A-Z0-9-]+");

    private final boolean enabled;
    private final String key2;
    private final RestClient http;
    private final ObjectMapper json = new ObjectMapper();
    private final Map<SessionKey, Session> sessions = new ConcurrentHashMap<>();

    public enum Channel {
        ALL(List.of()),
        VIETQR(List.of("vietqr")),
        DOMESTIC(List.of("domestic_card", "account")),
        INTERNATIONAL(List.of("international_card")),
        WALLET(List.of("zalopay_wallet")),
        PAY_LATER(List.of("bnpl"));

        private final List<String> preferredMethods;

        Channel(List<String> preferredMethods) {
            this.preferredMethods = preferredMethods;
        }

        public List<String> preferredMethodList() {
            return preferredMethods;
        }
    }

    private record SessionKey(long owner, Channel channel) {}
    private record Session(Checkout view, Instant createdAt, Instant lastCheck) {}
    public record Checkout(String reference, long amount, Channel channel, String status, String checkoutUrl,
                           Instant expiresAt) {}
    public record OrderSession(String appTransId, String checkoutUrl, long amount, Channel channel, Instant expiresAt) {}
    public record QueryResult(int returnCode, int subReturnCode, long amount, String zpTransId, String rawJson) {}

    public ZaloPaySandboxService(@Value("${app.payment.zalopay-sandbox.enabled:true}") boolean enabled,
                                 @Value("${app.payment.zalopay-sandbox.key2:trMrHtvjo6myautxDUiAcYsVtaeQ8nhf}") String key2) {
        this.enabled = enabled;
        this.key2 = key2 == null || key2.isBlank() ? "trMrHtvjo6myautxDUiAcYsVtaeQ8nhf" : key2.trim();
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(12));
        this.http = RestClient.builder().baseUrl(BASE_URL).requestFactory(requests).build();
    }

    public boolean enabled() { return enabled; }

    public static Channel parseChannel(String raw) {
        if (raw == null || raw.isBlank()) return Channel.ALL;
        try {
            return Channel.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Channel.ALL;
        }
    }

    public static String orderCodeOf(String appTransId) {
        if (appTransId == null || appTransId.isBlank()) return null;
        String upper = appTransId.trim().toUpperCase(Locale.ROOT);
        Matcher m = CODE_IN_TRANS.matcher(upper);
        if (m.find()) return m.group();
        String[] parts = upper.split("_");
        return parts.length >= 2 ? parts[1] : upper;
    }

    public Checkout create(long owner, long amount, Channel channel) {
        requireEnabled();
        validateAmount(amount);
        Instant now = Instant.now();
        sessions.values().removeIf(session -> session.createdAt().plus(RETENTION).isBefore(now));
        return sessions.compute(new SessionKey(owner, channel), (key, previous) -> {
            if (previous != null && previous.view().amount() == amount
                    && "PENDING".equals(previous.view().status()) && now.isBefore(previous.view().expiresAt())) {
                return previous;
            }
            return createAtProvider(amount, channel, now);
        }).view();
    }

    public OrderSession createForOrder(String referenceCode, long amount, Channel channel, String returnUrl, String callbackUrl) {
        requireEnabled();
        validateAmount(amount);
        Instant now = Instant.now();
        Channel chosen = channel == null ? Channel.ALL : channel;
        String cleanRef = (referenceCode == null ? "ORDER" : referenceCode).replaceAll("[^A-Za-z0-9]", "");
        if (cleanRef.length() > 26) cleanRef = cleanRef.substring(0, 26);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 4);
        String appTransId = REFERENCE_DATE.format(now) + "_" + cleanRef + "_" + suffix;
        if (appTransId.length() > 40) appTransId = appTransId.substring(0, 40);

        String redirectUrl = "";
        if (returnUrl != null && !returnUrl.isBlank()) {
            String sep = returnUrl.contains("?") ? "&" : "?";
            redirectUrl = returnUrl + sep + "appTransId=" + URLEncoder.encode(appTransId, StandardCharsets.UTF_8);
        }

        Map<String, Object> embedMap = new LinkedHashMap<>();
        embedMap.put("preferred_payment_method", chosen.preferredMethodList());
        if (!redirectUrl.isBlank()) embedMap.put("redirecturl", redirectUrl);
        String embed = toJson(embedMap);

        String checkoutUrl = callCreate(appTransId, amount, embed, "ARES Toys " + referenceCode, callbackUrl, now);
        return new OrderSession(appTransId, checkoutUrl, amount, chosen, now.plus(VALIDITY));
    }

    private Session createAtProvider(long amount, Channel channel, Instant now) {
        String reference = REFERENCE_DATE.format(now) + "_ARES" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        String embed = toJson(Map.of("preferred_payment_method", channel.preferredMethodList()));
        String checkoutUrl = callCreate(reference, amount, embed, "ARES Sandbox " + reference, null, now);
        return new Session(new Checkout(reference, amount, channel, "PENDING", checkoutUrl, now.plus(VALIDITY)), now, now);
    }

    private String callCreate(String appTransId, long amount, String embed, String description, String callbackUrl, Instant now) {
        long timestamp = now.toEpochMilli();
        String items = "[]";
        String data = APP_ID + "|" + appTransId + "|" + USER_LABEL + "|" + amount + "|" + timestamp + "|" + embed + "|" + items;
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("app_id", APP_ID);
        request.put("app_trans_id", appTransId);
        request.put("app_user", USER_LABEL);
        request.put("app_time", timestamp);
        request.put("amount", amount);
        request.put("bank_code", "");
        request.put("embed_data", embed);
        request.put("item", items);
        request.put("description", description);
        request.put("expire_duration_seconds", VALIDITY.toSeconds());
        if (callbackUrl != null && callbackUrl.startsWith("https://") && !callbackUrl.contains("localhost")) {
            request.put("callback_url", callbackUrl);
        }
        request.put("mac", Hmac.sha256Hex(SAMPLE_KEY, data));
        JsonNode response = post("/v2/create", request);
        if (response.path("return_code").asInt() != 1) {
            throw gatewayError("ZaloPay không nhận tạo giao dịch", response);
        }
        String checkoutUrl = response.path("order_url").asText("");
        if (!safeCheckoutUrl(checkoutUrl)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ZaloPay không trả địa chỉ Sandbox hợp lệ.");
        }
        return checkoutUrl;
    }

    public QueryResult queryOrder(String appTransId) {
        requireEnabled();
        if (appTransId == null || appTransId.isBlank()) {
            throw ApiException.bad("Thiếu mã giao dịch ZaloPay (appTransId).");
        }
        String cleanId = appTransId.trim();
        JsonNode response = post("/v2/query", Map.of(
                "app_id", APP_ID,
                "app_trans_id", cleanId,
                "mac", Hmac.sha256Hex(SAMPLE_KEY, APP_ID + "|" + cleanId + "|" + SAMPLE_KEY)
        ));
        return new QueryResult(
                response.path("return_code").asInt(-1),
                response.path("sub_return_code").asInt(-1),
                response.path("amount").asLong(-1),
                response.path("zp_trans_id").asText(""),
                response.toString()
        );
    }

    public boolean verifyCallback(String data, String mac) {
        if (!enabled || data == null || data.isBlank() || mac == null || mac.isBlank()) return false;
        return Hmac.equalsHex(Hmac.sha256Hex(key2, data), mac);
    }

    public Checkout current(long owner, Channel channel) {
        requireEnabled();
        Instant now = Instant.now();
        Session session = sessions.computeIfPresent(new SessionKey(owner, channel), (key, previous) -> refresh(previous, now));
        return session == null ? null : session.view();
    }

    private Session refresh(Session session, Instant now) {
        if (session.createdAt().plus(RETENTION).isBefore(now)) return null;
        Checkout current = session.view();
        if (!"PENDING".equals(current.status()) || now.isBefore(session.lastCheck().plus(QUERY_INTERVAL))) {
            return session;
        }
        String reference = current.reference();
        JsonNode response = post("/v2/query", Map.of("app_id", APP_ID, "app_trans_id", reference,
                "mac", Hmac.sha256Hex(SAMPLE_KEY, APP_ID + "|" + reference + "|" + SAMPLE_KEY)));
        int code = response.path("return_code").asInt(-1);
        String status;
        if (code == 1) {
            if (response.path("amount").asLong(-1) != current.amount()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Số tiền ZaloPay xác nhận khác số tiền của giao dịch Sandbox.");
            }
            status = "SUCCEEDED";
        } else if (code == 3) {
            status = now.isBefore(current.expiresAt()) ? "PENDING" : "EXPIRED";
        } else if (response.path("sub_return_code").asInt() == -49 || response.path("sub_return_code").asInt() == -101) {
            if (now.isBefore(current.expiresAt())) throw gatewayError("ZaloPay chưa tìm thấy giao dịch", response);
            status = "EXPIRED";
        } else {
            throw gatewayError("ZaloPay chưa cung cấp được trạng thái giao dịch", response);
        }
        return new Session(new Checkout(reference, current.amount(), current.channel(), status, current.checkoutUrl(),
                current.expiresAt()),
                session.createdAt(), now);
    }

    private JsonNode post(String path, Map<String, ?> payload) {
        try {
            JsonNode response = http.post().uri(path).contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON).body(payload).retrieve().body(JsonNode.class);
            if (response != null && response.isObject()) return response;
        } catch (RestClientException ignored) {
            // Preserve credentials and provider payloads outside public error messages.
        }
        throw new ApiException(HttpStatus.BAD_GATEWAY, "ZaloPay Sandbox chưa phản hồi. Vui lòng thử lại.");
    }

    private ApiException gatewayError(String message, JsonNode response) {
        return new ApiException(HttpStatus.BAD_GATEWAY, message + " (mã " + response.path("sub_return_code").asInt(-1) + ").");
    }

    private void requireEnabled() {
        if (!enabled) throw ApiException.notFound("Chưa bật ZaloPay Sandbox.");
    }

    private static void validateAmount(long amount) {
        if (amount < 1_000 || amount > 100_000_000) {
            throw ApiException.bad("Số tiền Sandbox phải từ 1.000đ đến 100.000.000đ.");
        }
    }

    private String toJson(Object obj) {
        try {
            return json.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("JSON serialization failed", e);
        }
    }

    private static boolean safeCheckoutUrl(String value) {
        try {
            URI uri = URI.create(value);
            return "https".equals(uri.getScheme()) && uri.getHost() != null
                    && CHECKOUT_HOSTS.contains(uri.getHost()) && uri.getUserInfo() == null
                    && uri.getPort() == -1;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
