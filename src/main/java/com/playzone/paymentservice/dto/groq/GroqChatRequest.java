package com.playzone.paymentservice.dto.groq;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GroqChatRequest(
    String model,
    java.util.List<Message> messages,
    Double temperature
) {
    public record Message(String role, String content) {}
}
