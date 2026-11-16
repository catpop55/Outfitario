package com.outfitario.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByPublicId(String publicId);

    /**
     * Cuentas que nunca confirmaron su email: se borran para no dejar el email ocupado para siempre.
     * No pueden haber iniciado sesión, así que no tienen prendas ni fotos; el resto de filas cae en cascada.
     */
    @Modifying
    @Query("delete from User u where u.status = com.outfitario.user.UserStatus.PENDING_VERIFICATION and u.createdAt < :before")
    int deleteUnverifiedCreatedBefore(@Param("before") Instant before);
}
