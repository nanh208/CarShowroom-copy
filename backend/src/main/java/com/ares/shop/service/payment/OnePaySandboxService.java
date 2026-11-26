package com.ares.shop.service.payment;

import com.ares.shop.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class OnePaySandboxService {
    // Public OnePAY integration credentials, reserved for TESTONEPAY at mtf.onepay.vn.
    private static final String MERCHANT = "TESTONEPAY";
    private static final String ACCESS_CODE = "6BEB2546";
    private static final byte[] SAMPLE_KEY = HexFormat.of().parseHex("6D0870CDE5F24F34F3915FB0045120DB");
    private static final String BASE_URL = "https://mtf.onepay.vn";
    private static final Duration VALIDITY = Duration.ofMinutes(15);

    public enum Channel { DOMESTIC, INTERNATIONAL, QR }
    private record SessionKey(long owner, Channel channel) {}
    public record Checkout(String reference, long amount, Channel channel, String status, String checkoutUrl,
                           Instant expiresAt) {}
    public record OrderSession(String merchTxnRef, String checkoutUrl, long amount, Channel channel, Instant expiresAt) {}
    public record QueryResult(boolean exists, boolean paid, String responseCode, long amount, String transactionNo,
                              String rawBody) {}

    private final boolean enabled;
    private final String checkoutPage;
    private final RestClient http;
    private final Map<SessionKey, Checkout> sessions = new ConcurrentHashMap<>();

    public OnePaySandboxService(@Value("${app.payment.onepay-sandbox.enabled:true}") boolean enabled,
                                @Value("${app.frontend-url}") String frontendUrl) {
        this.enabled = enabled;
        checkoutPage = frontendUrl.replaceAll("/+$", "") + "/checkout";
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(10));
        http = RestClient.builder().baseUrl(BASE_URL).requestFactory(requests).build();
    }

    public boolean enabled() {
        return enabled;
    }

    public static Channel parseChannel(String raw) {
        if (raw == null || raw.isBlank() || "ALL".equalsIgnoreCase(raw.trim())) return null;
        try {
            return Channel.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static String orderCodeOf(String merchTxnRef, String orderInfo) {
        if (merchTxnRef != null && !merchTxnRef.isBlank()) {
            int idx = merchTxnRef.indexOf('_');
            if (idx > 0) return merchTxnRef.substring(0, idx).toUpperCase(Locale.ROOT);
        }
        return orderInfo == null ? "" : orderInfo.trim().toUpperCase(Locale.ROOT);
    }

    public Checkout create(long owner, long amount, Channel channel, String remoteAddress) {
        requireEnabled();
        if (channel == null || amount < 1_000 || amount > 100_000_000) {
            throw ApiException.bad("Chọn kênh OnePAY và số tiền từ 1.000đ đến 100.000.000đ.");
        }
        Instant now = Instant.now();
        sessions.values().removeIf(session -> session.expiresAt().plus(Duration.ofDays(1)).isBefore(now));
        return sessions.compute(new SessionKey(owner, channel), (key, previous) -> {
            if (previous != null && previous.amount() == amount && "PENDING".equals(previous.status())
                    && now.isBefore(previous.expiresAt())) {
                return previous;
            }
            String reference = "ARES" + UUID.randomUUID().toString().replace("-", "");
            String url = buildPayUrl(reference, amount, channel, remoteAddress, checkoutPage, checkoutPage, "ARES Sandbox");
            return new Checkout(reference, amount, channel, "PENDING", url, now.plus(VALIDITY));
        });
    }

    public OrderSession createForOrder(String referenceCode, long amount, Channel channel, String remoteAddress,
                                       String returnUrl, String againLink) {
        requireEnabled();
        if (amount < 1_000 || amount > 100_000_000) {
            throw ApiException.bad("Số tiền OnePAY Sandbox phải từ 1.000đ đến 100.000.000đ.");
        }
        String cleanRef = (referenceCode == null ? "ORDER" : referenceCode).replaceAll("[^A-Za-z0-9]", "");
        if (cleanRef.length() > 24) cleanRef = cleanRef.substring(0, 24);
        String merchTxnRef = cleanRef + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        String url = buildPayUrl(merchTxnRef, amount, channel, remoteAddress, returnUrl,
                againLink == null || againLink.isBlank() ? checkoutPage : againLink,
                referenceCode == null ? "ARES Sandbox" : referenceCode);
        return new OrderSession(merchTxnRef, url, amount, channel, Instant.now().plus(VALIDITY));
    }

    private static String buildPayUrl(String reference, long amount, Channel channel, String remoteAddress,
                                      String returnUrl, String againLink, String orderInfo) {
        Map<String, String> request = parameters(reference, "pay");
        request.put("vpc_Amount", Long.toString(amount * 100));
        if (channel != null) {
            request.put("vpc_CardList", channel.name());
        }
        request.put("vpc_Currency", "VND");
        request.put("vpc_Locale", "vn");
        request.put("vpc_OrderInfo", orderInfo);
        request.put("vpc_ReturnURL", returnUrl);
        request.put("vpc_TicketNo", sanitizeIp(remoteAddress));
        request.put("vpc_SecureHash", signature(request));
        request.put("AgainLink", againLink);
        request.put("Title", "ARES Sandbox");
        return BASE_URL + "/paygate/vpcpay.op?" + encode(request);
    }

    public boolean verifyReturn(Map<String, String> params) {
        if (!enabled || params == null || params.isEmpty()) return false;
        if (!MERCHANT.equals(params.get("vpc_Merchant"))) return false;
        String got = params.get("vpc_SecureHash");
        if (got == null || got.isBlank()) return false;
        return Hmac.equalsHex(signature(params), got);
    }

    public Checkout current(long owner, Channel channel, boolean refresh) {
        requireEnabled();
        SessionKey key = new SessionKey(owner, channel);
        if (!refresh) return sessions.get(key);
        return sessions.computeIfPresent(key, (ignored, previous) -> lookup(previous));
    }

    public QueryResult queryDr(String merchTxnRef) {
        requireEnabled();
        if (merchTxnRef == null || merchTxnRef.isBlank()) {
            throw ApiException.bad("Thiếu mã giao dịch OnePAY (vpc_MerchTxnRef).");
        }
        String cleanRef = merchTxnRef.trim();
        Map<String, String> request = parameters(cleanRef, "queryDR");
        request.put("vpc_User", "op01");
        request.put("vpc_Password", "op123456");
        request.put("vpc_SecureHash", signature(request));
        String body;
        try {
            body = http.post().uri("/msp/api/v1/vpc/invoices/queries").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(encode(request)).retrieve().body(String.class);
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "OnePAY Sandbox chưa trả kết quả. Vui lòng kiểm tra lại sau.");
        }
        Map<String, String> result = decode(body);
        if (!Hmac.equalsHex(signature(result), result.get("vpc_SecureHash"))
                || !cleanRef.equals(result.get("vpc_MerchTxnRef"))) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "OnePAY Sandbox chưa trả trạng thái đã xác thực.");
        }
        boolean exists = "Y".equals(result.get("vpc_DRExists"));
        String code = result.getOrDefault("vpc_TxnResponseCode", "");
        boolean paid = exists && "0".equals(code);
        long amount = 0;
        try {
            amount = Long.parseLong(result.getOrDefault("vpc_Amount", "0")) / 100;
        } catch (NumberFormatException ignored) {}
        String txNo = result.getOrDefault("vpc_TransactionNo", cleanRef);
        return new QueryResult(exists, paid, code, amount, txNo, body);
    }

    private Checkout lookup(Checkout previous) {
        if (!"PENDING".equals(previous.status())) return previous;
        QueryResult res = queryDr(previous.reference());
        String status = "PENDING";
        if (res.paid()) {
            if (res.amount() != previous.amount()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Số tiền OnePAY xác nhận khác giao dịch Sandbox.");
            }
            status = "SUCCEEDED";
        } else if (Instant.now().isAfter(previous.expiresAt())) {
            status = "EXPIRED";
        }
        return new Checkout(previous.reference(), previous.amount(), previous.channel(), status, previous.checkoutUrl(),
                previous.expiresAt());
    }

    private void requireEnabled() {
        if (!enabled) throw ApiException.notFound("Chưa bật OnePAY Sandbox.");
    }

    private static String sanitizeIp(String remoteAddress) {
        if (remoteAddress == null || remoteAddress.isBlank()) return "127.0.0.1";
        String trimmed = remoteAddress.trim();
        if (trimmed.contains(":") || trimmed.length() > 15) return "127.0.0.1";
        return trimmed;
    }

    private static Map<String, String> parameters(String reference, String command) {
        return new TreeMap<>(Map.of("vpc_Command", command, "vpc_Version", "2", "vpc_MerchTxnRef", reference,
                "vpc_Merchant", MERCHANT, "vpc_AccessCode", ACCESS_CODE));
    }

    public static String signature(Map<String, String> fields) {
        String data = new TreeMap<>(fields).entrySet().stream()
                .filter(field -> field.getKey() != null && field.getValue() != null && !field.getValue().isEmpty())
                .filter(field -> !field.getKey().equals("vpc_SecureHash") && !field.getKey().equals("vpc_SecureHashType"))
                .filter(field -> field.getKey().startsWith("vpc_") || field.getKey().startsWith("user_"))
                .map(field -> field.getKey() + "=" + field.getValue())
                .collect(Collectors.joining("&"));
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SAMPLE_KEY, "HmacSHA256"));
            return HexFormat.of().withUpperCase().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("OnePAY signing failed", e);
        }
    }

    private static String encode(Map<String, String> fields) {
        return fields.entrySet().stream().map(field -> URLEncoder.encode(field.getKey(), StandardCharsets.UTF_8)
                + "=" + URLEncoder.encode(field.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
    }

    private static Map<String, String> decode(String body) {
        Map<String, String> fields = new TreeMap<>();
        if (body == null) return fields;
        try {
            for (String field : body.split("&")) {
                String[] pair = field.split("=", 2);
                if (pair.length == 2) {
                    fields.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                            URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
                }
            }
        } catch (IllegalArgumentException e) {
            fields.clear();
        }
        return fields;
    }
}
