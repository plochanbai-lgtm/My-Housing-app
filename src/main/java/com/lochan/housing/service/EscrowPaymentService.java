package com.lochan.housing.service;

import com.lochan.housing.model.EscrowPayment;
import com.lochan.housing.model.PaymentStatus;
import com.lochan.housing.repository.EscrowPaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class EscrowPaymentService {

    private final EscrowPaymentRepository paymentRepository;
    private final String stripeSecretKey;
    private final String stripeApiBase;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public EscrowPaymentService(
            EscrowPaymentRepository paymentRepository,
            @Value("${stripe.secret-key:}") String stripeSecretKey,
            @Value("${stripe.api-base:https://api.stripe.com/v1}") String stripeApiBase
    ) {
        this.paymentRepository = paymentRepository;
        this.stripeSecretKey = stripeSecretKey == null ? "" : stripeSecretKey.trim();
        this.stripeApiBase = stripeApiBase;
    }

    public boolean isLiveStripeConfigured() {
        return !stripeSecretKey.isBlank();
    }

    /**
     * Opens Stripe's real hosted encrypted card-entry page (Stripe Checkout).
     * Uses capture_method=manual so money is HELD in escrow first and can be
     * refunded straight back if the listing turns out to be fake.
     */
    public Map<String, Object> createStripeCheckoutSession(
            Long listingId,
            String buyerName,
            String ownerName,
            String countryCode,
            String currency,
            BigDecimal amount,
            String feeType,
            String baseUrl
    ) {
        String safeCurrency = (currency == null || currency.isBlank()) ? "USD" : currency.toUpperCase(Locale.ROOT);
        String safeBase = (baseUrl == null || baseUrl.isBlank()) ? "http://localhost:8080" : baseUrl.replaceAll("/+$", "");
        String safeFeeType = (feeType == null || feeType.isBlank()) ? "CHAT_FEE" : feeType;

        EscrowPayment p = new EscrowPayment();
        p.setListingId(listingId);
        p.setBuyerName(buyerName == null || buyerName.isBlank() ? "Guest Buyer" : buyerName);
        p.setOwnerName(ownerName == null || ownerName.isBlank() ? "Verified Owner" : ownerName);
        p.setCountryCode(countryCode == null || countryCode.isBlank() ? "US" : countryCode.toUpperCase(Locale.ROOT));
        p.setCurrency(safeCurrency);
        p.setAmount(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.TEN : amount);
        p.setFeeType(safeFeeType);
        p.setPaymentMethod("STRIPE_ESCROW");
        p.setStatus(PaymentStatus.HELD_ESCROW);
        p.setUpdatedAt(Instant.now());

        if (!isLiveStripeConfigured()) {
            p.setStripePaymentIntentId("cs_demo_" + System.currentTimeMillis());
            p.setNote("DEMO_SAFE mode: set STRIPE_SECRET_KEY=sk_test_... to open Stripe's real card-entry page.");
            paymentRepository.save(p);
            return Map.of(
                    "mode", "DEMO_SAFE",
                    "paymentId", p.getId(),
                    "checkoutUrl", "",
                    "message", "Set STRIPE_SECRET_KEY=sk_test_... in your Run Configuration to open Stripe's real card-entry page."
            );
        }

        long unitAmount = toMinorUnits(p.getAmount(), safeCurrency);
        String productName = "Lochan's Housing App — " + safeFeeType.replace('_', ' ');

        StringBuilder form = new StringBuilder();
        form.append("mode=payment");
        form.append("&success_url=").append(encode(safeBase + "/?payment=success&session_id={CHECKOUT_SESSION_ID}"));
        form.append("&cancel_url=").append(encode(safeBase + "/?payment=cancelled"));
        form.append("&line_items[0][quantity]=1");
        form.append("&line_items[0][price_data][currency]=").append(encode(safeCurrency.toLowerCase(Locale.ROOT)));
        form.append("&line_items[0][price_data][unit_amount]=").append(unitAmount);
        form.append("&line_items[0][price_data][product_data][name]=").append(encode(productName));
        form.append("&payment_intent_data[capture_method]=manual");
        form.append("&metadata[buyerName]=").append(encode(p.getBuyerName()));
        form.append("&metadata[feeType]=").append(encode(safeFeeType));

        String responseBody = postStripe("/checkout/sessions", form.toString());
        String sessionId = extractJsonField(responseBody, "id");
        String checkoutUrl = extractJsonField(responseBody, "url");
        String paymentIntentId = extractJsonField(responseBody, "payment_intent");

        p.setStripePaymentIntentId(paymentIntentId != null ? paymentIntentId : sessionId);
        p.setNote("Stripe Checkout session created (escrow hold enabled).");
        paymentRepository.save(p);

        return Map.of(
                "mode", stripeSecretKey.startsWith("sk_live_") ? "STRIPE_LIVE" : "STRIPE_TEST",
                "paymentId", p.getId(),
                "sessionId", sessionId != null ? sessionId : "",
                "checkoutUrl", checkoutUrl != null ? checkoutUrl : "",
                "message", "Redirecting to Stripe's encrypted card-entry page."
        );
    }

    /**
     * Step 1: Hold buyer's online payment in escrow (Stripe capture_method=manual).
     * Money is NOT released to the owner yet.
     */
    public EscrowPayment createEscrowHold(EscrowPayment payment) {
        payment.setPaymentMethod("STRIPE_ESCROW");
        payment.setStatus(PaymentStatus.HELD_ESCROW);
        payment.setUpdatedAt(Instant.now());

        if (isLiveStripeConfigured()) {
            String form = "amount=" + toMinorUnits(payment.getAmount(), payment.getCurrency())
                    + "&currency=" + encode(payment.getCurrency().toLowerCase(Locale.ROOT))
                    + "&capture_method=manual"
                    + "&description=" + encode("Lochan Escrow Hold - " + payment.getFeeType() + " listing " + payment.getListingId());
            String responseBody = postStripe("/payment_intents", form);
            payment.setStripePaymentIntentId(extractJsonField(responseBody, "id"));
            payment.setNote("Live Stripe escrow hold created (capture_method=manual).");
        } else {
            payment.setStripePaymentIntentId("pi_demo_hold_" + System.currentTimeMillis());
            payment.setNote("DEMO_SAFE mode: simulated escrow hold. Set STRIPE_SECRET_KEY for real card holds & refunds.");
        }
        return paymentRepository.save(payment);
    }

    /**
     * Step 2a: Buyer confirms house is real -> release held money to owner.
     */
    public EscrowPayment confirmRealAndRelease(Long paymentId) {
        EscrowPayment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        if (p.getStatus() == PaymentStatus.FROZEN_DISPUTE) {
            throw new IllegalStateException("Payout is frozen due to a fake-listing report.");
        }

        if (isLiveStripeConfigured() && p.getStripePaymentIntentId() != null && p.getStripePaymentIntentId().startsWith("pi_")) {
            postStripe("/payment_intents/" + p.getStripePaymentIntentId() + "/capture", "");
        }
        p.setBuyerConfirmedReal(true);
        p.setStatus(PaymentStatus.RELEASED_TO_OWNER);
        p.setNote("Buyer confirmed house is real. Escrow released to owner.");
        p.setUpdatedAt(Instant.now());
        return paymentRepository.save(p);
    }

    /**
     * Step 2b: Listing confirmed fake -> cancel hold / refund straight back to buyer's card.
     */
    public EscrowPayment refundForFakeListing(Long paymentId, String reason) {
        EscrowPayment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        if ("CASH".equals(p.getPaymentMethod())) {
            throw new IllegalStateException("Cash payments cannot be automatically refunded by the app.");
        }

        if (isLiveStripeConfigured() && p.getStripePaymentIntentId() != null && p.getStripePaymentIntentId().startsWith("pi_")) {
            if (p.getStatus() == PaymentStatus.RELEASED_TO_OWNER) {
                String form = "payment_intent=" + encode(p.getStripePaymentIntentId())
                        + "&reason=fraudulent";
                postStripe("/refunds", form);
            } else {
                postStripe("/payment_intents/" + p.getStripePaymentIntentId() + "/cancel", "cancellation_reason=fraudulent");
            }
        }

        p.setStatus(PaymentStatus.REFUNDED_FAKE);
        p.setNote("Refunded back to buyer (fake listing): " + (reason == null ? "Reported fake" : reason));
        p.setUpdatedAt(Instant.now());
        return paymentRepository.save(p);
    }

    /**
     * Automatically freeze any escrow holds tied to a reported listing.
     */
    public int freezeEscrowForListing(Long listingId) {
        List<EscrowPayment> held = paymentRepository.findByListingIdAndStatus(listingId, PaymentStatus.HELD_ESCROW);
        for (EscrowPayment p : held) {
            p.setStatus(PaymentStatus.FROZEN_DISPUTE);
            p.setNote("AUTO-FROZEN: Listing received a fake-listing report.");
            p.setUpdatedAt(Instant.now());
        }
        paymentRepository.saveAll(held);
        return held.size();
    }

    public EscrowPayment recordCashPayment(EscrowPayment payment) {
        payment.setPaymentMethod("CASH");
        payment.setStatus(PaymentStatus.PENDING_CASH);
        payment.setNote("Cash hand-off logged. Owner must confirm receipt. Note: cash cannot be auto-refunded online.");
        payment.setUpdatedAt(Instant.now());
        return paymentRepository.save(payment);
    }

    public EscrowPayment markOwnerCashComplete(Long paymentId) {
        EscrowPayment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        p.setStatus(PaymentStatus.CASH_COMPLETE);
        p.setNote("Owner confirmed cash payment complete.");
        p.setUpdatedAt(Instant.now());
        return paymentRepository.save(p);
    }

    private String postStripe(String path, String formBody) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(stripeApiBase + path))
                    .header("Authorization", "Bearer " + stripeSecretKey)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(formBody))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new RuntimeException("Stripe API error (" + response.statusCode() + "): " + response.body());
            }
            return response.body();
        } catch (Exception e) {
            throw new RuntimeException("Failed to call Stripe API: " + e.getMessage(), e);
        }
    }

    private long toMinorUnits(BigDecimal amount, String currency) {
        String c = currency == null ? "USD" : currency.toUpperCase(Locale.ROOT);
        if (List.of("JPY", "KRW", "VND", "CLP").contains(c)) {
            return amount.longValue();
        }
        return amount.multiply(BigDecimal.valueOf(100)).longValue();
    }

    private String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private String extractJsonField(String json, String field) {
        String marker = "\"" + field + "\"";
        int idx = json.indexOf(marker);
        if (idx < 0) return null;
        int colon = json.indexOf(':', idx + marker.length());
        if (colon < 0) return null;
        int firstQuote = json.indexOf('"', colon + 1);
        int commaOrBrace = json.indexOf(',', colon + 1);
        if (firstQuote < 0 || (commaOrBrace >= 0 && commaOrBrace < firstQuote)) return null;
        int endQuote = json.indexOf('"', firstQuote + 1);
        if (endQuote < 0) return null;
        return json.substring(firstQuote + 1, endQuote);
    }
}
