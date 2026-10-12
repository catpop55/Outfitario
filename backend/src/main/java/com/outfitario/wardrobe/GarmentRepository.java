package com.outfitario.wardrobe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GarmentRepository extends JpaRepository<Garment, Long> {

    /** Siempre se filtra por el propietario: así un usuario nunca puede leer prendas ajenas (IDOR). */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select g from Garment g
            where g.user.publicId = :userPublicId
              and (:status is null or g.status = :status)
              and (:categoryCode is null or g.category.code = :categoryCode)
            """)
    Page<Garment> search(@Param("userPublicId") String userPublicId,
                         @Param("status") GarmentStatus status,
                         @Param("categoryCode") String categoryCode,
                         Pageable pageable);

    Optional<Garment> findByPublicIdAndUser_PublicId(String publicId, String userPublicId);
}
