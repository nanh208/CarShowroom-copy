package com.ares.shop.service;

import com.ares.shop.model.Auction;
import com.ares.shop.model.CustomerOrder;
import com.ares.shop.model.ReturnRequest;
import com.ares.shop.model.Ticket;
import com.ares.shop.model.User;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Sự kiện miền đơn hàng: phát từ service/controller, xử lý tách rời (email trạng thái…). */
@Component
public class OrderEvents {
    public record OrderPlaced(CustomerOrder order) {}
    public record OrderStatusChanged(CustomerOrder order, String from, String to) {}
    public record PaymentConfirmed(CustomerOrder order, String provider, String externalId) {}
    public record ReturnRequested(ReturnRequest request) {}
    public record ReturnUpdated(ReturnRequest request, String message) {}
    public record TicketCreated(Ticket ticket, String firstMessage) {}
    public record TicketReplied(Ticket ticket, String replyContent) {}
    public record AuctionOutbid(Auction auction, User outbidUser, long newAmount) {}
    public record AuctionWon(Auction auction, User winner, String orderCode, long amount) {}
    public record CustomerWatchAlert(User user, String title, String body, String link) {}
    private final MailService mail;
    public OrderEvents(MailService mail) { this.mail = mail; }

    @EventListener
    public void onStatus(OrderStatusChanged e) {
        var o = e.order();
        if (o == null || o.email == null || o.email.isBlank()) return;
        mail.orderProgress(o, e.to());
    }
}
