package com.playzone.paymentservice.controller;

import com.playzone.paymentservice.dto.ChatbotRequest;
import com.playzone.paymentservice.dto.ChatbotResponse;
import com.playzone.paymentservice.service.ChatbotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chatbot")
public class ChatbotController {

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @PostMapping("/ask")
    @ResponseStatus(HttpStatus.OK)
    public ChatbotResponse ask(@Valid @RequestBody ChatbotRequest request) {
        return chatbotService.answer(request.question(), request.context());
    }
}
