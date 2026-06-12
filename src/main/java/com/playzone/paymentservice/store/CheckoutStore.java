package com.playzone.paymentservice.store;

import com.playzone.paymentservice.model.PaymentProvider;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

/**
 * Lightweight in-memory mapping between a provider checkout session and the
 * reservation it pays for. Keeps the service stateless on the database side
 * while still allowing verification to return the original amount/reservation.
 */
@Component
public class CheckoutStore {

    public record CheckoutRecord(UUID reservationId, BigDecimal amount, PaymentProvider provider) {}

    private final ConcurrentMap<String, CheckoutRecord> store = new ConcurrentHashMap<>();

    public void save(String sessionId, CheckoutRecord record) {
        store.put(sessionId, record);
    }

    public Optional<CheckoutRecord> find(String sessionId) {
        return Optional.ofNullable(store.get(sessionId));
    }
}
