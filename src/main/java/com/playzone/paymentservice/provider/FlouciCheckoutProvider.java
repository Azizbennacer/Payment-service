package com.playzone.paymentservice.provider;

import com.playzone.paymentservice.model.PaymentProvider;
import com.playzone.paymentservice.model.PaymentStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Flouci (Tunisian gateway) integration based on the public developers API:
 * POST /generate_payment to create a hosted payment, GET /verify_payment/{id}
 * to verify it. Amounts are expressed in millimes (1 TND = 1000 millimes).
 */
@Component
public class FlouciCheckoutProvider implements CheckoutProvider {

    private final RestClient restClient;
    private final String appToken;
    private final String appSecret;
    private final int sessionTimeoutSecs;

    public FlouciCheckoutProvider(
        @Value("${app.payments.flouci.base-url:https://developers.flouci.com/api}") String baseUrl,
        @Value("${app.payments.flouci.app-token:}") String appToken,
        @Value("${app.payments.flouci.app-secret:}") String appSecret,
        @Value("${app.payments.flouci.session-timeout-secs:1200}") int sessionTimeoutSecs
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.appToken = appToken;
        this.appSecret = appSecret;
        this.sessionTimeoutSecs = sessionTimeoutSecs;
    }

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.FLOUCI;
    }

    @Override
    @SuppressWarnings("unchecked")
    public CheckoutCreation createCheckout(CheckoutCommand command) {
        ensureConfigured();

        String successUrl = appendQuery(command.successUrl(),
            "provider=flouci&reservationId=" + command.reservationId());
        String failUrl = appendQuery(command.cancelUrl(),
            "provider=flouci&reservationId=" + command.reservationId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app_token", appToken);
        body.put("app_secret", appSecret);
        body.put("amount", String.valueOf(toMillimes(command.amount())));
        body.put("accept_card", "true");
        body.put("session_timeout_secs", sessionTimeoutSecs);
        body.put("success_link", successUrl);
        body.put("fail_link", failUrl);
        body.put("developer_tracking_id", command.reservationId().toString());

        try {
            Map<String, Object> response = restClient.post()
                .uri("/generate_payment")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

            Map<String, Object> result = asMap(response == null ? null : response.get("result"));
            String link = result.get("link") == null ? null : result.get("link").toString();
            String paymentId = result.get("payment_id") == null ? null : result.get("payment_id").toString();

            if (!StringUtils.hasText(link) || !StringUtils.hasText(paymentId)) {
                throw new IllegalStateException("Réponse Flouci invalide lors de la création du paiement.");
            }
            return new CheckoutCreation(paymentId, link);
        } catch (RestClientException ex) {
            throw new IllegalStateException("Erreur Flouci lors de la création du paiement: " + ex.getMessage(), ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public PaymentVerification verify(String sessionId) {
        ensureConfigured();
        try {
            Map<String, Object> response = restClient.get()
                .uri("/verify_payment/{id}", sessionId)
                .header("apppublic", appToken)
                .header("appsecret", appSecret)
                .retrieve()
                .body(Map.class);

            Map<String, Object> result = asMap(response == null ? null : response.get("result"));
            String rawStatus = result.get("status") == null ? "" : result.get("status").toString();
            PaymentStatus status = "SUCCESS".equalsIgnoreCase(rawStatus) ? PaymentStatus.SUCCEEDED
                : "PENDING".equalsIgnoreCase(rawStatus) ? PaymentStatus.PENDING
                : PaymentStatus.FAILED;
            return new PaymentVerification(status, sessionId);
        } catch (RestClientException ex) {
            throw new IllegalStateException("Erreur Flouci lors de la vérification du paiement: " + ex.getMessage(), ex);
        }
    }

    private void ensureConfigured() {
        if (!StringUtils.hasText(appToken) || !StringUtils.hasText(appSecret)) {
            throw new IllegalStateException(
                "Flouci n'est pas configuré (app.payments.flouci.app-token / app-secret manquants).");
        }
    }

    private long toMillimes(BigDecimal amount) {
        return amount.movePointRight(3).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private String appendQuery(String url, String query) {
        return url.contains("?") ? url + "&" + query : url + "?" + query;
    }
}
