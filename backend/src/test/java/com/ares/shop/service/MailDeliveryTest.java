package com.ares.shop.service;

import com.ares.shop.repo.EmailLogRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MailDeliveryTest {
    private final JavaMailSender sender = mock(JavaMailSender.class);
    private MailService mail;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        var logs = mock(EmailLogRepo.class);
        var senderProvider = (ObjectProvider<JavaMailSender>) mock(ObjectProvider.class);
        when(senderProvider.getIfAvailable()).thenReturn(sender);
        when(senderProvider.getObject()).thenReturn(sender);
        var transactions = mock(PlatformTransactionManager.class);
        when(transactions.getTransaction(any(TransactionDefinition.class))).thenReturn(new SimpleTransactionStatus());
        mail = new MailService(logs, senderProvider, transactions);
        mail.from = "shop@example.test";
        mail.host = "smtp.example.test";
    }

    @Test
    void waitsForTheOrderTransactionToCommitBeforeDelivering() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            var entry = mail.send("buyer@example.test", "Hóa đơn", "INVOICE", "Nội dung");
            assertEquals("PENDING", entry.deliveryStatus);
            verifyNoInteractions(sender);
            TransactionSynchronizationUtils.triggerAfterCommit();
            verify(sender).send(argThat((SimpleMailMessage message) ->
                    "buyer@example.test".equals(message.getTo()[0]) && "Nội dung".equals(message.getText())));
            assertEquals("SENT", entry.deliveryStatus);
            assertNotNull(entry.sentAt);
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void preservesMessageAndReportsDeliveryFailure() {
        doThrow(new MailSendException("unavailable")).when(sender).send(any(SimpleMailMessage.class));
        var entry = mail.send("buyer@example.test", "Hóa đơn", "INVOICE", "Nội dung");
        assertEquals("FAILED", entry.deliveryStatus);
        assertEquals("Nội dung", entry.body);
        assertNull(entry.sentAt);
    }

    @Test
    void blankHostOrDisabledReminderLeavesMailInOutbox() {
        assertEquals("OUTBOX", mail.send("buyer@example.test", "Giỏ hàng", "CART_REMINDER", "").deliveryStatus);
        mail.host = "";
        assertEquals("OUTBOX", mail.send("buyer@example.test", "Hóa đơn", "INVOICE", "").deliveryStatus);
        verifyNoInteractions(sender);
    }

    @Test
    void sendsOrderConfirmationPaymentAndProgressEmails() {
        var o = new com.ares.shop.model.CustomerOrder();
        o.code = "TS2611290001";
        o.buyerName = "Nguyen Van A";
        o.email = "buyer@example.test";
        o.subtotal = 360_000;
        o.total = 342_000;
        o.paidAmount = 342_000;
        o.paymentMethod = com.ares.shop.model.Enums.PaymentMethod.ZALOPAY;
        o.paymentStatus = com.ares.shop.model.Enums.PaymentStatus.PAID;
        o.shippingAddress = "Hai Phong";

        var inv = mail.invoice(o);
        assertEquals("SENT", inv.deliveryStatus);
        assertEquals("INVOICE", inv.kind);

        var pay = mail.paymentConfirmed(o, "ZALOPAY", "ZP-999");
        assertEquals("SENT", pay.deliveryStatus);
        assertEquals("PAYMENT_CONFIRMED", pay.kind);

        var prog = mail.orderProgress(o, "SHIPPING");
        assertEquals("SENT", prog.deliveryStatus);
        assertEquals("ORDER_STATUS", prog.kind);
        verify(sender, times(3)).send(any(SimpleMailMessage.class));
    }
}