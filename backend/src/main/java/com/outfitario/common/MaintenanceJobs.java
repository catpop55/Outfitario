package com.outfitario.common;

import com.outfitario.auth.RefreshTokenRepository;
import com.outfitario.auth.VerificationTokenRepository;
import com.outfitario.outfit.OutfitRepository;
import com.outfitario.outfit.OutfitStatus;
import com.outfitario.privacy.AccountDeletionService;
import com.outfitario.shop.ShopScanService;
import com.outfitario.user.UserRepository;
import com.outfitario.wardrobe.GarmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Limpieza nocturna (minimización de datos, RGPD art. 5.1.c y RN-10): lo que caduca se borra solo.
 *  - Borradores de prendas sin revisar: 7 días (con sus fotos).
 *  - Ideas de outfits que no se guardaron: 24 horas.
 *  - Escaneos del modo tienda que no acabaron en compra: 30 días (con la foto de la prenda).
 *  - Cuentas dadas de baja: pasados los 14 días de cancelación, se borran con todas sus fotos (RN-12).
 *  - Cuentas que nunca confirmaron su email: 7 días (el enlace caduca a las 48 horas).
 *  - Sesiones y enlaces de email caducados: una vez por semana.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaintenanceJobs {

    static final Duration DRAFT_LIFETIME = Duration.ofDays(7);
    static final Duration SUGGESTION_LIFETIME = Duration.ofHours(24);
    static final Duration UNVERIFIED_LIFETIME = Duration.ofDays(7);

    private final GarmentService garmentService;
    private final OutfitRepository outfitRepository;
    private final ShopScanService shopScanService;
    private final AccountDeletionService accountDeletion;
    private final RefreshTokenRepository refreshTokens;
    private final VerificationTokenRepository verificationTokens;
    private final UserRepository users;
    private final Clock clock;

    /** Sin @Transactional: cada cuenta se borra en su propia transacción y un fallo no frena a las demás. */
    @Scheduled(cron = "0 0 4 * * *", zone = "Europe/Madrid")
    public void purgeDeletedAccounts() {
        int purged = 0;
        for (Long userId : accountDeletion.dueForPurge(Instant.now(clock))) {
            try {
                accountDeletion.purge(userId);
                purged++;
            } catch (RuntimeException e) {
                log.error("No se ha podido borrar la cuenta {}: se reintentará mañana", userId, e);
            }
        }
        log.info("Bajas: {} cuentas borradas definitivamente", purged);
    }

    /** Se guardan 30 días después de caducar por si hace falta investigar un incidente de seguridad. */
    @Scheduled(cron = "0 0 5 * * SUN", zone = "Europe/Madrid")
    @Transactional
    public void weeklyTokenCleanup() {
        Instant before = Instant.now(clock).minus(Duration.ofDays(30));
        int sessions = refreshTokens.deleteOlderThan(before);
        int links = verificationTokens.deleteOlderThan(before);
        log.info("Limpieza semanal: {} sesiones y {} enlaces caducados eliminados", sessions, links);
    }

    @Scheduled(cron = "0 15 4 * * *", zone = "Europe/Madrid")
    @Transactional
    public void nightlyCleanup() {
        Instant now = Instant.now(clock);
        int drafts = garmentService.deleteStaleDrafts(now.minus(DRAFT_LIFETIME));
        int suggestions = outfitRepository.deleteByStatusCreatedBefore(OutfitStatus.SUGGESTED, now.minus(SUGGESTION_LIFETIME));
        int scans = shopScanService.deleteExpired(now);
        int unverified = users.deleteUnverifiedCreatedBefore(now.minus(UNVERIFIED_LIFETIME));
        log.info("Limpieza nocturna: {} borradores, {} sugerencias, {} escaneos y {} cuentas sin verificar eliminados",
                drafts, suggestions, scans, unverified);
    }
}
