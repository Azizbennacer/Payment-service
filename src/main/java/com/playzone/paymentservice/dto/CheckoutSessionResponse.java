package com.playzone.paymentservice.dto;

import com.playzone.paymentservice.model.PaymentProvider;
import com.playzone.paymentservice.model.PaymentStatus;
import java.util.UUID;

public record CheckoutSessionResponse(
    String sessionId,
    PaymentProvider provider,
    UUID reservationId,
    String checkoutUrl,
    PaymentStatus status
) {}
