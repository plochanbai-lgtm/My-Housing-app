package com.lochan.housing.repository;

import com.lochan.housing.model.FakeReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FakeReportRepository extends JpaRepository<FakeReport, Long> {
    List<FakeReport> findByListingIdOrderByCreatedAtDesc(Long listingId);
    long countByListingId(Long listingId);
}
