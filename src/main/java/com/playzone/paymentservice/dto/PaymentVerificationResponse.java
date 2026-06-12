package com.playzone.paymentservice.dto;

import com.playzone.paymentservice.model.PaymentProvider;
import com.playzone.paymentservice.model.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentVerificationResponse(
    String sessionId,
    PaymentProvider provider,
    UUID reservationId,
    BigDecimal amount,
    String currency,
    PaymentStatus status,
    String providerReference,
    String message,
    Instant verifiedAt
) {}
