package com.ares.shop.web;

import com.ares.shop.model.CustomerOrder;
import com.ares.shop.model.Enums;
import com.ares.shop.model.GiftCard;
import com.ares.shop.model.User;
import com.ares.shop.repo.GiftCardRepo;
import com.ares.shop.repo.OrderRepo;
import com.ares.shop.repo.UserRepo;
import com.ares.shop.service.MailService;
import com.ares.shop.service.MoMoService;
import com.ares.shop.service.VnPayService;
import com.ares.shop.service.payment.*;
import com.ares.shop.service.payment.PaymentConfirmationService.Result;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thanh toán qua cổng bên thứ 3 & webhook xác thực:
 *  - ZaloPay Sandbox / OnePAY Sandbox: chuyển hướng sang trang thanh toán do cổng cung cấp,
 *    xác nhận đơn qua queryDR / /v2/query hoặc callback/IPN có chữ ký hợp lệ.
 *  - MoMo / VNPay: chỉ xác nhận qua IPN có chữ ký hợp lệ. Return URL chỉ để hiển thị kết quả.
 *  - Chuyển khoản VietQR: xác nhận tự động qua webhook SePay / payOS / Casso.
 *  Không có endpoint tự đánh dấu "đã thanh toán".
 */
@RestController
@RequestMapping("/api/payment")
public class PaymentController {
    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);
    private static final List<Long> GIFT_CARD_AMOUNTS = List.of(100_000L, 200_000L, 500_000L, 1_000_000L, 2_000_000L);

    private final OrderRepo orders;
    private final GiftCardRepo giftCards;
    private final UserRepo users;
    private final MailService mail;
    private final VnPayService vnPay;
    private final MoMoService moMo;
    private final PayOsService payOs;
    private final PaymentProps props;
    private final ZaloPaySandboxService zaloPaySandbox;
    private final OnePaySandboxService onePaySandbox;
    private final PaymentConfirmationService confirm;
    private final GatewayReconciliationService reconciler;
    private final Map<String, BankWebhookProvider> providers = new HashMap<>();
    private final boolean devSimulate;
    private final Set<String> allowedOrigins;
    private final Map<String, String> returnOrigins = new ConcurrentHashMap<>();
    private final ObjectMapper json = new ObjectMapper();

    public PaymentController(OrderRepo orders, GiftCardRepo giftCards, UserRepo users, MailService mail,
                             VnPayService vnPay, MoMoService moMo, PayOsService payOs, PaymentProps props,
                             PaymentConfirmationService confirm, List<BankWebhookProvider> list,
                             ZaloPaySandboxService zaloPaySandbox, OnePaySandboxService onePaySandbox,
                             GatewayReconciliationService reconciler,
                             @Value("${app.payment.dev-simulate.enabled:false}") boolean devSimulate,
                             @Value("${app.frontend-origins:}") String extraOrigins) {
        this.orders = orders;
        this.giftCards = giftCards;
        this.users = users;
        this.mail = mail;
        this.vnPay = vnPay;
        this.moMo = moMo;
        this.payOs = payOs;
        this.props = props;
        this.confirm = confirm;
        this.zaloPaySandbox = zaloPaySandbox;
        this.onePaySandbox = onePaySandbox;
        this.reconciler = reconciler;
        this.devSimulate = false; // Provider sandbox only; never self-confirm a payment.
        list.forEach(p -> providers.put(p.name().toLowerCase(Locale.ROOT), p));
        this.allowedOrigins = buildAllowedOrigins(props.frontendUrl, extraOrigins);
    }

    private static Set<String> buildAllowedOrigins(String frontend, String extraOrigins) {
        Set<String> set = new LinkedHashSet<>();
        String main = normalizeOrigin(frontend);
        if (!main.isEmpty()) set.add(main);
        if ("http://localhost:5173".equals(main)) {
            set.addAll(List.of("http://127.0.0.1:5173", "http://localhost:4173", "http://localhost:5174",
                    "http://localhost:5176", "http://localhost:5177"));
        }
        if (extraOrigins != null) {
            Arrays.stream(extraOrigins.split(","))
                    .map(PaymentController::normalizeOrigin)
                    .filter(s -> !s.isEmpty() && !"*".equals(s))
                    .forEach(set::add);
        }
        return Set.copyOf(set);
    }

    private static String normalizeOrigin(String origin) {
        if (origin == null) return "";
        String trimmed = origin.trim();
        while (trimmed.endsWith("/")) trimmed = trimmed.substring(0, trimmed.length() - 1);
        return trimmed;
    }

    private void rememberOrigin(String key, HttpServletRequest req, String bodyOrigin) {
        if (key == null || key.isBlank()) return;
        String candidate = normalizeOrigin(bodyOrigin);
        if (candidate.isEmpty() && req != null) {
            candidate = normalizeOrigin(req.getHeader("Origin"));
        }
        if (!candidate.isEmpty() && allowedOrigins.contains(candidate)) {
            if (returnOrigins.size() >= 2000) returnOrigins.clear();
            returnOrigins.put(key.trim().toUpperCase(Locale.ROOT), candidate);
        }
    }

    private String originFor(String key) {
        if (key != null && !key.isBlank()) {
            String saved = returnOrigins.get(key.trim().toUpperCase(Locale.ROOT));
            if (saved != null && !saved.isBlank()) return saved;
        }
        return normalizeOrigin(props.frontendUrl);
    }

    // ------------------------------------------------------------------ tiện ích

    private CustomerOrder own(String code) {
        User u = Current.userOrNull();
        String c = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        CustomerOrder o = orders.findByCode(c)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng " + code));
        if (o.user != null) {
            if (u == null) throw ApiException.unauthorized("Vui lòng đăng nhập để xem đơn hàng");
            if (u.role == Enums.Role.USER && !o.user.id.equals(u.id)) {
                throw ApiException.forbidden("Bạn không có quyền truy cập đơn hàng này");
            }
        }
        return o;
    }

    private static CustomerOrder payable(CustomerOrder o) {
        if (o.status == Enums.OrderStatus.CANCELLED) throw ApiException.bad("Đơn hàng đã huỷ");
        if (o.paymentStatus == Enums.PaymentStatus.PAID) throw ApiException.bad("Đơn hàng đã được thanh toán");
        if (PaymentConfirmationService.amountDue(o) <= 0) throw ApiException.bad("Đơn hàng không còn số tiền cần thanh toán");
        return o;
    }

    private static String enc(String s) { return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8); }

    private ResponseEntity<Void> redirectToOrderPage(String code, String gw, String payStatus) {
        String cleanCode = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        String url = originFor(cleanCode) + "/orders/" + enc(cleanCode)
                + "?gw=" + enc(gw) + "&pay_status=" + enc(payStatus)
                + ("success".equalsIgnoreCase(payStatus) ? "&auto_home=1" : "");
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    private ResponseEntity<Void> redirectToGiftCardsPage(String code, String status) {
        String cleanCode = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        String url = originFor(cleanCode) + "/gift-cards?gc_status=" + enc(status)
                + (cleanCode.isEmpty() ? "" : "&code=" + enc(cleanCode));
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    private static Map<String, String> lower(HttpHeaders h) {
        Map<String, String> m = new HashMap<>();
        h.forEach((k, v) -> { if (!v.isEmpty()) m.put(k.toLowerCase(Locale.ROOT), v.get(0)); });
        return m;
    }

    private Result safeApply(java.util.function.Supplier<Result> s) {
        try { return s.get(); }
        catch (PaymentConfirmationService.DuplicateTransactionException d) { return Result.DUPLICATE; }
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    // ------------------------------------------------------------------ cho frontend

    /** Phương thức đang bật (để frontend ẩn/hiện). */
    @GetMapping("/config")
    public Map<String, Object> config() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bankQr", props.bankConfigured());
        m.put("bankAutoConfirm", props.anyBankWebhook());
        m.put("sepay", providers.get("sepay").enabled());
        m.put("payos", props.payosReady());
        m.put("casso", providers.get("casso").enabled());
        m.put("momo", moMo.ready());
        m.put("vnpay", vnPay.ready());
        m.put("zalopay", zaloPaySandbox.enabled());
        m.put("onepay", onePaySandbox.enabled());
        Map<String, String> reasons = new LinkedHashMap<>();
        reasons.put("BANK_QR", props.bankConfigured() ? "" : "Chưa cấu hình tài khoản ngân hàng nhận tiền");
        reasons.put("MOMO", moMo.ready() ? "" : "Chưa cấu hình tài khoản merchant MoMo");
        reasons.put("VNPAY", vnPay.ready() ? "" : "Chưa cấu hình tài khoản merchant VNPAY");
        reasons.put("ZALOPAY", zaloPaySandbox.enabled() ? "" : "Chưa bật cổng ZaloPay Sandbox");
        reasons.put("ONEPAY", onePaySandbox.enabled() ? "" : "Chưa bật cổng OnePAY Sandbox");
        reasons.put("INSTALLMENT", props.bankConfigured() ? "" : "Chưa cấu hình phương thức trả góp");
        m.put("unavailableReasons", reasons);
        m.put("devSimulate", false);
        m.put("zaloPaySandbox", zaloPaySandbox.enabled());
        m.put("onePaySandbox", onePaySandbox.enabled());
        m.put("vnpaySandbox", props.vnpayPayUrl.startsWith("https://sandbox.vnpayment.vn/"));
        m.put("momoSandbox", props.momoEndpoint.startsWith("https://test-payment.momo.vn"));
        m.put("callbackReady", props.backendBase().startsWith("https://") && !props.backendBase().contains("localhost"));
        return m;
    }

    /** Thông tin chuyển khoản + ảnh VietQR (cùng 1 nguồn cấu hình). */
    @GetMapping("/vietqr/{code}")
    public Map<String, Object> getVietQr(@PathVariable String code) {
        CustomerOrder o = own(code);
        Map<String, Object> m = new LinkedHashMap<>(props.bankInfo(o.code, PaymentConfirmationService.amountDue(o)));
        m.put("orderCode", o.code);
        return m;
    }

    @PostMapping("/vnpay/create-url")
    public Map<String, Object> createVnPayUrl(@RequestBody Map<String, String> body, HttpServletRequest req) {
        if (!vnPay.ready()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "VNPay chưa được cấu hình");
        CustomerOrder o = payable(own(body.get("orderCode")));
        rememberOrigin(o.code, req, body.get("returnOrigin"));
        long amount = PaymentConfirmationService.amountDue(o);
        String bankCode = body.getOrDefault("bankCode", "");
        if (!VnPayService.supportsBankCode(bankCode)) throw ApiException.bad("Phương thức VNPAY không hợp lệ");
        String url = vnPay.createPaymentUrlForChannel(o, amount, req.getRemoteAddr(), bankCode);
        return Map.of("orderCode", o.code, "paymentUrl", url, "amount", amount);
    }

    @PostMapping("/momo/create-url")
    @Transactional
    public Map<String, Object> createMoMoUrl(@RequestBody Map<String, String> body, HttpServletRequest req) {
        if (!moMo.ready()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "MoMo chưa được cấu hình");
        CustomerOrder o = payable(own(body.get("orderCode")));
        rememberOrigin(o.code, req, body.get("returnOrigin"));
        long amount = PaymentConfirmationService.amountDue(o);
        String requestType = body.getOrDefault("requestType", "");
        if (!MoMoService.supportsRequestType(requestType)) {
            throw ApiException.bad("Phương thức MoMo không hợp lệ");
        }
        try {
            Map<String, Object> res = moMo.createPayment(o, amount, requestType);
            o.transactionRef = "MOMO-PENDING:" + res.get("orderId");
            orders.save(o);
            res.put("orderCode", o.code); res.put("amount", amount);
            return res;
        } catch (Exception e) {
            log.warn("MoMo create failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Không tạo được giao dịch MoMo: " + e.getMessage());
        }
    }

    @PostMapping("/momo/verify/{code}")
    public Map<String, Object> verifyMoMoOrder(@PathVariable String code) {
        CustomerOrder o = own(code);
        if (o.paymentStatus == Enums.PaymentStatus.PAID) {
            return Map.of("paid", true, "paymentStatus", o.paymentStatus.name(), "orderCode", o.code);
        }
        String momoOrderId = o.transactionRef != null && o.transactionRef.startsWith("MOMO-PENDING:")
                ? o.transactionRef.substring("MOMO-PENDING:".length())
                : "";
        if (momoOrderId.isBlank()) {
            throw ApiException.bad("Đơn hàng chưa có phiên giao dịch MoMo để kiểm tra.");
        }
        try {
            var qr = moMo.queryTransaction(momoOrderId);
            boolean paid = false;
            if (qr.resultCode() == 0 && qr.amount() == PaymentConfirmationService.amountDue(o)) {
                String txId = firstNonBlank(qr.transId(), momoOrderId);
                Result r = safeApply(() -> confirm.applyGateway("MOMO", txId, o.code, qr.amount(), qr.rawJson(), Enums.PaymentMethod.MOMO));
                paid = r == Result.APPLIED || r == Result.ALREADY_PAID || r == Result.DUPLICATE;
            }
            CustomerOrder reloaded = confirm.find(o.code).orElse(o);
            return Map.of(
                    "paid", paid || reloaded.paymentStatus == Enums.PaymentStatus.PAID,
                    "paymentStatus", reloaded.paymentStatus.name(),
                    "resultCode", qr.resultCode(),
                    "message", qr.message(),
                    "orderCode", reloaded.code
            );
        } catch (Exception e) {
            log.warn("MoMo verify failed for {}: {}", o.code, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Không kiểm tra được trạng thái MoMo: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ ZaloPay Sandbox (Đơn hàng thật)

    @PostMapping("/zalopay/create-url")
    @Transactional
    public Map<String, Object> createZaloPayOrderUrl(@RequestBody Map<String, String> body, HttpServletRequest req) {
        if (!zaloPaySandbox.enabled()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "ZaloPay Sandbox chưa được bật");
        CustomerOrder o = payable(own(body.get("orderCode")));
        rememberOrigin(o.code, req, body.get("returnOrigin"));
        long amount = PaymentConfirmationService.amountDue(o);
        var channel = ZaloPaySandboxService.parseChannel(body.get("channel"));
        String returnUrl = props.backendBase() + "/api/payment/zalopay/return?orderCode=" + enc(o.code);
        String callbackUrl = props.backendBase() + "/api/payment/zalopay/ipn";
        var session = zaloPaySandbox.createForOrder(o.code, amount, channel, returnUrl, callbackUrl);
        o.transactionRef = "ZALOPAY-PENDING:" + session.appTransId();
        orders.save(o);
        return Map.of(
                "orderCode", o.code,
                "paymentUrl", session.checkoutUrl(),
                "appTransId", session.appTransId(),
                "amount", amount
        );
    }

    @GetMapping("/zalopay/return")
    public ResponseEntity<Void> zaloPayOrderReturn(@RequestParam(required = false) String orderCode,
                                                   @RequestParam(required = false) String appTransId,
                                                   @RequestParam(required = false) String apptransid,
                                                   @RequestParam(required = false) String status) {
        String txRef = firstNonBlank(appTransId, apptransid);
        String code = firstNonBlank(orderCode, ZaloPaySandboxService.orderCodeOf(txRef));
        CustomerOrder o = confirm.find(code).orElse(null);
        if (o == null) return redirectToOrderPage(code, "zalopay", "failed");
        if (o.paymentStatus == Enums.PaymentStatus.PAID) return redirectToOrderPage(o.code, "zalopay", "success");
        if (txRef.isBlank() && o.transactionRef != null && o.transactionRef.startsWith("ZALOPAY-PENDING:")) {
            txRef = o.transactionRef.substring("ZALOPAY-PENDING:".length());
        }
        if (txRef.isBlank()) return redirectToOrderPage(o.code, "zalopay", "failed");
        try {
            var qr = zaloPaySandbox.queryOrder(txRef);
            if (qr.returnCode() == 1) {
                long due = PaymentConfirmationService.amountDue(o);
                if (qr.amount() != due) {
                    return redirectToOrderPage(o.code, "zalopay", "failed");
                }
                String txId = firstNonBlank(qr.zpTransId(), txRef);
                Result r = safeApply(() -> confirm.applyGateway("ZALOPAY", txId, o.code, qr.amount(), qr.rawJson(), Enums.PaymentMethod.ZALOPAY));
                boolean ok = r == Result.APPLIED || r == Result.ALREADY_PAID
                        || (r == Result.DUPLICATE && confirm.find(o.code).map(ord -> ord.paymentStatus == Enums.PaymentStatus.PAID).orElse(false));
                return redirectToOrderPage(o.code, "zalopay", ok ? "success" : "failed");
            }
            if (qr.returnCode() == 3 || "1".equals(status)) {
                return redirectToOrderPage(o.code, "zalopay", "pending");
            }
            return redirectToOrderPage(o.code, "zalopay", "failed");
        } catch (ApiException e) {
            log.warn("ZaloPay return query fallback to pending for {}: {}", o.code, e.getMessage());
            return redirectToOrderPage(o.code, "zalopay", "pending");
        }
    }

    @PostMapping("/zalopay/verify/{code}")
    public Map<String, Object> verifyZaloPayOrder(@PathVariable String code) {
        CustomerOrder o = own(code);
        if (o.paymentStatus == Enums.PaymentStatus.PAID) {
            return Map.of("paid", true, "paymentStatus", o.paymentStatus.name(), "orderCode", o.code);
        }
        String txRef = o.transactionRef != null && o.transactionRef.startsWith("ZALOPAY-PENDING:")
                ? o.transactionRef.substring("ZALOPAY-PENDING:".length())
                : "";
        if (txRef.isBlank()) {
            throw ApiException.bad("Đơn hàng chưa có phiên giao dịch ZaloPay để kiểm tra.");
        }
        var qr = zaloPaySandbox.queryOrder(txRef);
        boolean paid = false;
        if (qr.returnCode() == 1 && qr.amount() == PaymentConfirmationService.amountDue(o)) {
            String txId = firstNonBlank(qr.zpTransId(), txRef);
            Result r = safeApply(() -> confirm.applyGateway("ZALOPAY", txId, o.code, qr.amount(), qr.rawJson(), Enums.PaymentMethod.ZALOPAY));
            paid = r == Result.APPLIED || r == Result.ALREADY_PAID || r == Result.DUPLICATE;
        }
        CustomerOrder reloaded = confirm.find(o.code).orElse(o);
        return Map.of(
                "paid", paid || reloaded.paymentStatus == Enums.PaymentStatus.PAID,
                "paymentStatus", reloaded.paymentStatus.name(),
                "gatewayReturnCode", qr.returnCode(),
                "orderCode", reloaded.code
        );
    }

    @PostMapping("/zalopay/ipn")
    public Map<String, Object> zaloPayIpn(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        try {
            if (body == null) {
                out.put("return_code", -1);
                out.put("return_message", "empty body");
                return out;
            }
            String data = body.get("data") == null ? "" : String.valueOf(body.get("data"));
            String mac = body.get("mac") == null ? "" : String.valueOf(body.get("mac"));
            if (!zaloPaySandbox.verifyCallback(data, mac)) {
                out.put("return_code", -1);
                out.put("return_message", "mac not equal");
                return out;
            }
            JsonNode node = json.readTree(data);
            String appTransId = node.path("app_trans_id").asText("");
            String zpTransId = node.path("zp_trans_id").asText("");
            long amount = node.path("amount").asLong(0);
            String code = ZaloPaySandboxService.orderCodeOf(appTransId);
            String txId = firstNonBlank(zpTransId, appTransId);
            Result r = safeApply(() -> confirm.applyGateway("ZALOPAY", txId, code, amount, data, Enums.PaymentMethod.ZALOPAY));
            log.info("ZaloPay IPN order={} tx={} => {}", code, txId, r);
            out.put("return_code", 1);
            out.put("return_message", "success");
            return out;
        } catch (Exception e) {
            log.warn("ZaloPay IPN error: {}", e.getMessage());
            out.put("return_code", 0);
            out.put("return_message", e.getMessage());
            return out;
        }
    }

    // ------------------------------------------------------------------ OnePAY Sandbox (Đơn hàng thật)

    @PostMapping("/onepay/create-url")
    @Transactional
    public Map<String, Object> createOnePayOrderUrl(@RequestBody Map<String, String> body, HttpServletRequest req) {
        if (!onePaySandbox.enabled()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "OnePAY Sandbox chưa được bật");
        CustomerOrder o = payable(own(body.get("orderCode")));
        rememberOrigin(o.code, req, body.get("returnOrigin"));
        long amount = PaymentConfirmationService.amountDue(o);
        var channel = OnePaySandboxService.parseChannel(body.get("channel"));
        String returnUrl = props.backendBase() + "/api/payment/onepay/return";
        String againLink = originFor(o.code) + "/orders/" + enc(o.code);
        var session = onePaySandbox.createForOrder(o.code, amount, channel, req.getRemoteAddr(), returnUrl, againLink);
        o.transactionRef = "ONEPAY-PENDING:" + session.merchTxnRef();
        orders.save(o);
        return Map.of(
                "orderCode", o.code,
                "paymentUrl", session.checkoutUrl(),
                "merchTxnRef", session.merchTxnRef(),
                "amount", amount
        );
    }

    @GetMapping("/onepay/return")
    public ResponseEntity<Void> onePayOrderReturn(@RequestParam Map<String, String> p) {
        String merchTxnRef = p.getOrDefault("vpc_MerchTxnRef", "");
        String code = OnePaySandboxService.orderCodeOf(merchTxnRef, p.get("vpc_OrderInfo"));
        if (!onePaySandbox.verifyReturn(p)) {
            CustomerOrder o = confirm.find(code).orElse(null);
            if (o != null && !merchTxnRef.isBlank() && ("ONEPAY-PENDING:" + merchTxnRef).equals(o.transactionRef)) {
                try {
                    var qr = onePaySandbox.queryDr(merchTxnRef);
                    if (qr.paid() && qr.amount() == PaymentConfirmationService.amountDue(o)) {
                        String txId = firstNonBlank(qr.transactionNo(), merchTxnRef);
                        Result r = safeApply(() -> confirm.applyGateway("ONEPAY", txId, o.code, qr.amount(), qr.rawBody(), Enums.PaymentMethod.ONEPAY));
                        boolean ok = r == Result.APPLIED || r == Result.ALREADY_PAID
                                || (r == Result.DUPLICATE && confirm.find(o.code).map(ord -> ord.paymentStatus == Enums.PaymentStatus.PAID).orElse(false));
                        if (ok) return redirectToOrderPage(o.code, "onepay", "success");
                    }
                } catch (Exception e) {
                    log.warn("OnePAY return QueryDR fallback failed for {}: {}", code, e.getMessage());
                }
            }
            return redirectToOrderPage(code, "onepay", "invalid");
        }
        if (!"0".equals(p.get("vpc_TxnResponseCode"))) {
            return redirectToOrderPage(code, "onepay", "failed");
        }
        long amount;
        try {
            amount = Long.parseLong(p.getOrDefault("vpc_Amount", "0")) / 100L;
        } catch (NumberFormatException e) {
            return redirectToOrderPage(code, "onepay", "failed");
        }
        String txId = firstNonBlank(p.get("vpc_TransactionNo"), merchTxnRef);
        Result r = safeApply(() -> confirm.applyGateway("ONEPAY", txId, code, amount, json(p), Enums.PaymentMethod.ONEPAY));
        boolean ok = r == Result.APPLIED || r == Result.ALREADY_PAID
                || (r == Result.DUPLICATE && confirm.find(code).map(ord -> ord.paymentStatus == Enums.PaymentStatus.PAID).orElse(false));
        return redirectToOrderPage(code, "onepay", ok ? "success" : "failed");
    }

    @PostMapping("/onepay/verify/{code}")
    public Map<String, Object> verifyOnePayOrder(@PathVariable String code) {
        CustomerOrder o = own(code);
        if (o.paymentStatus == Enums.PaymentStatus.PAID) {
            return Map.of("paid", true, "paymentStatus", o.paymentStatus.name(), "orderCode", o.code);
        }
        String merchTxnRef = o.transactionRef != null && o.transactionRef.startsWith("ONEPAY-PENDING:")
                ? o.transactionRef.substring("ONEPAY-PENDING:".length())
                : "";
        if (merchTxnRef.isBlank()) {
            throw ApiException.bad("Đơn hàng chưa có phiên giao dịch OnePAY để kiểm tra.");
        }
        var qr = onePaySandbox.queryDr(merchTxnRef);
        boolean paid = false;
        if (qr.paid() && qr.amount() == PaymentConfirmationService.amountDue(o)) {
            String txId = firstNonBlank(qr.transactionNo(), merchTxnRef);
            Result r = safeApply(() -> confirm.applyGateway("ONEPAY", txId, o.code, qr.amount(), qr.rawBody(), Enums.PaymentMethod.ONEPAY));
            paid = r == Result.APPLIED || r == Result.ALREADY_PAID || r == Result.DUPLICATE;
        }
        CustomerOrder reloaded = confirm.find(o.code).orElse(o);
        return Map.of(
                "paid", paid || reloaded.paymentStatus == Enums.PaymentStatus.PAID,
                "paymentStatus", reloaded.paymentStatus.name(),
                "responseCode", qr.responseCode(),
                "orderCode", reloaded.code
        );
    }

    // ------------------------------------------------------------------ GiftCard qua cổng Sandbox bên thứ 3

    @PostMapping("/giftcard/create-url")
    @Transactional
    public Map<String, Object> createGiftCardSandboxUrl(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        User me = Current.user();
        long amount;
        try {
            amount = Long.parseLong(String.valueOf(body.getOrDefault("amount", "0")));
        } catch (NumberFormatException e) {
            throw ApiException.bad("Mệnh giá thẻ quà không hợp lệ");
        }
        if (!GIFT_CARD_AMOUNTS.contains(amount)) {
            throw ApiException.bad("Mệnh giá: 100K, 200K, 500K, 1 triệu hoặc 2 triệu");
        }
        String rawTo = body.get("recipientEmail") == null ? "" : String.valueOf(body.get("recipientEmail")).trim();
        String recipient = rawTo.isBlank() ? me.email : rawTo;
        String rawMsg = body.get("message") == null ? null : String.valueOf(body.get("message"));
        String gateway = body.get("gateway") == null ? "ZALOPAY" : String.valueOf(body.get("gateway")).trim().toUpperCase(Locale.ROOT);
        String channelRaw = body.get("channel") == null ? "" : String.valueOf(body.get("channel"));
        String returnOrigin = body.get("returnOrigin") == null ? "" : String.valueOf(body.get("returnOrigin"));

        GiftCard g = new GiftCard();
        g.code = ShopPlusController.genCode("GC");
        g.initial = amount;
        g.balance = amount;
        g.buyerUserId = me.id;
        g.recipientEmail = recipient;
        g.message = rawMsg == null ? null : rawMsg.substring(0, Math.min(200, rawMsg.length()));
        g.active = false;
        g.expiresAt = LocalDateTime.now().plusYears(1);
        rememberOrigin(g.code, req, returnOrigin);

        String paymentUrl;
        if ("ONEPAY".equals(gateway)) {
            if (!onePaySandbox.enabled()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "OnePAY Sandbox chưa được bật");
            String returnUrl = props.backendBase() + "/api/payment/giftcard/onepay/return";
            String againLink = originFor(g.code) + "/gift-cards";
            var s = onePaySandbox.createForOrder(g.code, amount, OnePaySandboxService.parseChannel(channelRaw),
                    req.getRemoteAddr(), returnUrl, againLink);
            g.paymentRef = "ONEPAY-PENDING:" + s.merchTxnRef();
            paymentUrl = s.checkoutUrl();
        } else {
            if (!zaloPaySandbox.enabled()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "ZaloPay Sandbox chưa được bật");
            String returnUrl = props.backendBase() + "/api/payment/giftcard/zalopay/return?code=" + enc(g.code);
            var s = zaloPaySandbox.createForOrder(g.code, amount, ZaloPaySandboxService.parseChannel(channelRaw),
                    returnUrl, null);
            g.paymentRef = "ZALOPAY-PENDING:" + s.appTransId();
            paymentUrl = s.checkoutUrl();
        }
        giftCards.save(g);
        return Map.of("code", g.code, "gateway", gateway, "paymentUrl", paymentUrl, "amount", amount);
    }

    @GetMapping("/giftcard/zalopay/return")
    @Transactional
    public ResponseEntity<Void> giftCardZaloPayReturn(@RequestParam(required = false) String code,
                                                      @RequestParam(required = false) String appTransId,
                                                      @RequestParam(required = false) String apptransid) {
        String txRef = firstNonBlank(appTransId, apptransid);
        GiftCard g = null;
        if (code != null && !code.isBlank()) {
            g = giftCards.findByCodeIgnoreCase(code.trim()).orElse(null);
        }
        if (g == null && !txRef.isBlank()) {
            g = giftCards.findByPaymentRef("ZALOPAY-PENDING:" + txRef).orElse(null);
        }
        if (g == null) return redirectToGiftCardsPage(code, "failed");
        if (g.active) return redirectToGiftCardsPage(g.code, "success");
        if (txRef.isBlank() && g.paymentRef != null && g.paymentRef.startsWith("ZALOPAY-PENDING:")) {
            txRef = g.paymentRef.substring("ZALOPAY-PENDING:".length());
        }
        if (txRef.isBlank()) return redirectToGiftCardsPage(g.code, "failed");
        try {
            var qr = zaloPaySandbox.queryOrder(txRef);
            if (qr.returnCode() == 1 && qr.amount() == g.initial) {
                activateAndSendGiftCard(g, "ZALOPAY-" + firstNonBlank(qr.zpTransId(), txRef));
                return redirectToGiftCardsPage(g.code, "success");
            }
            if (qr.returnCode() == 3) {
                return redirectToGiftCardsPage(g.code, "pending");
            }
            return redirectToGiftCardsPage(g.code, "failed");
        } catch (ApiException e) {
            return redirectToGiftCardsPage(g.code, "pending");
        }
    }

    @GetMapping("/giftcard/onepay/return")
    @Transactional
    public ResponseEntity<Void> giftCardOnePayReturn(@RequestParam Map<String, String> p) {
        String code = firstNonBlank(p.get("vpc_OrderInfo"), OnePaySandboxService.orderCodeOf(p.get("vpc_MerchTxnRef"), p.get("vpc_OrderInfo")));
        if (!onePaySandbox.verifyReturn(p)) {
            return redirectToGiftCardsPage(code, "invalid");
        }
        GiftCard g = giftCards.findByCodeIgnoreCase(code).orElse(null);
        if (g == null && p.get("vpc_MerchTxnRef") != null) {
            g = giftCards.findByPaymentRef("ONEPAY-PENDING:" + p.get("vpc_MerchTxnRef")).orElse(null);
        }
        if (g == null) return redirectToGiftCardsPage(code, "failed");
        if (g.active) return redirectToGiftCardsPage(g.code, "success");
        if (!"0".equals(p.get("vpc_TxnResponseCode"))) {
            return redirectToGiftCardsPage(g.code, "failed");
        }
        long amount;
        try {
            amount = Long.parseLong(p.getOrDefault("vpc_Amount", "0")) / 100L;
        } catch (NumberFormatException e) {
            return redirectToGiftCardsPage(g.code, "failed");
        }
        if (amount != g.initial) {
            return redirectToGiftCardsPage(g.code, "failed");
        }
        String txId = firstNonBlank(p.get("vpc_TransactionNo"), p.get("vpc_MerchTxnRef"));
        activateAndSendGiftCard(g, "ONEPAY-" + txId);
        return redirectToGiftCardsPage(g.code, "success");
    }

    private void activateAndSendGiftCard(GiftCard g, String paymentRef) {
        if (g.active) return;
        g.active = true;
        g.paymentRef = paymentRef;
        giftCards.save(g);
        User buyer = g.buyerUserId == null ? null : users.findById(g.buyerUserId).orElse(null);
        String to = firstNonBlank(g.recipientEmail, buyer != null ? buyer.email : "");
        String senderName = buyer != null ? buyer.fullName : "ARES Toys";
        if (!to.isBlank()) {
            mail.send(to, "Bạn nhận được thẻ quà ARES Toys " + MailService.vnd(g.initial), "GIFT_CARD",
                    senderName + " gửi tặng bạn thẻ quà trị giá " + MailService.vnd(g.initial) + ".\n"
                            + (g.message == null ? "" : "Lời nhắn: “" + g.message + "”\n")
                            + "\nMã thẻ: " + g.code + "\nNhập mã khi thanh toán hoặc nạp vào ví tại Tài khoản › Ví & quà tặng. Hạn dùng 12 tháng.");
        }
    }

    /** Compatibility endpoint: an internal button cannot confirm receipt of funds. */
    @PostMapping("/sandbox-confirm/{code}")
    public Map<String, Object> sandboxConfirm(@PathVariable String code) {
        throw new ApiException(HttpStatus.GONE, "Chỉ xác nhận qua cổng thanh toán. Chức năng mô phỏng đã được gỡ.");
    }

    @PostMapping("/payos/create-link")
    public Map<String, Object> createPayOsLink(@RequestBody Map<String, String> body) {
        if (!props.payosReady()) throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "payOS chưa được cấu hình");
        CustomerOrder o = payable(own(body.get("orderCode")));
        long amount = PaymentConfirmationService.amountDue(o);
        String back = props.frontendUrl + "/orders/" + enc(o.code) + "?gw=payos";
        try {
            Map<String, Object> res = payOs.createPaymentLink(o, amount, back + "&pay_status=success", back + "&pay_status=cancel");
            res.put("orderCode", o.code);
            return res;
        } catch (Exception e) {
            log.warn("payOS create failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Không tạo được link payOS: " + e.getMessage());
        }
    }

    /** Trạng thái thanh toán (frontend & màn quầy polling). Chỉ trả thông tin tối thiểu. */
    @GetMapping("/status/{code}")
    public Map<String, Object> checkStatus(@PathVariable String code) {
        CustomerOrder o = orders.findByCode(code.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng " + code));
        o = reconciler.reconcileIfPending(o);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", o.code);
        m.put("paymentStatus", o.paymentStatus != null ? o.paymentStatus.name() : "UNPAID");
        m.put("status", o.status != null ? o.status.name() : "PENDING");
        m.put("total", o.total);
        m.put("paidAmount", o.paidAmount);
        m.put("amountDue", PaymentConfirmationService.amountDue(o));
        m.put("paymentMethod", o.paymentMethod != null ? o.paymentMethod.name() : "");
        m.put("paidAt", o.paidAt);
        return m;
    }

    // ------------------------------------------------------------------ VNPay

    /** IPN VNPay (server-to-server). Đăng ký URL này trong cổng merchant VNPay. */
    @GetMapping("/vnpay/ipn")
    public Map<String, String> vnPayIpn(@RequestParam Map<String, String> p) {
        try {
            if (!vnPay.verify(p)) return rsp("97", "Invalid Checksum");
            String code = p.getOrDefault("vnp_TxnRef", "");
            CustomerOrder o = confirm.find(code).orElse(null);
            if (o == null) return rsp("01", "Order not found");
            if (o.paymentStatus == Enums.PaymentStatus.PAID) return rsp("02", "Order already confirmed");
            long amount;
            try { amount = Long.parseLong(p.getOrDefault("vnp_Amount", "0")) / 100; } catch (NumberFormatException e) { return rsp("04", "Invalid amount"); }
            if (amount != PaymentConfirmationService.amountDue(o)) return rsp("04", "Invalid amount");
            boolean ok = "00".equals(p.get("vnp_ResponseCode")) && "00".equals(p.get("vnp_TransactionStatus"));
            if (!ok) return rsp("00", "Confirm Success"); // giao dịch thất bại: ghi nhận, không đổi trạng thái đơn
            String txId = p.getOrDefault("vnp_TransactionNo", "");
            if (txId.isBlank() || "0".equals(txId)) return rsp("99", "Missing transaction number");
            final String fTx = txId;
            Result r = safeApply(() -> confirm.applyGateway("VNPAY", fTx, o.code, amount, json(p), Enums.PaymentMethod.VNPAY));
            return switch (r) {
                case APPLIED -> rsp("00", "Confirm Success");
                case DUPLICATE, ALREADY_PAID -> rsp("02", "Order already confirmed");
                case AMOUNT_MISMATCH, UNDERPAID -> rsp("04", "Invalid amount");
                case NO_ORDER -> rsp("01", "Order not found");
                default -> rsp("99", "Unknow error");
            };
        } catch (Exception e) {
            log.error("VNPay IPN error", e);
            return rsp("99", "Unknow error");
        }
    }

    private static Map<String, String> rsp(String code, String msg) { return Map.of("RspCode", code, "Message", msg); }

    /** Browser return is presentation only; only a signed IPN settles the order. */
    @GetMapping("/vnpay/return")
    public ResponseEntity<Void> vnPayReturn(@RequestParam Map<String, String> p) {
        String code = p.getOrDefault("vnp_TxnRef", "");
        if (!vnPay.verify(p)) return redirectToOrderPage(code, "vnpay", "invalid");
        boolean ok = "00".equals(p.get("vnp_ResponseCode")) && "00".equals(p.get("vnp_TransactionStatus"));
        return redirectToOrderPage(code, "vnpay", ok ? "pending" : "failed");
    }

    // ------------------------------------------------------------------ MoMo

    /** IPN MoMo (POST JSON). Trả 204 khi đã nhận/xử lý. */
    @PostMapping("/momo/ipn")
    public ResponseEntity<Void> moMoIpn(@RequestBody Map<String, Object> p) {
        if (!moMo.verifyIpn(p)) {
            log.warn("MoMo IPN: sai chữ ký orderId={}", p.get("orderId"));
            return ResponseEntity.badRequest().build();
        }
        if ("0".equals(String.valueOf(p.get("resultCode")))) {
            String code = MoMoService.orderCodeOf(String.valueOf(p.get("orderId")));
            long amount = Long.parseLong(String.valueOf(p.get("amount")));
            String txId = String.valueOf(p.get("transId"));
            Result r = safeApply(() -> confirm.applyGateway("MOMO", txId, code, amount, json(p), Enums.PaymentMethod.MOMO));
            log.info("MoMo IPN order={} trans={} => {}", code, txId, r);
        }
        return ResponseEntity.noContent().build();
    }

    /** Return URL xác thực chữ ký hoặc đối chiếu mã giao dịch PENDING rồi truy vấn server-to-server /v2/gateway/api/query để chốt đơn. */
    @GetMapping("/momo/return")
    public ResponseEntity<Void> moMoReturn(@RequestParam Map<String, String> p) {
        String momoOrderId = p.getOrDefault("orderId", "");
        String code = MoMoService.orderCodeOf(momoOrderId);
        CustomerOrder o = confirm.find(code).orElse(null);
        boolean sigOk = moMo.verifyIpn(p);
        boolean matchesPending = o != null && !momoOrderId.isBlank() && ("MOMO-PENDING:" + momoOrderId).equals(o.transactionRef);
        if (!sigOk && !matchesPending) {
            return redirectToOrderPage(code, "momo", "invalid");
        }
        if (o == null) return redirectToOrderPage(code, "momo", "failed");
        if (o.paymentStatus == Enums.PaymentStatus.PAID) return redirectToOrderPage(o.code, "momo", "success");
        if (!"0".equals(p.get("resultCode"))) return redirectToOrderPage(o.code, "momo", "failed");

        try {
            var qr = moMo.queryTransaction(momoOrderId);
            if (qr.resultCode() == 0) {
                if (qr.amount() != PaymentConfirmationService.amountDue(o)) {
                    return redirectToOrderPage(o.code, "momo", "failed");
                }
                String txId = firstNonBlank(qr.transId(), p.get("transId"), momoOrderId);
                Result r = safeApply(() -> confirm.applyGateway("MOMO", txId, o.code, qr.amount(), qr.rawJson(), Enums.PaymentMethod.MOMO));
                boolean ok = r == Result.APPLIED || r == Result.ALREADY_PAID
                        || (r == Result.DUPLICATE && confirm.find(o.code).map(ord -> ord.paymentStatus == Enums.PaymentStatus.PAID).orElse(false));
                return redirectToOrderPage(o.code, "momo", ok ? "success" : "failed");
            }
            if (qr.resultCode() == 1000) {
                return redirectToOrderPage(o.code, "momo", "pending");
            }
            return redirectToOrderPage(o.code, "momo", "failed");
        } catch (Exception e) {
            log.warn("MoMo return query fallback to pending for {}: {}", o.code, e.getMessage());
            return redirectToOrderPage(o.code, "momo", "pending");
        }
    }

    // ------------------------------------------------------------------ Webhook ngân hàng (SePay / payOS / Casso)

    /** POST /api/payment/webhook/{sepay|payos|casso} */
    @PostMapping("/webhook/{provider}")
    public ResponseEntity<Map<String, Object>> bankWebhook(@PathVariable String provider, @RequestHeader HttpHeaders headers,
                                                           @RequestBody(required = false) String raw) {
        BankWebhookProvider p = providers.get(provider.toLowerCase(Locale.ROOT));
        if (p == null || !p.enabled()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("success", false, "message", "disabled"));
        if (raw == null || raw.isBlank()) return ResponseEntity.badRequest().body(Map.of("success", false, "message", "empty body"));
        if (!p.verify(lower(headers), raw)) {
            log.warn("Webhook {}: xác thực thất bại", p.name());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "unauthorized"));
        }
        List<Map<String, Object>> results = new ArrayList<>();
        try {
            for (BankTransfer t : p.parse(raw)) {
                String r;
                if (!t.incoming() || t.amount() <= 0) r = Result.IGNORED.name();
                else if (t.externalId() == null || t.externalId().isBlank()) r = "MISSING_ID";
                else if (!"PAYOS".equals(t.provider()) && !accountMatches(t.accountNumber())) r = "OTHER_ACCOUNT";
                else r = safeApply(() -> confirm.applyBankTransfer(t.provider(), t.externalId(), t.content(), t.amount(), raw)).name();
                results.add(Map.of("id", String.valueOf(t.externalId()), "result", r));
            }
        } catch (Exception e) {
            log.error("Webhook {} lỗi xử lý", p.name(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("success", false, "message", "error"));
        }
        // 200 + success:true để nhà cung cấp không gửi lại (kể cả khi bỏ qua giao dịch không khớp)
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true); body.put("error", 0); body.put("results", results);
        return ResponseEntity.ok(body);
    }

    private boolean accountMatches(String acc) {
        if (acc == null || acc.isBlank() || PaymentProps.isBlank(props.bankAccountNo)) return true;
        return acc.trim().equals(props.bankAccountNo.trim());
    }

    // ------------------------------------------------------------------ Chỉ dùng khi phát triển

    /**
     * Giả lập tiền vào (đi qua đúng logic đối soát). Mặc định TẮT; chỉ ADMIN, và chỉ khi PAYMENT_DEV_SIMULATE_ENABLED=true.
     */
    @PostMapping("/dev/simulate-transfer")
    public Map<String, Object> simulateTransfer(@RequestBody Map<String, Object> body) {
        if (!devSimulate) throw ApiException.notFound("Not found");
        User u = Current.user();
        if (u.role != Enums.Role.ADMIN && u.role != Enums.Role.STAFF) throw new ApiException(HttpStatus.FORBIDDEN, "Chỉ ADMIN và STAFF");
        String content = String.valueOf(body.getOrDefault("content", body.getOrDefault("orderCode", "")));
        long amount = Long.parseLong(String.valueOf(body.getOrDefault("amount", "0")));
        String id = "DEV-" + UUID.randomUUID();
        Result r = safeApply(() -> confirm.applyBankTransfer("DEV", id, content, amount, json(body)));
        return Map.of("result", r.name(), "transactionId", id);
    }

    private String json(Object o) { try { return json.writeValueAsString(o); } catch (Exception e) { return String.valueOf(o); } }
}
