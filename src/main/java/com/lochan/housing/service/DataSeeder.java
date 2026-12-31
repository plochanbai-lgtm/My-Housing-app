package com.lochan.housing.service;

import com.lochan.housing.model.Listing;
import com.lochan.housing.model.PromoCode;
import com.lochan.housing.repository.ListingRepository;
import com.lochan.housing.repository.PromoCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataSeeder implements CommandLineRunner {

    private final PromoCodeRepository promoCodeRepository;
    private final ListingRepository listingRepository;
    private final AiApprovalService aiApprovalService;
    private final String defaultPromo;

    public DataSeeder(
            PromoCodeRepository promoCodeRepository,
            ListingRepository listingRepository,
            AiApprovalService aiApprovalService,
            @Value("${lochan.app.default-promo-code:LOCHANFREE}") String defaultPromo
    ) {
        this.promoCodeRepository = promoCodeRepository;
        this.listingRepository = listingRepository;
        this.aiApprovalService = aiApprovalService;
        this.defaultPromo = defaultPromo;
    }

    @Override
    public void run(String... args) {
        if (!promoCodeRepository.existsById(defaultPromo.toUpperCase())) {
            promoCodeRepository.save(new PromoCode(
                    defaultPromo.toUpperCase(),
                    100,
                    true,
                    "Lochan's Pro free monthly access code"
            ));
        }

        if (listingRepository.count() == 0) {
            Listing verifiedSample = new Listing();
            verifiedSample.setCountryCode("US");
            verifiedSample.setCity("Fremont");
            verifiedSample.setTitle("Bright 3 Bed Family Home (Demo Sample)");
            verifiedSample.setAddress("42663 Hamilton Way, Fremont, CA 94538");
            verifiedSample.setDescription("Clean sample listing with verified owner ID and utility bill proof.");
            verifiedSample.setListingMode("BUY");
            verifiedSample.setPrice(new BigDecimal("1099000"));
            verifiedSample.setAreaAvgPrice(new BigDecimal("1150000"));
            verifiedSample.setCurrency("USD");
            verifiedSample.setBeds(3);
            verifiedSample.setBaths(2);
            verifiedSample.setSqft(1000);
            verifiedSample.setOwnerName("Sample Verified Owner");
            verifiedSample.setOwnerIdVerified(true);
            verifiedSample.setProofDocHash("sha256_demo_deed_fremont_001");
            verifiedSample.setImageHash("img_hash_fremont_001");
            aiApprovalService.evaluateAndSetStatus(verifiedSample);
            listingRepository.save(verifiedSample);

            Listing suspiciousSample = new Listing();
            suspiciousSample.setCountryCode("IN");
            suspiciousSample.setCity("Hyderabad");
            suspiciousSample.setTitle("Luxury Villa Cheap - Wire Money Only");
            suspiciousSample.setAddress("Gachibowli");
            suspiciousSample.setDescription("I am out of the country, send deposit before viewing.");
            suspiciousSample.setListingMode("RENT");
            suspiciousSample.setPrice(new BigDecimal("12000"));
            suspiciousSample.setAreaAvgPrice(new BigDecimal("65000"));
            suspiciousSample.setCurrency("INR");
            suspiciousSample.setBeds(3);
            suspiciousSample.setBaths(3);
            suspiciousSample.setSqft(1800);
            suspiciousSample.setOwnerName("Unverified Account");
            suspiciousSample.setOwnerIdVerified(false);
            aiApprovalService.evaluateAndSetStatus(suspiciousSample);
            listingRepository.save(suspiciousSample);
        }
    }
}
