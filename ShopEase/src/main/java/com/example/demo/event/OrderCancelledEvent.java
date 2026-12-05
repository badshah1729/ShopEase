package com.example.demo.event;

public record OrderCancelledEvent(
        Long orderId,
        String customerName,
        String customerEmail) { }
