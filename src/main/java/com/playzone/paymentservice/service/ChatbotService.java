package com.playzone.paymentservice.service;

import com.playzone.paymentservice.dto.ChatbotResponse;
import com.playzone.paymentservice.dto.groq.GroqChatRequest;
import com.playzone.paymentservice.dto.groq.GroqChatResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class ChatbotService {

    private final RestTemplate restTemplate;
    private final String groqApiKey;
    private final String groqApiUrl;
    private final String groqModel;

    public ChatbotService(
        RestTemplate restTemplate,
        @Value("${app.chatbot.groq.api-key:}") String groqApiKey,
        @Value("${app.chatbot.groq.api-url:https://api.groq.com/openai/v1/chat/completions}") String groqApiUrl,
        @Value("${app.chatbot.groq.model:llama-3.1-8b-instant}") String groqModel
    ) {
        this.restTemplate = restTemplate;
        this.groqApiKey = groqApiKey;
        this.groqApiUrl = groqApiUrl;
        this.groqModel = groqModel;
    }

    public ChatbotResponse answer(String question, String context) {
        if (!hasValidApiKey()) {
            return new ChatbotResponse(
                "Clé API Groq non configurée. Veuillez la saisir en tant que variable d'environnement APP_CHATBOT_GROQ_API_KEY.",
                "error"
            );
        }

        try {
            // Construire le message avec contexte si fourni
            String systemMessage = context != null && !context.isBlank()
                ? "Tu es un assistant utile pour une plateforme de réservation de terrains de sport. Context: " + context
                : "Tu es un assistant utile pour une plateforme de réservation de terrains de sport (Padel, Tennis, Foot, Basket).";

            var messages = List.of(
                new GroqChatRequest.Message("system", systemMessage),
                new GroqChatRequest.Message("user", question)
            );

            var payload = new GroqChatRequest(groqModel, messages, 0.3);

            var headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + groqApiKey);
            headers.set("Content-Type", "application/json");
            var entity = new HttpEntity<>(payload, headers);

            var response = restTemplate.postForObject(
                groqApiUrl,
                entity,
                GroqChatResponse.class
            );

            if (response != null && !response.choices().isEmpty()) {
                String answer = response.choices().get(0).message().content().trim();
                return new ChatbotResponse(answer, "success");
            }

            return new ChatbotResponse("Pas de réponse reçue de Groq.", "error");

        } catch (RestClientException ex) {
            return new ChatbotResponse(
                "Erreur lors de la communication avec Groq: " + ex.getMessage(),
                "error"
            );
        }
    }

    private boolean hasValidApiKey() {
        return groqApiKey != null && !groqApiKey.isBlank() && !groqApiKey.equals("${app.chatbot.groq.api-key:}");
    }
}
