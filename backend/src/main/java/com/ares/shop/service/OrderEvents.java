package com.ares.shop.service;

import com.ares.shop.model.CustomerOrder;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Sự kiện miền đơn hàng: phát từ service/controller, xử lý tách rời (email trạng thái…). */
@Component
public class OrderEvents {
    public record OrderPlaced(CustomerOrder order) {}
    public record OrderStatusChanged(CustomerOrder order, String from, String to) {}
    public record PaymentConfirmed(CustomerOrder order, String provider, String externalId) {}
    private final MailService mail;
    public OrderEvents(MailService mail) { this.mail = mail; }

    @EventListener
    public void onStatus(OrderStatusChanged e) {
        var o = e.order();
        if (o == null || o.email == null || o.email.isBlank()) return;
        mail.orderProgress(o, e.to());
    }
}
