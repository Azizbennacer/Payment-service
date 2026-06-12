package com.playzone.paymentservice.dto;

import com.playzone.paymentservice.model.PaymentProvider;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateCheckoutRequest(
    @NotNull UUID reservationId,
    @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
    @NotNull PaymentProvider provider,
    @NotBlank String customerName,
    String customerEmail,
    String description
) {}
