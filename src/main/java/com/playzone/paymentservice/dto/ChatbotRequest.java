package com.playzone.paymentservice.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatbotRequest(
    @NotBlank String question,
    String context
) {}
