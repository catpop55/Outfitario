package com.outfitario.shop;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ShopScanRepository extends JpaRepository<ShopScan, Long> {

    @EntityGraph(attributePaths = "candidate")
    Optional<ShopScan> findByPublicIdAndUser_Id(String publicId, Long userId);

    @EntityGraph(attributePaths = "candidate")
    List<ShopScan> findByUser_IdOrderByCreatedAtDesc(Long userId);

    /** Escaneos caducados que no terminaron en compra (limpieza nocturna). */
    @EntityGraph(attributePaths = {"candidate", "user"})
    List<ShopScan> findByExpiresAtBeforeAndDecisionIn(Instant before, Collection<ShopScan.Decision> decisions);
}
