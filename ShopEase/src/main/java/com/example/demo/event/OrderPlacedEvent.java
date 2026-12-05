package com.example.demo.event;

import com.example.demo.entity.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;

public record OrderPlacedEvent(
        Long orderId,
        String customerName,
        String customerEmail,
        BigDecimal total,
        PaymentMethod paymentMethod,
        List<OrderLine> lines) {

    public OrderPlacedEvent {
        lines = List.copyOf(lines);
    }

    public record OrderLine(String productName, int quantity, BigDecimal unitPrice) { }
}
