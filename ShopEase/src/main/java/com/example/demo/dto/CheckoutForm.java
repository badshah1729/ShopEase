package com.example.demo.dto;

import com.example.demo.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public class CheckoutForm {
    @NotNull(message = "Choose a checkout option")
    private PaymentMethod paymentMethod;
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
}
