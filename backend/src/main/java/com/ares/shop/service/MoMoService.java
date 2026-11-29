package com.ares.shop.service;

import com.ares.shop.model.CustomerOrder;
import com.ares.shop.service.payment.Hmac;
import com.ares.shop.service.payment.PaymentProps;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Cổng MoMo (API v2, captureWallet). Đơn CHỈ được xác nhận qua IPN có chữ ký hợp lệ (xem verifyIpn).
 * Key lấy từ biến môi trường MOMO_PARTNER_CODE / MOMO_ACCESS_KEY / MOMO_SECRET_KEY.
 */
@Service
public class MoMoService {
    private final PaymentProps props;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();

    public MoMoService(PaymentProps props) { this.props = props; }

    public boolean ready() { return props.momoReady(); }

    /** Chuỗi ký khi tạo giao dịch (theo tài liệu MoMo). */
    public static String createRawSignature(String accessKey, long amount, String extraData, String ipnUrl, String orderId, String orderInfo,
                                            String partnerCode, String redirectUrl, String requestId, String requestType) {
        return "accessKey=" + accessKey + "&amount=" + amount + "&extraData=" + extraData + "&ipnUrl=" + ipnUrl
                + "&orderId=" + orderId + "&orderInfo=" + orderInfo + "&partnerCode=" + partnerCode
                + "&redirectUrl=" + redirectUrl + "&requestId=" + requestId + "&requestType=" + requestType;
    }

    /** Chuỗi ký của IPN / redirect (theo tài liệu MoMo). */
    public static String ipnRawSignature(String accessKey, Map<String, ?> p) {
        return "accessKey=" + accessKey + "&amount=" + s(p, "amount") + "&extraData=" + s(p, "extraData")
                + "&message=" + s(p, "message") + "&orderId=" + s(p, "orderId") + "&orderInfo=" + s(p, "orderInfo")
                + "&orderType=" + s(p, "orderType") + "&partnerCode=" + s(p, "partnerCode") + "&payType=" + s(p, "payType")
                + "&requestId=" + s(p, "requestId") + "&responseTime=" + s(p, "responseTime") + "&resultCode=" + s(p, "resultCode")
                + "&transId=" + s(p, "transId");
    }

    private static String s(Map<String, ?> p, String k) { Object v = p.get(k); return v == null ? "" : String.valueOf(v); }

    /** Xác thực chữ ký HMAC-SHA256 của IPN/redirect và partnerCode. */
    public boolean verifyIpn(Map<String, ?> p) {
        if (!ready()) return false;
        if (!props.momoPartnerCode.equals(s(p, "partnerCode"))) return false;
        String expected = Hmac.sha256Hex(props.momoSecretKey, ipnRawSignature(props.momoAccessKey, p));
        return Hmac.equalsHex(expected, s(p, "signature"));
    }

    /** Mã đơn nội bộ từ orderId MoMo dạng CODE_timestamp. */
    public static String orderCodeOf(String momoOrderId) {
        if (momoOrderId == null) return null;
        int i = momoOrderId.indexOf('_');
        return (i > 0 ? momoOrderId.substring(0, i) : momoOrderId).toUpperCase(Locale.ROOT);
    }

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36";

    public record QueryResult(int resultCode, long amount, String transId, String message, String rawJson) {}

    private static String toPublicSafeRedirect(String base) {
        if (base == null || base.isBlank()) return "http://127.0.0.1:8080";
        return base.replace("://localhost:", "://127.0.0.1:").replace("://localhost/", "://127.0.0.1/");
    }

    private static String toPublicSafeIpn(String base) {
        if (base != null && base.startsWith("https://") && !base.contains("localhost") && !base.contains("127.0.0.1")) {
            return base + "/api/payment/momo/ipn";
        }
        return "https://test-payment.momo.vn/v2/gateway/api/ipn";
    }

    public static boolean supportsRequestType(String requestType) {
        return requestType == null || requestType.isBlank()
                || Set.of("captureWallet", "payWithATM", "payWithCC").contains(requestType.trim());
    }

    /** Dùng URL mặc định: redirect về backend, IPN về /api/payment/momo/ipn (hoặc fallback khi chạy local). */
    public Map<String, Object> createPayment(CustomerOrder order, long amount) throws Exception {
        return createPayment(order, amount, "");
    }

    /** Dùng URL mặc định với requestType tuỳ chọn (payWithATM / payWithCC / captureWallet). */
    public Map<String, Object> createPayment(CustomerOrder order, long amount, String requestType) throws Exception {
        if (!supportsRequestType(requestType)) {
            throw new IllegalArgumentException("Phương thức MoMo không hợp lệ");
        }
        String resolved = requestType == null || requestType.isBlank()
                ? (props.momoEndpoint != null && props.momoEndpoint.startsWith("https://test-payment.momo.vn")
                    ? "payWithATM" : "captureWallet")
                : requestType.trim();
        return createPayment(order, amount, toPublicSafeRedirect(props.backendBase()) + "/api/payment/momo/return",
                toPublicSafeIpn(props.backendBase()), resolved);
    }

