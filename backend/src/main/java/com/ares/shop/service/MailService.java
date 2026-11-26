package com.ares.shop.service;
import com.ares.shop.model.*;
import com.ares.shop.repo.EmailLogRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final EmailLogRepo logs;
    private final ObjectProvider<JavaMailSender> sender;
    private final TransactionTemplate deliveryUpdate;
    @Value("${spring.mail.host:}") String host;
    @Value("${ares.mail.from:no-reply@ares.vn}") String from;
    @Value("${app.frontend-url:http://localhost:5173}") String frontend;
    @Value("${ares.mail.reminders-enabled:false}") boolean remindersEnabled;

    public MailService(EmailLogRepo logs, ObjectProvider<JavaMailSender> sender, PlatformTransactionManager transactions) {
        this.logs = logs;
        this.sender = sender;
        deliveryUpdate = new TransactionTemplate(transactions);
        deliveryUpdate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public boolean configured() {
        return host != null && !host.isBlank() && from != null && !from.isBlank() && sender.getIfAvailable() != null;
    }

    public EmailLog send(String to, String subject, String kind, String body) {
        if (to == null || to.isBlank()) return null;
        boolean reminder = "CART_REMINDER".equals(kind) || "REVIEW_REQUEST".equals(kind);
        boolean deliver = configured() && (!reminder || remindersEnabled);
        EmailLog entry = new EmailLog();
        entry.toAddr = to.trim();
        entry.subject = subject;
        entry.kind = kind;
        entry.body = body;
        entry.deliveryStatus = deliver ? "PENDING" : "OUTBOX";
        logs.save(entry);
        if (!deliver) return entry;

        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { sendToSmtp(entry); }
            });
        } else {
            sendToSmtp(entry);
        }
        return entry;
    }

    private void sendToSmtp(EmailLog entry) {
        try {
            var message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(entry.toAddr);
            message.setSubject(entry.subject);
            message.setText(entry.body);
            sender.getObject().send(message);
            entry.deliveryStatus = "SENT";
            entry.sentAt = LocalDateTime.now();
        } catch (Exception ex) {
            entry.deliveryStatus = "FAILED";
            log.warn("SMTP delivery failed for email {} ({})", entry.id, ex.getClass().getSimpleName());
        }
        try {
            deliveryUpdate.executeWithoutResult(status -> logs.save(entry));
        } catch (RuntimeException ex) {
            log.warn("Could not save delivery status for email {}", entry.id);
        }
    }

    public static String vnd(long v) { return String.format("%,d", v).replace(',', '.') + "đ"; }
    public EmailLog invoice(CustomerOrder o) {
        StringBuilder b = new StringBuilder();
        b.append("Xin chào ").append(o.buyerName).append(",\n\nCảm ơn bạn đã mua sắm tại ARES Toys. Hoá đơn đơn hàng ").append(o.code).append(":\n\n");
        for (OrderItem i : o.items) b.append("• ").append(i.productName).append(i.variantName == null ? "" : " – " + i.variantName)
                .append("  x").append(i.quantity).append("  ").append(vnd(i.unitPrice * i.quantity)).append('\n');
        b.append("\nTạm tính: ").append(vnd(o.subtotal));
        if (o.discount > 0) b.append("\nGiảm giá: -").append(vnd(o.discount));
        if (o.pointsDiscount > 0) b.append("\nĐiểm thưởng: -").append(vnd(o.pointsDiscount));
        b.append("\nPhí vận chuyển (").append("EXPRESS".equals(o.shippingMethod) ? "hoả tốc" : "tiêu chuẩn").append("): ").append(vnd(o.shippingFee));
        if (o.giftFee != null) b.append("\nGói quà: ").append(vnd(o.giftFee));
        if (o.creditUsed != null) b.append("\nThẻ quà / tín dụng: -").append(vnd(o.creditUsed));
        b.append("\nTỔNG CỘNG: ").append(vnd(o.total));
        if (o.etaFrom != null) b.append("\n\nDự kiến giao: ").append(o.etaFrom.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))).append(" – ").append(o.etaTo.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        b.append("\nGiao tới: ").append(o.shippingAddress).append("\nTheo dõi đơn: ").append(frontend.replaceFirst("/$", "")).append("/track/").append(o.code).append("\n\nARES Toys — Nhỏ tỉ lệ, lớn đam mê.");
        return send(o.email, "Hoá đơn đơn hàng " + o.code + " — ARES Toys", "INVOICE", b.toString());
    }
}
