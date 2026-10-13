package com.outfitario.outfit;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface OutfitRepository extends JpaRepository<Outfit, Long> {

    /** Siempre filtrado por el propietario (un usuario nunca ve outfits ajenos). */
    @EntityGraph(attributePaths = "occasion")
    Optional<Outfit> findByPublicIdAndUser_Id(String publicId, Long userId);

    @EntityGraph(attributePaths = "occasion")
    List<Outfit> findByUser_IdAndStatusOrderByCreatedAtDesc(Long userId, OutfitStatus status);

    /** Combinaciones descartadas recientemente: el motor no las vuelve a proponer. */
    @Query("select o.combinationHash from Outfit o where o.user.id = :userId and o.status = :status and o.createdAt >= :since")
    Set<String> findHashes(@Param("userId") Long userId, @Param("status") OutfitStatus status, @Param("since") Instant since);

    /** Al borrar una prenda, los outfits que la usaban quedan incompletos y se borran también. */
    @Modifying
    @Query("delete from Outfit o where exists (select 1 from OutfitItem i where i.outfit = o and i.garment.id = :garmentId)")
    int deleteContainingGarment(@Param("garmentId") Long garmentId);

    /** Limpieza: las ideas del motor que nadie guardó caducan. */
    @Modifying
    @Query("delete from Outfit o where o.status = :status and o.createdAt < :before")
    int deleteByStatusCreatedBefore(@Param("status") OutfitStatus status, @Param("before") Instant before);
}
