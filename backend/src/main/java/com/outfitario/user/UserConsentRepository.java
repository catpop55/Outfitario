package com.outfitario.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserConsentRepository extends JpaRepository<UserConsent, Long> {

    Optional<UserConsent> findFirstByUserIdAndConsentTypeOrderByCreatedAtDescIdDesc(Long userId, ConsentType type);

    /** ¿Tiene ahora mismo este consentimiento otorgado? (la última decisión es la que vale) */
    default boolean isGranted(Long userId, ConsentType type) {
        return findFirstByUserIdAndConsentTypeOrderByCreatedAtDescIdDesc(userId, type)
                .map(UserConsent::isGranted)
                .orElse(false);
    }
}
