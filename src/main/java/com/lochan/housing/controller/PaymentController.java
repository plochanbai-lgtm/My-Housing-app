package com.lochan.housing.controller;

import com.lochan.housing.model.EscrowPayment;
import com.lochan.housing.model.PromoCode;
import com.lochan.housing.repository.EscrowPaymentRepository;
import com.lochan.housing.repository.PromoCodeRepository;
import com.lochan.housing.service.EscrowPaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {

    private final EscrowPaymentService escrowPaymentService;
    private final EscrowPaymentRepository paymentRepository;
    private final PromoCodeRepository promoCodeRepository;

    public PaymentController(
            EscrowPaymentService escrowPaymentService,
            EscrowPaymentRepository paymentRepository,
            PromoCodeRepository promoCodeRepository
    ) {
        this.escrowPaymentService = escrowPaymentService;
        this.paymentRepository = paymentRepository;
        this.promoCodeRepository = promoCodeRepository;
    }

    @GetMapping
    public List<EscrowPayment> listPayments(@RequestParam(required = false) String buyerName) {
        if (buyerName != null && !buyerName.isBlank()) {
            return paymentRepository.findByBuyerNameIgnoreCaseOrderByCreatedAtDesc(buyerName);
        }
        return paymentRepository.findAll();
    }

    /**
     * Opens Stripe's real encrypted card-entry page (hosted Checkout Session)
     * with capture_method=manual so money is held in escrow first.
     */
    @PostMapping("/create-checkout-session")
    public Map<String, Object> createCheckoutSession(@RequestBody Map<String, Object> body) {
        Long listingId = body.get("listingId") != null ? Long.valueOf(body.get("listingId").toString()) : null;
        String buyerName = (String) body.getOrDefault("buyerName", "Guest Buyer");
        String ownerName = (String) body.getOrDefault("ownerName", "Verified Owner");
        String countryCode = (String) body.getOrDefault("countryCode", "US");
        String currency = (String) body.getOrDefault("currency", "USD");
        BigDecimal amount = body.get("amount") != null ? new BigDecimal(body.get("amount").toString()) : BigDecimal.TEN;
        String feeType = (String) body.getOrDefault("feeType", "CHAT_FEE");
        String baseUrl = (String) body.getOrDefault("baseUrl", "http://localhost:8080");

        return escrowPaymentService.createStripeCheckoutSession(
                listingId, buyerName, ownerName, countryCode, currency, amount, feeType, baseUrl
        );
    }

    @PostMapping("/escrow-hold")
    public EscrowPayment createEscrowHold(@RequestBody EscrowPayment payment) {
        return escrowPaymentService.createEscrowHold(payment);
    }

    @PostMapping("/{id}/confirm-real")
    public EscrowPayment confirmReal(@PathVariable Long id) {
        return escrowPaymentService.confirmRealAndRelease(id);
    }

    @PostMapping("/{id}/refund-fake")
    public EscrowPayment refundFake(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : "Confirmed fake listing";
        return escrowPaymentService.refundForFakeListing(id, reason);
    }

    @PostMapping("/cash")
    public EscrowPayment recordCash(@RequestBody EscrowPayment payment) {
        return escrowPaymentService.recordCashPayment(payment);
    }

    @PostMapping("/{id}/owner-cash-complete")
    public EscrowPayment completeCash(@PathVariable Long id) {
        return escrowPaymentService.markOwnerCashComplete(id);
    }

    @GetMapping("/promo/validate")
    public ResponseEntity<?> validatePromo(@RequestParam String code) {
        return promoCodeRepository.findById(code.trim().toUpperCase())
                .filter(PromoCode::isActive)
                .map(p -> ResponseEntity.ok(Map.of(
                        "valid", true,
                        "code", p.getCode(),
                        "discountPercent", p.getDiscountPercent(),
                        "description", p.getDescription()
                )))
                .orElse(ResponseEntity.ok(Map.of("valid", false)));
    }
}
