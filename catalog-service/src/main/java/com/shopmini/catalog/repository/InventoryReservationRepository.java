package com.shopmini.catalog.repository;

import com.shopmini.catalog.entity.InventoryReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, Long> {

    List<InventoryReservation> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM InventoryReservation r WHERE r.orderId = :orderId ORDER BY r.id ASC")
    List<InventoryReservation> findByOrderIdForUpdate(@Param("orderId") Long orderId);

    Optional<InventoryReservation> findByOrderIdAndVariantId(Long orderId, Long variantId);
}
