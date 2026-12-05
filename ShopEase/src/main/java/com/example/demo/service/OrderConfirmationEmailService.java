package com.example.demo.service;

import com.example.demo.event.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class OrderConfirmationEmailService {
    private static final Logger log = LoggerFactory.getLogger(OrderConfirmationEmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public OrderConfirmationEmailService(JavaMailSender mailSender,
                                        @Value("${spring.mail.username:}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendOrderConfirmation(OrderPlacedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (!fromAddress.isBlank()) message.setFrom(fromAddress);
        message.setTo(event.customerEmail());
        message.setSubject("ShopEase order confirmation #" + event.orderId());

        StringBuilder body = new StringBuilder()
                .append("Hello ").append(event.customerName()).append(",\n\n")
                .append("Your ShopEase order #").append(event.orderId()).append(" has been placed.\n\n")
                .append("Items:\n");
        for (OrderPlacedEvent.OrderLine line : event.lines()) {
            body.append("- ").append(line.productName()).append(" × ").append(line.quantity())
                    .append(" @ ₹").append(line.unitPrice()).append(" each\n");
        }
        body.append("\nTotal: ₹").append(event.total())
                .append("\nPayment method: ").append(event.paymentMethod() == com.example.demo.entity.PaymentMethod.COD
                        ? "Cash on Delivery" : "Test checkout")
                .append("\n\nThank you for shopping with ShopEase.");
        message.setText(body.toString());

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            // A mail delivery problem must not undo or misreport an already-committed order.
            log.error("Could not send order confirmation for order {}.", event.orderId(), ex);
        }
    }
}
