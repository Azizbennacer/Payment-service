package com.playzone.paymentservice.provider;

import com.playzone.paymentservice.model.PaymentProvider;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Strategy contract implemented by each payment provider (Stripe, Flouci...).
 * Each provider creates a hosted checkout session and can verify its outcome
 * after the customer is redirected back.
 */
public interface CheckoutProvider {

    PaymentProvider provider();

    CheckoutCreation createCheckout(CheckoutCommand command);

    PaymentVerification verify(String sessionId);

    record CheckoutCommand(
        UUID reservationId,
        BigDecimal amount,
        String currency,
        String customerName,
        String customerEmail,
        String description,
        String successUrl,
        String cancelUrl
    ) {}

    record CheckoutCreation(String sessionId, String checkoutUrl) {}

    record PaymentVerification(
        com.playzone.paymentservice.model.PaymentStatus status,
        String providerReference
    ) {}
}
