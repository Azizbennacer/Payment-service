package com.playzone.paymentservice.provider;

import com.playzone.paymentservice.model.PaymentProvider;
import com.playzone.paymentservice.model.PaymentStatus;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class StripeCheckoutProvider implements CheckoutProvider {

    // Devises sans décimale (montant = unité entière) chez Stripe.
    private static final Set<String> ZERO_DECIMAL = Set.of(
        "bif", "clp", "djf", "gnf", "jpy", "kmf", "krw", "mga",
        "pyg", "rwf", "ugx", "vnd", "vuv", "xaf", "xof", "xpf");

    // Devises à 3 décimales: montant en millimes, arrondi à un multiple de 10.
    private static final Set<String> THREE_DECIMAL = Set.of("bhd", "jod", "kwd", "omr", "tnd");

    private final String secretKey;
    private final String currency;
    private final String displayCurrency;
    private final BigDecimal tndToStripeRate;

    public StripeCheckoutProvider(
        @Value("${app.payments.stripe.secret-key:}") String secretKey,
        @Value("${app.payments.stripe.currency:eur}") String currency,
        @Value("${app.payments.currency:TND}") String displayCurrency,
        @Value("${app.payments.stripe.fx.tnd-to-stripe-rate:0.30}") BigDecimal tndToStripeRate
    ) {
        this.secretKey = secretKey;
        this.currency = currency.toLowerCase();
        this.displayCurrency = displayCurrency.toUpperCase();
        this.tndToStripeRate = tndToStripeRate;
    }

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.STRIPE;
    }

    @Override
    public CheckoutCreation createCheckout(CheckoutCommand command) {
        RequestOptions options = requestOptions();
        BigDecimal billedAmount = toStripeBilledAmount(command.amount());

        String successUrl = appendQuery(command.successUrl(),
            "provider=stripe&reservationId=" + command.reservationId() + "&sessionId={CHECKOUT_SESSION_ID}");
        String cancelUrl = appendQuery(command.cancelUrl(),
            "provider=stripe&reservationId=" + command.reservationId());

        SessionCreateParams.Builder params = SessionCreateParams.builder()
            .setMode(SessionCreateParams.Mode.PAYMENT)
            .setSuccessUrl(successUrl)
            .setCancelUrl(cancelUrl)
            .addLineItem(
                SessionCreateParams.LineItem.builder()
                    .setQuantity(1L)
                    .setPriceData(
                        SessionCreateParams.LineItem.PriceData.builder()
                            .setCurrency(currency)
                            .setUnitAmount(toMinorUnits(billedAmount))
                            .setProductData(
                                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                    .setName(productName(command, billedAmount))
                                    .build())
                            .build())
                    .build());

        if (StringUtils.hasText(command.customerEmail())) {
            params.setCustomerEmail(command.customerEmail());
        }

        try {
            Session session = Session.create(params.build(), options);
            return new CheckoutCreation(session.getId(), session.getUrl());
        } catch (StripeException ex) {
            throw new IllegalStateException("Erreur Stripe lors de la création du paiement: " + ex.getMessage(), ex);
        }
    }

    @Override
    public PaymentVerification verify(String sessionId) {
        try {
            Session session = Session.retrieve(sessionId, requestOptions());
            boolean paid = "paid".equalsIgnoreCase(session.getPaymentStatus());
            PaymentStatus status = paid ? PaymentStatus.SUCCEEDED
                : "unpaid".equalsIgnoreCase(session.getPaymentStatus()) ? PaymentStatus.PENDING
                : PaymentStatus.FAILED;
            return new PaymentVerification(status, session.getPaymentIntent());
        } catch (StripeException ex) {
            throw new IllegalStateException("Erreur Stripe lors de la vérification du paiement: " + ex.getMessage(), ex);
        }
    }

    private RequestOptions requestOptions() {
        if (!StringUtils.hasText(secretKey)) {
            throw new IllegalStateException("Stripe n'est pas configuré (app.payments.stripe.secret-key manquant).");
        }
        return RequestOptions.builder().setApiKey(secretKey).build();
    }

    private long toMinorUnits(BigDecimal amount) {
        if (ZERO_DECIMAL.contains(currency)) {
            return amount.setScale(0, RoundingMode.HALF_UP).longValueExact();
        }
        if (THREE_DECIMAL.contains(currency)) {
            // Millimes, mais Stripe impose un multiple de 10 pour ces devises.
            long millimes = amount.movePointRight(3).setScale(0, RoundingMode.HALF_UP).longValueExact();
            return Math.round(millimes / 10.0) * 10L;
        }
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    private BigDecimal toStripeBilledAmount(BigDecimal amountTnd) {
        if (!"tnd".equalsIgnoreCase(displayCurrency)) {
            return amountTnd;
        }
        return amountTnd.multiply(tndToStripeRate).setScale(2, RoundingMode.HALF_UP);
    }

    private String productName(CheckoutCommand command, BigDecimal billedAmount) {
        String base = StringUtils.hasText(command.description())
            ? command.description()
            : "Avance réservation PlayZone";
        if ("tnd".equalsIgnoreCase(displayCurrency)) {
            return base + " — " + command.amount().toPlainString() + " TND (~"
                + billedAmount.toPlainString() + " " + currency.toUpperCase() + ")";
        }
        return base + " — " + billedAmount.toPlainString() + " " + currency.toUpperCase();
    }

    private String appendQuery(String url, String query) {
        return url.contains("?") ? url + "&" + query : url + "?" + query;
    }
}
