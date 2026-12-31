package com.lochan.housing.repository;

import com.lochan.housing.model.EscrowPayment;
import com.lochan.housing.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EscrowPaymentRepository extends JpaRepository<EscrowPayment, Long> {
    List<EscrowPayment> findByListingIdAndStatus(Long listingId, PaymentStatus status);
    List<EscrowPayment> findByBuyerNameIgnoreCaseOrderByCreatedAtDesc(String buyerName);
}
