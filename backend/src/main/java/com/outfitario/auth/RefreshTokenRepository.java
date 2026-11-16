package com.outfitario.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Revoca toda la cadena de rotación (se usa al detectar la reutilización de un token robado). */
    @Modifying
    @Query("update RefreshToken r set r.revokedAt = :now where r.familyId = :familyId and r.revokedAt is null")
    int revokeFamily(@Param("familyId") String familyId, @Param("now") Instant now);

    /** Cierra todas las sesiones de un usuario (p. ej. al cambiar la contraseña). */
    @Modifying
    @Query("update RefreshToken r set r.revokedAt = :now where r.user.id = :userId and r.revokedAt is null")
    int revokeAllForUser(@Param("userId") Long userId, @Param("now") Instant now);

    /** Limpieza semanal: sesiones caducadas o revocadas antes de la fecha (replaced_by_id pasa a NULL en la BD). */
    @Modifying
    @Query("delete from RefreshToken r where r.expiresAt < :before or r.revokedAt < :before")
    int deleteOlderThan(@Param("before") Instant before);
}
