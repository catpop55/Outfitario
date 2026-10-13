package com.outfitario.wardrobe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface GarmentRepository extends JpaRepository<Garment, Long> {

    /** Siempre se filtra por el propietario: así un usuario nunca puede leer prendas ajenas (IDOR). */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select g from Garment g
            where g.user.publicId = :userPublicId
              and g.status in :statuses
              and (:categoryCode is null or g.category.code = :categoryCode)
            """)
    Page<Garment> search(@Param("userPublicId") String userPublicId,
                         @Param("statuses") Collection<GarmentStatus> statuses,
                         @Param("categoryCode") String categoryCode,
                         Pageable pageable);

    Optional<Garment> findByPublicIdAndUser_PublicId(String publicId, String userPublicId);

    /** Prendas de un usuario en ciertos estados (el motor de outfits solo usa las ACTIVE). */
    @EntityGraph(attributePaths = {"category", "pattern"})
    List<Garment> findByUser_IdAndStatusIn(Long userId, Collection<GarmentStatus> statuses);

    List<Garment> findByStatusAndCreatedAtBefore(GarmentStatus status, Instant before);

    List<Garment> findByUser_IdAndPublicIdIn(Long userId, Collection<String> publicIds);
}
