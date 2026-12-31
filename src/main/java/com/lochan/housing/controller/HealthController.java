package com.lochan.housing.controller;

import com.lochan.housing.service.CountryCatalogService;
import com.lochan.housing.service.EscrowPaymentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final CountryCatalogService countryCatalogService;
    private final EscrowPaymentService escrowPaymentService;
    private final int autoApproveThreshold;

    public HealthController(
            CountryCatalogService countryCatalogService,
            EscrowPaymentService escrowPaymentService,
            @Value("${lochan.trust.ai-auto-approve-threshold:75}") int autoApproveThreshold
    ) {
        this.countryCatalogService = countryCatalogService;
        this.escrowPaymentService = escrowPaymentService;
        this.autoApproveThreshold = autoApproveThreshold;
    }

    @GetMapping
    public Map<String, Object> health() {
        return Map.of(
                "app", "Lochan's Housing App",
                "status", "UP",
                "paymentMode", escrowPaymentService.isLiveStripeConfigured() ? "STRIPE_LIVE" : "DEMO_SAFE",
                "countriesSupported", countryCatalogService.getAllCountries().size(),
                "aiAutoApproveThreshold", autoApproveThreshold
        );
    }
}
