package com.playzone.paymentservice.service;

import com.playzone.paymentservice.dto.CheckoutSessionResponse;
import com.playzone.paymentservice.dto.CreateCheckoutRequest;
import com.playzone.paymentservice.dto.PaymentVerificationResponse;
import com.playzone.paymentservice.model.PaymentProvider;
import com.playzone.paymentservice.model.PaymentStatus;
import com.playzone.paymentservice.provider.CheckoutProvider;
import com.playzone.paymentservice.store.CheckoutStore;
import com.playzone.paymentservice.store.CheckoutStore.CheckoutRecord;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final Map<PaymentProvider, CheckoutProvider> providers = new EnumMap<>(PaymentProvider.class);
    private final CheckoutStore checkoutStore;
    private final String currency;
    private final String successUrl;
    private final String cancelUrl;

    public PaymentService(
        List<CheckoutProvider> providerBeans,
        CheckoutStore checkoutStore,
        @Value("${app.payments.currency:TND}") String currency,
        @Value("${app.payments.success-url:http://localhost:4200/payment/callback}") String successUrl,
        @Value("${app.payments.cancel-url:http://localhost:4200/payment/cancel}") String cancelUrl
    ) {
        providerBeans.forEach(provider -> providers.put(provider.provider(), provider));
        this.checkoutStore = checkoutStore;
        this.currency = currency;
        this.successUrl = successUrl;
        this.cancelUrl = cancelUrl;
    }

    public CheckoutSessionResponse createCheckout(CreateCheckoutRequest request) {
        CheckoutProvider provider = resolve(request.provider());

        CheckoutProvider.CheckoutCommand command = new CheckoutProvider.CheckoutCommand(
            request.reservationId(),
            request.amount(),
            currency,
            request.customerName(),
            request.customerEmail(),
            request.description(),
            successUrl,
            cancelUrl
        );

        CheckoutProvider.CheckoutCreation created = provider.createCheckout(command);
        checkoutStore.save(
            created.sessionId(),
            new CheckoutRecord(request.reservationId(), request.amount(), request.provider()));

        return new CheckoutSessionResponse(
            created.sessionId(),
            request.provider(),
            request.reservationId(),
            created.checkoutUrl(),
            PaymentStatus.PENDING
        );
    }

    public PaymentVerificationResponse verify(PaymentProvider providerName, String sessionId) {
        CheckoutProvider provider = resolve(providerName);
        CheckoutProvider.PaymentVerification verification = provider.verify(sessionId);

        CheckoutRecord record = checkoutStore.find(sessionId).orElse(null);

        return new PaymentVerificationResponse(
            sessionId,
            providerName,
            record == null ? null : record.reservationId(),
            record == null ? null : record.amount(),
            currency,
            verification.status(),
            verification.providerReference(),
            messageFor(verification.status()),
            Instant.now()
        );
    }

    private CheckoutProvider resolve(PaymentProvider providerName) {
        CheckoutProvider provider = providers.get(providerName);
        if (provider == null) {
            throw new IllegalArgumentException("Fournisseur de paiement non supporté: " + providerName);
        }
        return provider;
    }

    private String messageFor(PaymentStatus status) {
        return switch (status) {
            case SUCCEEDED -> "Paiement accepté.";
            case PENDING -> "Paiement en attente de confirmation.";
            case FAILED -> "Paiement refusé ou annulé.";
        };
    }
}
