package com.lochan.housing.repository;

import com.lochan.housing.model.Listing;
import com.lochan.housing.model.ListingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ListingRepository extends JpaRepository<Listing, Long> {
    List<Listing> findByCountryCodeIgnoreCaseAndStatus(String countryCode, ListingStatus status);
    List<Listing> findByStatusOrderByCreatedAtDesc(ListingStatus status);
    boolean existsByImageHash(String imageHash);
}
