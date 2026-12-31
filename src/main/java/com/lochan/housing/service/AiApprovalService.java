package com.lochan.housing.service;

import com.lochan.housing.model.Listing;
import com.lochan.housing.model.ListingStatus;
import com.lochan.housing.repository.ListingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AiApprovalService {

    private static final List<String> SCAM_PHRASES = List.of(
            "wire money", "western union", "gift card", "crypto only",
            "out of the country", "missionary work", "send deposit before viewing",
            "whatsapp only", "telegram only", "pay in bitcoin", "keys will be mailed"
    );

    private final ListingRepository listingRepository;
    private final int autoApproveThreshold;

    public AiApprovalService(
            ListingRepository listingRepository,
            @Value("${lochan.trust.ai-auto-approve-threshold:75}") int autoApproveThreshold
    ) {
        this.listingRepository = listingRepository;
        this.autoApproveThreshold = autoApproveThreshold;
    }

    /**
     * AI Auto-Approval pipeline:
     * Scores a submitted listing from 0-100 based on price sanity, scam phrases,
     * duplicate photo hashes, owner ID verification, and proof of ownership.
     *
     * Hook point: Plug in Gemini Vision / OpenAI Vision API here to run live
     * OCR on deeds/utility bills and detect stolen or AI-generated room photos.
     */
    public Listing evaluateAndSetStatus(Listing listing) {
        int score = 100;
        boolean hardFlag = false;
        List<String> notes = new ArrayList<>();

        // 1. Address & description completeness
        if (listing.getAddress() == null || listing.getAddress().trim().length() < 8) {
            score -= 25;
            notes.add("Incomplete street address (-25).");
        }

        // 2. Price vs. Area Average anomaly check
        if (listing.getPrice() == null || listing.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            score -= 50;
            hardFlag = true;
            notes.add("Invalid or zero price (-50, hard flag).");
        } else if (listing.getAreaAvgPrice() != null && listing.getAreaAvgPrice().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal ratio = listing.getPrice().divide(listing.getAreaAvgPrice(), 4, RoundingMode.HALF_UP);
            if (ratio.compareTo(new BigDecimal("0.55")) < 0) {
                score -= 35;
                hardFlag = true;
                notes.add("Price is >45% below area average — common bait-and-scam signal (-35, hard flag).");
            } else if (ratio.compareTo(new BigDecimal("0.70")) < 0) {
                score -= 15;
                notes.add("Price is noticeably below area average (-15).");
            }
        }

        // 3. Scam phrase scan in title + description
        String combined = ((listing.getTitle() == null ? "" : listing.getTitle()) + " " +
                (listing.getDescription() == null ? "" : listing.getDescription())).toLowerCase(Locale.ROOT);
        for (String phrase : SCAM_PHRASES) {
            if (combined.contains(phrase)) {
                score -= 40;
                hardFlag = true;
                notes.add("Matched scam phrase '" + phrase + "' (-40, hard flag).");
                break;
            }
        }

        // 4. Duplicate photo hash check (stops scammers reusing another owner's photos)
        if (listing.getImageHash() != null && !listing.getImageHash().isBlank()) {
            if (listingRepository.existsByImageHash(listing.getImageHash())) {
                score -= 35;
                hardFlag = true;
                notes.add("Duplicate photo detected across another listing (-35, hard flag).");
            }
        } else {
            score -= 10;
            notes.add("No photo hash uploaded yet (-10).");
        }

        // 5. Owner ID & Proof of ownership check
        if (!listing.isOwnerIdVerified()) {
            score -= 15;
            notes.add("Owner ID not yet verified (-15).");
        }
        if (listing.getProofDocHash() == null || listing.getProofDocHash().isBlank()) {
            score -= 10;
            notes.add("No deed/utility-bill proof attached (-10).");
        }

        int finalScore = Math.max(0, Math.min(100, score));
        listing.setAiScore(finalScore);

        if (!hardFlag && finalScore >= autoApproveThreshold) {
            listing.setStatus(ListingStatus.AI_APPROVED);
            notes.add("AUTO-APPROVED by AI Trust Engine (score " + finalScore + "/" + autoApproveThreshold + " threshold).");
        } else {
            listing.setStatus(ListingStatus.FLAGGED);
            notes.add("HELD FOR REVIEW (score " + finalScore + ", hardFlag=" + hardFlag + ").");
        }

        listing.setAiNotes(String.join(" ", notes));
        return listing;
    }
}
