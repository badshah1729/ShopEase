package com.example.demo.service;

import com.example.demo.event.OrderCancelledEvent;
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
public class OrderCancellationEmailService {
    private static final Logger log = LoggerFactory.getLogger(OrderCancellationEmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public OrderCancellationEmailService(JavaMailSender mailSender,
                                         @Value("${spring.mail.username:}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendCancellationConfirmation(OrderCancelledEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (!fromAddress.isBlank()) message.setFrom(fromAddress);
        message.setTo(event.customerEmail());
        message.setSubject("ShopEase order cancelled #" + event.orderId());
        message.setText("Hello " + event.customerName() + ",\n\n"
                + "Your ShopEase order #" + event.orderId() + " has been cancelled.\n"
                + "The stock for items in this order has been restored.\n\n"
                + "Thank you.");

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Could not send cancellation confirmation for order {}.", event.orderId(), ex);
        }
    }
}
