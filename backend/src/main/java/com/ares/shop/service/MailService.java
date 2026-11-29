package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.EmailLogRepo;
import jakarta.annotation.PreDestroy;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FULL_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EmailLogRepo logs;
    private final ObjectProvider<JavaMailSender> sender;
    private final TransactionTemplate deliveryUpdate;
    private final ExecutorService asyncExecutor;

    @Value("${spring.mail.host:}") String host;
    @Value("${ares.mail.from:no-reply@ares.vn}") String from;
    @Value("${app.frontend-url:http://localhost:5173}") String frontend;
    @Value("${ares.mail.reminders-enabled:false}") boolean remindersEnabled;

    public MailService(EmailLogRepo logs, ObjectProvider<JavaMailSender> sender, PlatformTransactionManager transactions) {
        this(logs, sender, transactions, false);
    }

    @Autowired
    public MailService(EmailLogRepo logs,
                       ObjectProvider<JavaMailSender> sender,
                       PlatformTransactionManager transactions,
                       @Value("${ares.mail.async:true}") boolean asyncEnabled) {
        this.logs = logs;
        this.sender = sender;
        this.deliveryUpdate = new TransactionTemplate(transactions);
        this.deliveryUpdate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.asyncExecutor = asyncEnabled ? Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "ares-mail");
            t.setDaemon(true);
            return t;
        }) : null;
    }

    @PreDestroy
    public void shutdown() {
        if (asyncExecutor != null) asyncExecutor.shutdown();
    }

    public boolean configured() {
        return host != null && !host.isBlank() && from != null && !from.isBlank() && sender.getIfAvailable() != null;
    }

    public String frontendBase() {
        return frontend == null ? "http://localhost:5173" : frontend.replaceFirst("/$", "");
    }

    public EmailLog send(String to, String subject, String kind, String body) {
        return dispatch(to, subject, kind, body, null, false);
    }

    public EmailLog sendRich(String to, String subject, String kind, String plainBody, String htmlBody) {
        return dispatch(to, subject, kind, plainBody, htmlBody, false);
    }

    public Map<String, Object> sendTest(String to) {
        String target = (to == null || to.isBlank()) ? from : to.trim();
        String plain = "Xin chào,\n\nĐây là email kiểm tra kết nối Gmail SMTP từ ARES Toys.\nHệ thống sẵn sàng gửi xác nhận nhận đơn, thanh toán và tiến độ đơn hàng tới Gmail.\n\nTrang chủ: " + frontendBase();
        String html = wrapHtml(
                "Kết nối Gmail SMTP thành công",
                "SMTP TEST",
                "#16a34a",
                "Hệ thống gửi email tự động của <b>ARES Toys</b> đã kết nối thành công.",
                row("Người gửi", esc(from)) + row("Người nhận", esc(target)) + row("Thời gian", esc(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")))),
                "Mở trang quản trị",
                frontendBase() + "/admin/emails"
        );
        EmailLog entry = dispatch(target, "Kiểm tra gửi Gmail thành công — ARES Toys", "SYSTEM_TEST", plain, html, true);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("smtpConfigured", configured());
        out.put("to", entry == null ? target : entry.toAddr);
        out.put("deliveryStatus", entry == null ? "SKIPPED" : entry.deliveryStatus);
        out.put("id", entry == null ? null : entry.id);
        return out;
    }

    private EmailLog dispatch(String to, String subject, String kind, String plainBody, String htmlBody, boolean syncNow) {
        if (to == null || to.isBlank()) return null;
        boolean reminder = "CART_REMINDER".equals(kind) || "REVIEW_REQUEST".equals(kind);
        boolean deliver = configured() && (!reminder || remindersEnabled);
        EmailLog entry = new EmailLog();
        entry.toAddr = to.trim();
        entry.subject = subject;
        entry.kind = kind;
        entry.body = plainBody;
        entry.deliveryStatus = deliver ? "PENDING" : "OUTBOX";
        logs.save(entry);
        if (!deliver) return entry;

        Runnable task = () -> {
            if (!syncNow && asyncExecutor != null) {
                asyncExecutor.execute(() -> sendToSmtp(entry, htmlBody));
            } else {
                sendToSmtp(entry, htmlBody);
            }
        };

        if (!syncNow && TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { task.run(); }
            });
        } else {
            task.run();
        }
        return entry;
    }

    private void sendToSmtp(EmailLog entry, String htmlBody) {
        try {
            JavaMailSender mailSender = sender.getObject();
            MimeMessage mime = htmlBody != null && !htmlBody.isBlank() ? mailSender.createMimeMessage() : null;
            if (mime != null) {
                MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
                helper.setFrom(from);
                helper.setTo(entry.toAddr);
                helper.setSubject(entry.subject);
                helper.setText(entry.body == null ? "" : entry.body, htmlBody);
                mailSender.send(mime);
            } else {
                var message = new SimpleMailMessage();
                message.setFrom(from);
                message.setTo(entry.toAddr);
                message.setSubject(entry.subject);
                message.setText(entry.body);
                mailSender.send(message);
            }
            entry.deliveryStatus = "SENT";
            entry.sentAt = LocalDateTime.now();
        } catch (Exception ex) {
            entry.deliveryStatus = "FAILED";
            log.warn("SMTP delivery failed for email {} ({}: {})", entry.id, ex.getClass().getSimpleName(), ex.getMessage());
        }
        try {
            deliveryUpdate.executeWithoutResult(status -> logs.save(entry));
        } catch (RuntimeException ex) {
            log.warn("Could not save delivery status for email {}", entry.id);
        }
    }

    public static String vnd(long v) { return String.format("%,d", v).replace(',', '.') + "đ"; }

    public EmailLog invoice(CustomerOrder o) {
        String base = frontendBase();
        StringBuilder b = new StringBuilder();
        b.append("Xin chào ").append(nz(o.buyerName, "quý khách")).append(",\n\n");
        b.append("ARES Toys đã tiếp nhận đơn hàng ").append(o.code).append(" của bạn.\n\n");
        for (OrderItem i : o.items) {
            b.append("• ").append(i.productName).append(i.variantName == null ? "" : " – " + i.variantName)
                    .append("  x").append(i.quantity).append("  ").append(vnd(i.unitPrice * i.quantity)).append('\n');
        }
        b.append("\nTạm tính: ").append(vnd(o.subtotal));
        if (o.discount > 0) b.append("\nGiảm giá: -").append(vnd(o.discount));
        if (o.pointsDiscount > 0) b.append("\nĐiểm thưởng: -").append(vnd(o.pointsDiscount));
        b.append("\nPhí vận chuyển (").append("EXPRESS".equals(o.shippingMethod) ? "hoả tốc" : "tiêu chuẩn").append("): ").append(vnd(o.shippingFee));
        if (o.giftFee != null && o.giftFee > 0) b.append("\nGói quà: ").append(vnd(o.giftFee));
        if (o.creditUsed != null && o.creditUsed > 0) b.append("\nThẻ quà / tín dụng: -").append(vnd(o.creditUsed));
        b.append("\nTỔNG CỘNG: ").append(vnd(o.total));
        b.append("\nPhương thức: ").append(payMethodLabel(o.paymentMethod));
        if (o.etaFrom != null && o.etaTo != null) {
            b.append("\nDự kiến giao: ").append(o.etaFrom.format(DATE_FMT)).append(" – ").append(o.etaTo.format(FULL_DATE_FMT));
        }
        b.append("\nGiao tới: ").append(nz(o.shippingAddress, ""));
        b.append("\nTheo dõi đơn: ").append(base).append("/track/").append(o.code);
        b.append("\n\nARES Toys — Nhỏ tỉ lệ, lớn đam mê.");

        StringBuilder itemsHtml = new StringBuilder();
        for (OrderItem i : o.items) {
            itemsHtml.append("<tr><td style=\"padding:8px 0;border-bottom:1px solid #ece7df\"><b>")
                    .append(esc(i.productName)).append("</b>")
                    .append(i.variantName == null ? "" : "<br><small style=\"color:#6b7280\">" + esc(i.variantName) + "</small>")
                    .append("</td><td style=\"padding:8px 0;border-bottom:1px solid #ece7df;text-align:center\">x").append(i.quantity)
                    .append("</td><td style=\"padding:8px 0;border-bottom:1px solid #ece7df;text-align:right;font-weight:600\">")
                    .append(esc(vnd(i.unitPrice * i.quantity))).append("</td></tr>");
        }
        String summaryRows = "<table style=\"width:100%;border-collapse:collapse;font-size:14px\">" + itemsHtml + "</table>"
                + "<div style=\"margin-top:12px\">"
                + row("Tạm tính", esc(vnd(o.subtotal)))
                + (o.discount > 0 ? row("Giảm giá", "-" + esc(vnd(o.discount))) : "")
                + row("Vận chuyển", o.shippingFee == 0 ? "Miễn phí" : esc(vnd(o.shippingFee)))
                + row("<b>Tổng thanh toán</b>", "<b style=\"color:#a41b25;font-size:16px\">" + esc(vnd(o.total)) + "</b>")
                + row("Thanh toán", esc(payMethodLabel(o.paymentMethod)))
                + row("Địa chỉ nhận", esc(nz(o.shippingAddress, "")))
                + "</div>";
        String html = wrapHtml(
                "Xác nhận nhận đơn " + esc(o.code),
                "ĐÃ TIẾP NHẬN ĐƠN",
                "#a41b25",
                "Xin chào <b>" + esc(nz(o.buyerName, "quý khách")) + "</b>, cảm ơn bạn đã đặt hàng tại <b>ARES Toys</b>.",
                summaryRows,
                "Theo dõi đơn hàng",
                base + "/orders/" + o.code
        );
        return sendRich(o.email, "Xác nhận đơn hàng " + o.code + " — ARES Toys", "INVOICE", b.toString(), html);
    }

    public EmailLog paymentConfirmed(CustomerOrder o, String provider, String txId) {
        if (o == null || o.email == null || o.email.isBlank()) return null;
        String base = frontendBase();
        String gwName = nz(provider, payMethodLabel(o.paymentMethod));
        String plain = "Xin chào " + nz(o.buyerName, "quý khách") + ",\n\n"
                + "ARES Toys đã nhận được thanh toán cho đơn hàng " + o.code + ".\n"
                + "• Cổng thanh toán: " + gwName + "\n"
                + "• Mã giao dịch: " + nz(txId, o.transactionRef) + "\n"
                + "• Số tiền đã thanh toán: " + vnd(o.paidAmount > 0 ? o.paidAmount : o.total) + "\n"
                + "• Trạng thái đơn: Đã xác nhận, đang chuẩn bị đóng gói\n"
                + "• Xem hoá đơn: " + base + "/orders/" + o.code + "/invoice\n"
                + "• Theo dõi đơn: " + base + "/orders/" + o.code + "\n\n"
                + "ARES Toys — Nhỏ tỉ lệ, lớn đam mê.";

        String rows = row("Mã đơn hàng", "<b>" + esc(o.code) + "</b>")
                + row("Cổng thanh toán", esc(gwName))
                + row("Mã giao dịch", "<code>" + esc(nz(txId, o.transactionRef)) + "</code>")
                + row("Số tiền đã thanh toán", "<b style=\"color:#16a34a\">" + esc(vnd(o.paidAmount > 0 ? o.paidAmount : o.total)) + "</b>")
                + row("Trạng thái hiện tại", "Đã thanh toán · Đã xác nhận");
        String html = wrapHtml(
                "Thanh toán thành công đơn " + esc(o.code),
                "ĐÃ THANH TOÁN",
                "#16a34a",
                "Xin chào <b>" + esc(nz(o.buyerName, "quý khách")) + "</b>, giao dịch thanh toán của bạn đã được đối soát thành công.",
                rows,
                "Xem hoá đơn điện tử",
                base + "/orders/" + o.code + "/invoice"
        );
        return sendRich(o.email, "Thanh toán thành công đơn " + o.code + " — ARES Toys", "PAYMENT_CONFIRMED", plain, html);
    }

    public EmailLog orderProgress(CustomerOrder o, String toStatus) {
        if (o == null || o.email == null || o.email.isBlank() || toStatus == null) return null;
        String base = frontendBase();
        String title;
        String badge;
        String color;
        String detail;
        switch (toStatus) {
            case "CONFIRMED" -> {
                title = "Đơn hàng đã được xác nhận";
                badge = "ĐÃ XÁC NHẬN";
                color = "#2563eb";
                detail = "Đơn " + o.code + " đã được xác nhận và đang được đóng gói tại kho ARES Toys.";
            }
            case "SHIPPING" -> {
                title = "Đơn hàng đang được giao";
                badge = "ĐANG GIAO HÀNG";
                color = "#d97706";
                detail = "Đơn " + o.code + " đã bàn giao cho đơn vị vận chuyển"
                        + (o.carrierName != null && !o.carrierName.isBlank() ? " (" + o.carrierName + ")" : "")
                        + (o.etaTo == null ? "." : ", dự kiến giao trước " + o.etaTo.format(FULL_DATE_FMT) + ".");
            }
            case "COMPLETED" -> {
                title = "Giao hàng thành công";
                badge = "HOÀN TẤT";
                color = "#16a34a";
                detail = "Đơn " + o.code + " đã giao thành công."
                        + (o.pointsEarned > 0 ? " Bạn vừa được cộng +" + o.pointsEarned + " điểm thưởng." : "")
                        + " Hãy đánh giá sản phẩm để nhận thêm ưu đãi nhé!";
            }
            case "CANCELLED" -> {
                title = "Đơn hàng đã được huỷ";
                badge = "ĐÃ HUỶ";
                color = "#dc2626";
                detail = "Đơn " + o.code + " đã huỷ" + (o.cancelReason == null || o.cancelReason.isBlank() ? "." : ": " + o.cancelReason + ".")
                        + (o.refundedAmount != null && o.refundedAmount > 0 ? " Số tiền " + vnd(o.refundedAmount) + " đã được ghi nhận hoàn trả." : "");
            }
            default -> {
                return null;
            }
        }
        String plain = "Xin chào " + nz(o.buyerName, "quý khách") + ",\n\n"
                + detail + "\n"
                + "• Tổng đơn: " + vnd(o.total) + "\n"
                + "• Trạng thái thanh toán: " + payStatusLabel(o.paymentStatus) + "\n"
                + "• Theo dõi chi tiết: " + base + "/orders/" + o.code + "\n\n"
                + "ARES Toys — Nhỏ tỉ lệ, lớn đam mê.";
        String rows = row("Mã đơn hàng", "<b>" + esc(o.code) + "</b>")
                + row("Tiến độ", "<b>" + esc(title) + "</b>")
                + row("Thanh toán", esc(payStatusLabel(o.paymentStatus)))
                + row("Tổng đơn", esc(vnd(o.total)))
                + (o.carrierName != null && !o.carrierName.isBlank() ? row("Đơn vị vận chuyển", esc(o.carrierName)) : "")
                + (o.etaTo != null && !"CANCELLED".equals(toStatus) ? row("Dự kiến giao", esc(o.etaTo.format(FULL_DATE_FMT))) : "");
        String html = wrapHtml(
                title + " — " + esc(o.code),
                badge,
                color,
                "Xin chào <b>" + esc(nz(o.buyerName, "quý khách")) + "</b>, " + esc(detail),
                rows,
                "Xem tiến độ đơn hàng",
                base + "/orders/" + o.code
        );
        return sendRich(o.email, "Cập nhật đơn " + o.code + ": " + title + " — ARES Toys", "ORDER_STATUS", plain, html);
    }

    private static String payMethodLabel(Enums.PaymentMethod m) {
        if (m == null) return "COD";
        return switch (m) {
            case COD -> "Thanh toán khi nhận hàng (COD)";
            case BANK_QR -> "Chuyển khoản VietQR";
            case MOMO -> "Ví MoMo";
            case VNPAY -> "VNPAY";
            case ZALOPAY -> "ZaloPay";
            case ONEPAY -> "OnePAY";
            case INSTALLMENT -> "Trả góp 0%";
        };
    }

    private static String payStatusLabel(Enums.PaymentStatus s) {
        if (s == null) return "Chưa thanh toán";
        return switch (s) {
            case UNPAID -> "Chưa thanh toán";
            case PAID -> "Đã thanh toán";
            case PARTIAL -> "Đang trả góp";
            case REFUNDED -> "Đã hoàn tiền";
        };
    }

    private static String row(String label, String valueHtml) {
        return "<div style=\"display:flex;justify-content:space-between;padding:6px 0;border-bottom:1px dashed #e5e7eb;font-size:14px\">"
                + "<span style=\"color:#6b7280\">" + label + "</span>"
                + "<span style=\"color:#111827;text-align:right\">" + valueHtml + "</span></div>";
    }

    private static String wrapHtml(String title, String badge, String badgeColor, String introHtml, String bodyHtml, String ctaLabel, String ctaUrl) {
        return "<!DOCTYPE html><html><body style=\"margin:0;padding:24px;background:#f7f4ef;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#111827\">"
                + "<div style=\"max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e6dfd5\">"
                + "<div style=\"background:#141417;color:#ffffff;padding:18px 24px;display:flex;justify-content:space-between;align-items:center\">"
                + "<strong style=\"font-size:18px;letter-spacing:1px\">ARES / TOYS</strong>"
                + "<span style=\"background:" + badgeColor + ";color:#fff;font-size:11px;font-weight:700;padding:4px 10px;border-radius:999px\">" + esc(badge) + "</span>"
                + "</div>"
                + "<div style=\"padding:24px\">"
                + "<h2 style=\"margin:0 0 10px;font-size:20px;color:#111827\">" + title + "</h2>"
                + "<p style=\"margin:0 0 18px;font-size:14px;line-height:1.6;color:#374151\">" + introHtml + "</p>"
                + bodyHtml
                + "<div style=\"margin-top:22px;text-align:center\">"
                + "<a href=\"" + esc(ctaUrl) + "\" style=\"display:inline-block;background:#a41b25;color:#ffffff;text-decoration:none;font-weight:700;font-size:14px;padding:11px 22px;border-radius:8px\">" + esc(ctaLabel) + "</a>"
                + "</div></div>"
                + "<div style=\"background:#f9fafb;padding:14px 24px;font-size:12px;color:#6b7280;border-top:1px solid #e5e7eb\">"
                + "ARES Toys · Chung cư Hoàng Huy Commerce, Lê Chân, Hải Phòng · Hotline 1900 6868"
                + "</div></div></body></html>";
    }

    private static String nz(String s, String fallback) { return s == null || s.isBlank() ? fallback : s; }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