    /** Tạo giao dịch trên cổng MoMo. Lỗi => ném exception (không còn link/QR giả). */
    public Map<String, Object> createPayment(CustomerOrder order, long amount, String redirectUrl, String ipnUrl) throws Exception {
        return createPayment(order, amount, redirectUrl, ipnUrl, "captureWallet");
    }

    /** Tạo giao dịch trên cổng MoMo với requestType chỉ định. */
    public Map<String, Object> createPayment(CustomerOrder order, long amount, String redirectUrl, String ipnUrl, String requestType) throws Exception {
        if (!ready()) throw new IllegalStateException("MoMo chưa được cấu hình");
        if (!supportsRequestType(requestType)) {
            throw new IllegalArgumentException("Phương thức MoMo không hợp lệ");
        }
        String orderId = order.code + "_" + System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();
        String orderInfo = "Thanh toan don hang " + order.code + " tai ARES Toys";
        String extraData = "";
        String effectiveType = requestType == null || requestType.isBlank() ? "captureWallet" : requestType.trim();
        String raw = createRawSignature(props.momoAccessKey, amount, extraData, ipnUrl, orderId, orderInfo,
                props.momoPartnerCode, redirectUrl, requestId, effectiveType);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", props.momoPartnerCode);
        body.put("partnerName", "ARES Toys");
        body.put("storeId", "AresShowroom");
        body.put("requestId", requestId);
        body.put("amount", amount);
        body.put("orderId", orderId);
        body.put("orderInfo", orderInfo);
        body.put("redirectUrl", redirectUrl);
        body.put("ipnUrl", ipnUrl);
        body.put("lang", "vi");
        body.put("extraData", extraData);
        body.put("requestType", effectiveType);
        body.put("signature", Hmac.sha256Hex(props.momoSecretKey, raw));

        HttpRequest req = HttpRequest.newBuilder(URI.create(props.momoEndpoint + "/v2/gateway/api/create"))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        String resBody = res.body() == null ? "" : res.body().trim();
        if (res.statusCode() != 200 || !resBody.startsWith("{")) {
            if (res.statusCode() == 403 || resBody.startsWith("<")) {
                throw new IllegalStateException("Cổng MoMo Sandbox (test-payment.momo.vn) đang chặn kết nối hoặc bảo trì (HTTP "
                        + res.statusCode() + "). Vui lòng đổi sang ZaloPay, VNPay, OnePAY, VietQR hoặc COD.");
            }
            throw new IllegalStateException("MoMo Gateway phản hồi mã " + res.statusCode() + ": " + resBody);
        }
        JsonNode n = json.readTree(resBody);
        if (n.path("resultCode").asInt(-1) != 0 || !n.hasNonNull("payUrl"))
            throw new IllegalStateException("MoMo: " + n.path("message").asText("khong tao duoc giao dich"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("payUrl", n.path("payUrl").asText());
        out.put("paymentUrl", n.path("payUrl").asText());
        out.put("qrCodeUrl", n.path("qrCodeUrl").asText(""));
        out.put("deeplink", n.path("deeplink").asText(""));
        out.put("orderId", orderId);
        return out;
    }

    /** Kiểm tra trạng thái giao dịch server-to-server trên MoMo (/v2/gateway/api/query). */
    public QueryResult queryTransaction(String momoOrderId) throws Exception {
        if (!ready()) throw new IllegalStateException("MoMo chưa được cấu hình");
        String requestId = UUID.randomUUID().toString();
        String raw = "accessKey=" + props.momoAccessKey
                + "&orderId=" + momoOrderId
                + "&partnerCode=" + props.momoPartnerCode
                + "&requestId=" + requestId;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", props.momoPartnerCode);
        body.put("requestId", requestId);
        body.put("orderId", momoOrderId);
        body.put("lang", "vi");
        body.put("signature", Hmac.sha256Hex(props.momoSecretKey, raw));

        HttpRequest req = HttpRequest.newBuilder(URI.create(props.momoEndpoint + "/v2/gateway/api/query"))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        String resBody = res.body() == null ? "" : res.body().trim();
        if (res.statusCode() != 200 || !resBody.startsWith("{")) {
            throw new IllegalStateException("MoMo Query phan hoi ma " + res.statusCode());
        }
        JsonNode n = json.readTree(resBody);
        return new QueryResult(
                n.path("resultCode").asInt(-1),
                n.path("amount").asLong(0),
                n.path("transId").asText(""),
                n.path("message").asText(""),
                resBody
        );
    }
}
