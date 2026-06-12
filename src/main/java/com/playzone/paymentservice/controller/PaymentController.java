package com.playzone.paymentservice.controller;

import com.playzone.paymentservice.dto.CheckoutSessionResponse;
import com.playzone.paymentservice.dto.CreateCheckoutRequest;
import com.playzone.paymentservice.dto.PaymentVerificationResponse;
import com.playzone.paymentservice.model.PaymentProvider;
import com.playzone.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutSessionResponse createCheckout(@Valid @RequestBody CreateCheckoutRequest request) {
        return paymentService.createCheckout(request);
    }

    @GetMapping("/verify")
    public PaymentVerificationResponse verify(
        @RequestParam PaymentProvider provider,
        @RequestParam String sessionId
    ) {
        return paymentService.verify(provider, sessionId);
    }
}
