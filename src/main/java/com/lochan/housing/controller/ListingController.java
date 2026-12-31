package com.lochan.housing.controller;

import com.lochan.housing.model.FakeReport;
import com.lochan.housing.model.Listing;
import com.lochan.housing.model.ListingStatus;
import com.lochan.housing.repository.FakeReportRepository;
import com.lochan.housing.repository.ListingRepository;
import com.lochan.housing.service.AiApprovalService;
import com.lochan.housing.service.EscrowPaymentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/listings")
@CrossOrigin(origins = "*")
public class ListingController {

    private final ListingRepository listingRepository;
    private final FakeReportRepository reportRepository;
    private final AiApprovalService aiApprovalService;
    private final EscrowPaymentService escrowPaymentService;
    private final int autoHideThreshold;

    public ListingController(
            ListingRepository listingRepository,
            FakeReportRepository reportRepository,
            AiApprovalService aiApprovalService,
            EscrowPaymentService escrowPaymentService,
            @Value("${lochan.trust.auto-hide-report-threshold:2}") int autoHideThreshold
    ) {
        this.listingRepository = listingRepository;
        this.reportRepository = reportRepository;
        this.aiApprovalService = aiApprovalService;
        this.escrowPaymentService = escrowPaymentService;
        this.autoHideThreshold = autoHideThreshold;
    }

    @GetMapping
    public List<Listing> getListings(
            @RequestParam(required = false) String country,
            @RequestParam(required = false) ListingStatus status
    ) {
        if (country != null && !country.isBlank()) {
            return listingRepository.findByCountryCodeIgnoreCaseAndStatus(
                    country, status != null ? status : ListingStatus.AI_APPROVED);
        }
        if (status != null) {
            return listingRepository.findByStatusOrderByCreatedAtDesc(status);
        }
        return listingRepository.findAll();
    }

    /**
     * Submitting a house automatically runs the AI Auto-Approval engine.
     * Clean houses become AI_APPROVED immediately; risky ones become FLAGGED.
     */
    @PostMapping
    public ResponseEntity<Listing> submitListing(@RequestBody Listing listing) {
        listing.setId(null);
        listing.setReportCount(0);
        aiApprovalService.evaluateAndSetStatus(listing);
        return ResponseEntity.ok(listingRepository.save(listing));
    }

    /**
     * Report a fake house:
     * 1. Logs the report
     * 2. Immediately freezes any held escrow payouts tied to this listing
     * 3. Auto-hides the listing once reports hit the threshold (default: 2)
     */
    @PostMapping("/{id}/report")
    public ResponseEntity<?> reportFakeListing(@PathVariable Long id, @RequestBody FakeReport report) {
        Listing listing = listingRepository.findById(id).orElse(null);
        if (listing == null) return ResponseEntity.notFound().build();

        report.setId(null);
        report.setListingId(id);
        reportRepository.save(report);

        listing.setReportCount(listing.getReportCount() + 1);
        int frozenPayments = escrowPaymentService.freezeEscrowForListing(id);

        if (listing.getReportCount() >= autoHideThreshold) {
            listing.setStatus(ListingStatus.HIDDEN_REPORTED);
        }
        listingRepository.save(listing);

        return ResponseEntity.ok(Map.of(
                "listingId", id,
                "status", listing.getStatus(),
                "reportCount", listing.getReportCount(),
                "frozenEscrowPayments", frozenPayments,
                "message", "Report logged. Payouts frozen immediately."
        ));
    }

    /**
     * Optional quick override for borderline FLAGGED listings.
     */
    @PostMapping("/{id}/admin-decision")
    public ResponseEntity<Listing> adminDecision(@PathVariable Long id, @RequestParam ListingStatus status) {
        return listingRepository.findById(id)
                .map(listing -> {
                    listing.setStatus(status);
                    return ResponseEntity.ok(listingRepository.save(listing));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
