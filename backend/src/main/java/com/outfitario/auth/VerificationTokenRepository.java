package com.outfitario.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {

    Optional<VerificationToken> findByTokenHashAndPurpose(String tokenHash, VerificationToken.Purpose purpose);

    /** Enlaces de un tipo que todavía no se han usado (p. ej. para anularlos al pedir otro). */
    List<VerificationToken> findByUserIdAndPurposeAndUsedAtIsNull(Long userId, VerificationToken.Purpose purpose);

    /** Limpieza semanal: tokens caducados o usados antes de la fecha indicada. */
    @Modifying
    @Query("delete from VerificationToken t where t.expiresAt < :before or t.usedAt < :before")
    int deleteOlderThan(@Param("before") Instant before);
}
