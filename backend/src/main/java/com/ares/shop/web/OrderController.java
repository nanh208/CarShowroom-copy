package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.NotifyService;
import com.ares.shop.service.OrderService;
import com.ares.shop.service.payment.GatewayReconciliationService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController @RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service; private final OrderRepo orders; private final ReturnRepo returns; private final NotifyService notify;
    private final com.ares.shop.service.payment.PaymentProps paymentProps;
    private final GatewayReconciliationService reconciler;
    @org.springframework.beans.factory.annotation.Autowired(required = false) private org.springframework.context.ApplicationEventPublisher events;
    @org.springframework.beans.factory.annotation.Autowired(required = false) private com.ares.shop.service.payment.ZaloPaySandboxService zaloPaySandbox;
    @org.springframework.beans.factory.annotation.Autowired(required = false) private com.ares.shop.service.payment.OnePaySandboxService onePaySandbox;

    public OrderController(OrderService service, OrderRepo orders, ReturnRepo returns, NotifyService notify,
                           com.ares.shop.service.payment.PaymentProps paymentProps,
                           GatewayReconciliationService reconciler) {
        this.service = service; this.orders = orders; this.returns = returns; this.notify = notify; this.paymentProps = paymentProps;
        this.reconciler = reconciler;
    }

    @PostMapping
    public CustomerOrder place(@RequestBody OrderService.CheckoutReq r) { return service.place(Current.user(), r); }

    @GetMapping("/{code}")
    public Map<String, Object> get(@PathVariable String code) {
        CustomerOrder o = reconciler.reconcileIfPending(own(code));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("order", o); m.put("returns", returns.findByOrderCode(o.code));
        m.put("bank", paymentProps.bankInfo(o.code, com.ares.shop.service.payment.PaymentConfirmationService.amountDue(o)));
        return m;
    }

    /**
     * Trước đây: khách tự bấm "đã thanh toán". Nay bị vô hiệu hoá — đơn chỉ chuyển PAID khi webhook ngân hàng
     * (SePay/payOS/Casso) hoặc IPN MoMo/VNPay có chữ ký hợp lệ báo tiền đã vào. Nhân viên vẫn có thể xác nhận thủ công
     * trong trang quản trị (AdminController.markPaid).
     */
    @PostMapping("/{code}/pay")
    public CustomerOrder pay(@PathVariable String code) {
        own(code);
        throw new ApiException(org.springframework.http.HttpStatus.GONE,
                "Đơn hàng sẽ tự động được xác nhận khi hệ thống nhận được tiền. Vui lòng hoàn tất thanh toán qua ngân hàng / MoMo / VNPay.");
    }

    @PostMapping("/{code}/cancel")
    public CustomerOrder cancel(@PathVariable String code, @RequestBody(required = false) Map<String, String> body) {
        CustomerOrder o = own(code);
        String from = o.status == null ? "PENDING" : o.status.name();
        CustomerOrder cancelled = service.cancel(o, body == null ? null : body.get("reason"));
        if (events != null) events.publishEvent(new com.ares.shop.service.OrderEvents.OrderStatusChanged(cancelled, from, "CANCELLED"));
        return cancelled;
    }

    /** Cho phép chủ đơn đổi phương thức thanh toán khi đơn chưa phát sinh giao dịch trả tiền. */
    @PostMapping("/{code}/payment-method")
    public CustomerOrder switchPaymentMethod(@PathVariable String code, @RequestBody(required = false) Map<String, String> body) {
        CustomerOrder o = own(code);
        if (o.paymentStatus == Enums.PaymentStatus.PAID || o.paidAmount > 0) {
            throw ApiException.bad("Đơn hàng đã phát sinh thanh toán, không thể đổi phương thức");
        }
        if (o.status != Enums.OrderStatus.PENDING && o.status != Enums.OrderStatus.CONFIRMED) {
            throw ApiException.bad("Chỉ đổi được phương thức thanh toán khi đơn đang chờ xác nhận hoặc đã xác nhận");
        }
        if (o.paymentMethod == Enums.PaymentMethod.INSTALLMENT) {
            throw ApiException.bad("Đơn trả góp không hỗ trợ đổi trực tiếp phương thức thanh toán");
        }
        String raw = body == null ? null : body.get("paymentMethod");
        if (raw == null || raw.isBlank()) throw ApiException.bad("Vui lòng chọn phương thức thanh toán");
        final Enums.PaymentMethod next;
        try {
            next = Enums.PaymentMethod.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw ApiException.bad("Phương thức thanh toán không hợp lệ");
        }
        if (next == Enums.PaymentMethod.INSTALLMENT) {
            throw ApiException.bad("Không thể chuyển sang trả góp từ đơn hàng đã tạo");
        }
        if (next == Enums.PaymentMethod.BANK_QR && !paymentProps.bankConfigured()) {
            throw ApiException.bad("Chuyển khoản VietQR chưa sẵn sàng");
        }
        if (next == Enums.PaymentMethod.MOMO && !paymentProps.momoReady()) {
            throw ApiException.bad("Cổng MoMo chưa sẵn sàng");
        }
        if (next == Enums.PaymentMethod.VNPAY && !paymentProps.vnpayReady()) {
            throw ApiException.bad("Cổng VNPay chưa sẵn sàng");
        }
        if (next == Enums.PaymentMethod.ZALOPAY && zaloPaySandbox != null && !zaloPaySandbox.enabled()) {
            throw ApiException.bad("Cổng ZaloPay Sandbox chưa được bật");
        }
        if (next == Enums.PaymentMethod.ONEPAY && onePaySandbox != null && !onePaySandbox.enabled()) {
            throw ApiException.bad("Cổng OnePAY Sandbox chưa được bật");
        }
        boolean wasUnpaidGateway = o.paymentStatus != Enums.PaymentStatus.PAID && (
                o.paymentMethod == Enums.PaymentMethod.ZALOPAY
                        || o.paymentMethod == Enums.PaymentMethod.ONEPAY
                        || o.paymentMethod == Enums.PaymentMethod.VNPAY
                        || o.paymentMethod == Enums.PaymentMethod.MOMO
        );
        o.paymentMethod = next;
        if (o.transactionRef != null && o.transactionRef.contains("-PENDING:")) {
            o.transactionRef = null;
        }
        CustomerOrder saved = orders.save(o);
        if (wasUnpaidGateway && (next == Enums.PaymentMethod.COD || next == Enums.PaymentMethod.BANK_QR) && events != null) {
            events.publishEvent(new com.ares.shop.service.OrderEvents.OrderPlaced(saved));
        }
        return saved;
    }

    public record ReturnReq(String kind, String reason, List<String> images) {}

    /** Yêu cầu đổi trả / hoàn tiền: trong 7 ngày sau khi nhận hàng. */
    @PostMapping("/{code}/returns")
    public ReturnRequest requestReturn(@PathVariable String code, @RequestBody ReturnReq r) {
        CustomerOrder o = own(code);
        if (o.status != Enums.OrderStatus.COMPLETED) throw ApiException.bad("Chỉ gửi yêu cầu đổi trả cho đơn đã nhận hàng");
        var done = o.timeline.get("COMPLETED");
        if (done != null && done.plusDays(7).isBefore(java.time.LocalDateTime.now())) throw ApiException.bad("Đã quá 7 ngày kể từ khi nhận hàng");
        if (returns.findByOrderCode(o.code).stream().anyMatch(x -> x.status == Enums.ReturnStatus.PENDING || x.status == Enums.ReturnStatus.APPROVED))
            throw ApiException.bad("Đơn hàng đã có yêu cầu đang xử lý");
        if (r.reason() == null || r.reason().trim().length() < 10) throw ApiException.bad("Vui lòng mô tả lý do (tối thiểu 10 ký tự)");
        ReturnRequest x = new ReturnRequest(); x.order = o; x.orderCode = o.code; x.user = o.user; x.customerName = o.buyerName;
        x.kind = "REFUND".equals(r.kind()) ? "REFUND" : "RETURN"; x.reason = r.reason().trim(); x.refundAmount = o.paidAmount;
        if (r.images() != null) x.images = new ArrayList<>(r.images());
        notify.send(o.user, "ORDER", "Đã nhận yêu cầu đổi trả", "Yêu cầu cho đơn " + o.code + " đang được xem xét trong 24h.", "/orders/" + o.code);
        ReturnRequest saved = returns.save(x);
        if (events != null) events.publishEvent(new com.ares.shop.service.OrderEvents.ReturnRequested(saved));
        return saved;
    }

    private CustomerOrder own(String code) {
        User u = Current.user();
        return orders.findByCode(code).filter(o -> u.role != Enums.Role.USER || (o.user != null && o.user.id.equals(u.id)))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng"));
    }
}
