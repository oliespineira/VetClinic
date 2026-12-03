package com.example.vetclinic.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    /** Batches of a product at a location that still have units and have not expired, earliest expiry first. */
    List<Batch> findByProductIdAndLocationIdAndQuantityGreaterThanAndExpiryDateGreaterThanEqualOrderByExpiryDateAsc(
            Long productId, Long locationId, int minQuantity, LocalDate today);

    /** Every batch at a location, for the stock overview. */
    List<Batch> findByLocationIdOrderByProductNameAscExpiryDateAsc(Long locationId);
}