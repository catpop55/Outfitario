package com.outfitario.common;

import com.outfitario.outfit.OutfitRepository;
import com.outfitario.outfit.OutfitStatus;
import com.outfitario.shop.ShopScanService;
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
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaintenanceJobs {

    static final Duration DRAFT_LIFETIME = Duration.ofDays(7);
    static final Duration SUGGESTION_LIFETIME = Duration.ofHours(24);

    private final GarmentService garmentService;
    private final OutfitRepository outfitRepository;
    private final ShopScanService shopScanService;
    private final Clock clock;

    @Scheduled(cron = "0 15 4 * * *", zone = "Europe/Madrid")
    @Transactional
    public void nightlyCleanup() {
        Instant now = Instant.now(clock);
        int drafts = garmentService.deleteStaleDrafts(now.minus(DRAFT_LIFETIME));
        int suggestions = outfitRepository.deleteByStatusCreatedBefore(OutfitStatus.SUGGESTED, now.minus(SUGGESTION_LIFETIME));
        int scans = shopScanService.deleteExpired(now);
        log.info("Limpieza nocturna: {} borradores, {} sugerencias y {} escaneos caducados eliminados", drafts, suggestions, scans);
    }
}
