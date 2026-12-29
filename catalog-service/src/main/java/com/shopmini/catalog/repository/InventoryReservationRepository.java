package com.shopmini.catalog.repository;

import com.shopmini.catalog.entity.InventoryReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, Long> {

    List<InventoryReservation> findByOrderId(Long orderId);

    Optional<InventoryReservation> findByOrderIdAndVariantId(Long orderId, Long variantId);
}
