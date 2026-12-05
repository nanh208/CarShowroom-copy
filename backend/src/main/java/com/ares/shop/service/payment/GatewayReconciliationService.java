package com.ares.shop.service.payment;

import com.ares.shop.model.CustomerOrder;
import com.ares.shop.model.Enums;
import com.ares.shop.repo.OrderRepo;
import com.ares.shop.service.MoMoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tự động đối soát server-to-server cho các đơn có giao dịch cổng thanh toán đang chờ (ZALOPAY-PENDING / MOMO-PENDING / ONEPAY-PENDING)
 * khi người dùng quay lại xem đơn hàng mà không đi qua return URL hoặc khi cổng thanh toán sandbox không gọi được IPN về localhost.
 */
@Service
public class GatewayReconciliationService {
    private static final Logger log = LoggerFactory.getLogger(GatewayReconciliationService.class);
    private static final Duration COOLDOWN = Duration.ofSeconds(3);

    private final ZaloPaySandboxService zaloPaySandbox;
    private final MoMoService moMo;
    private final OnePaySandboxService onePaySandbox;
    private final PaymentConfirmationService confirm;
    private final boolean enabled;
    private final Map<String, Instant> lastChecked = new ConcurrentHashMap<>();
    @Autowired(required = false) private OrderRepo orderRepo;

    public GatewayReconciliationService(ZaloPaySandboxService zaloPaySandbox,
                                        MoMoService moMo,
                                        OnePaySandboxService onePaySandbox,
                                        PaymentConfirmationService confirm,
                                        @Value("${app.payment.auto-reconcile.enabled:true}") boolean enabled) {
        this.zaloPaySandbox = zaloPaySandbox;
        this.moMo = moMo;
        this.onePaySandbox = onePaySandbox;
        this.confirm = confirm;
        this.enabled = enabled;
    }

    public CustomerOrder reconcileIfPending(CustomerOrder o) {
        if (!enabled || o == null || o.code == null
                || o.status == Enums.OrderStatus.CANCELLED
                || o.paymentStatus == Enums.PaymentStatus.PAID
                || o.transactionRef == null || o.transactionRef.isBlank()) {
            return o;
        }
        String ref = o.transactionRef.trim();
        if (!ref.startsWith("ZALOPAY-PENDING:") && !ref.startsWith("MOMO-PENDING:") && !ref.startsWith("ONEPAY-PENDING:")) {
            return o;
        }
        Instant now = Instant.now();
        Instant prev = lastChecked.get(o.code);
        if (prev != null && prev.plus(COOLDOWN).isAfter(now)) {
            return o;
        }
        if (lastChecked.size() >= 2000) lastChecked.clear();
        lastChecked.put(o.code, now);

        try {
            if (ref.startsWith("ZALOPAY-PENDING:") && zaloPaySandbox.enabled()) {
                String txRef = ref.substring("ZALOPAY-PENDING:".length()).trim();
                if (!txRef.isBlank()) {
                    var qr = zaloPaySandbox.queryOrder(txRef);
                    if (qr.returnCode() == 1 && qr.amount() == PaymentConfirmationService.amountDue(o)) {
                        String txId = firstNonBlank(qr.zpTransId(), txRef);
                        apply("ZALOPAY", txId, o.code, qr.amount(), qr.rawJson(), Enums.PaymentMethod.ZALOPAY);
                        return confirm.find(o.code).orElse(o);
                    }
                }
            } else if (ref.startsWith("MOMO-PENDING:") && moMo.ready()) {
                String txRef = ref.substring("MOMO-PENDING:".length()).trim();
                if (!txRef.isBlank()) {
                    var qr = moMo.queryTransaction(txRef);
                    if (qr.resultCode() == 0 && qr.amount() == PaymentConfirmationService.amountDue(o)) {
                        String txId = firstNonBlank(qr.transId(), txRef);
                        apply("MOMO", txId, o.code, qr.amount(), qr.rawJson(), Enums.PaymentMethod.MOMO);
                        return confirm.find(o.code).orElse(o);
                    }
                }
            } else if (ref.startsWith("ONEPAY-PENDING:") && onePaySandbox.enabled()) {
                String txRef = ref.substring("ONEPAY-PENDING:".length()).trim();
                if (!txRef.isBlank()) {
                    var qr = onePaySandbox.queryDr(txRef);
                    if (qr.paid() && qr.amount() == PaymentConfirmationService.amountDue(o)) {
                        String txId = firstNonBlank(qr.transactionNo(), txRef);
                        apply("ONEPAY", txId, o.code, qr.amount(), qr.rawBody(), Enums.PaymentMethod.ONEPAY);
                        return confirm.find(o.code).orElse(o);
                    }
                }
            }
        } catch (PaymentConfirmationService.DuplicateTransactionException dup) {
            return confirm.find(o.code).orElse(o);
        } catch (Exception e) {
            log.warn("Auto-reconcile skipped for {}: {}", o.code, e.getMessage());
        }
        return o;
    }

    @Scheduled(fixedDelay = 8_000)
    public void pollPendingGatewayOrders() {
        if (!enabled || orderRepo == null) return;
        try {
            List<CustomerOrder> pending = orderRepo.findPendingGatewayOrders(LocalDateTime.now().minusHours(24));
            int count = 0;
            for (CustomerOrder o : pending) {
                if (count >= 10) break;
                count++;
                try {
                    reconcileIfPending(o);
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            log.warn("Background gateway reconciliation skipped: {}", e.getMessage());
        }
    }

    public List<CustomerOrder> reconcileList(List<CustomerOrder> list) {
        if (!enabled || list == null || list.isEmpty()) return list;
        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
        int checked = 0;
        List<CustomerOrder> out = new ArrayList<>(list.size());
        for (CustomerOrder o : list) {
            if (checked < 5
                    && o != null
                    && o.status != Enums.OrderStatus.CANCELLED
                    && o.paymentStatus != Enums.PaymentStatus.PAID
                    && o.transactionRef != null
                    && (o.transactionRef.startsWith("ZALOPAY-PENDING:")
                        || o.transactionRef.startsWith("MOMO-PENDING:")
                        || o.transactionRef.startsWith("ONEPAY-PENDING:"))
                    && (o.createdAt == null || o.createdAt.isAfter(cutoff))) {
                checked++;
                out.add(reconcileIfPending(o));
            } else {
                out.add(o);
            }
        }
        return out;
    }

    private void apply(String provider, String externalId, String code, long amount, String raw, Enums.PaymentMethod method) {
        try {
            confirm.applyGateway(provider, externalId, code, amount, raw, method);
        } catch (PaymentConfirmationService.DuplicateTransactionException ignored) {
            // Concurrent confirmation already updated the order.
        }
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }
}
