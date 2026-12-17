package com.outfitario.outfit;

import com.outfitario.catalog.Occasion;
import com.outfitario.catalog.OccasionRepository;
import com.outfitario.config.TimeConfig;
import com.outfitario.recommendation.OutfitEngine;
import com.outfitario.recommendation.OutfitEngine.Candidate;
import com.outfitario.user.ConsentType;
import com.outfitario.user.User;
import com.outfitario.user.UserConsentRepository;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentRepository;
import com.outfitario.wardrobe.GarmentStatus;
import com.outfitario.wardrobe.Season;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * «¿Qué pasaría si tuviera esta prenda?». Lo usan «Qué me falta» (prendas básicas virtuales) y el modo tienda
 * (la prenda fotografiada): se añade al armario, se fija y se cuentan los outfits buenos que permite.
 */
@Component
@RequiredArgsConstructor
public class OutfitSimulator {

    /** Puntuación a partir de la cual un outfit cuenta como «bueno» (apartados 7.9 y 7.10). */
    public static final double GOOD_SCORE = 60;
    private static final int MAX_OUTFITS = 50;

    /** Lo que el motor necesita saber del usuario en este momento. */
    public record Snapshot(List<Garment> garments, List<OutfitEngine.Item> items, Map<String, Double> preferences,
                           List<Occasion> occasions, LocalDate today, Season season) {}

    /**
     * newOutfits: outfits distintos con nota ≥ 60 (máx. 50) · best: los 5 mejores · occasions: dónde encaja ·
     * bestByOccasion: mejor nota con la prenda en cada ocasión donde sale algún outfit (en el orden del catálogo).
     */
    public record Simulation(int newOutfits, List<Candidate> best, List<String> occasions,
                             Map<String, Double> bestByOccasion) {}

    private final GarmentRepository garments;
    private final OccasionRepository occasions;
    private final UserConsentRepository consents;
    private final UserPreferenceRepository preferences;
    private final Clock clock;

    public Snapshot snapshot(User user) {
        List<Garment> active = garments.findByUser_IdAndStatusIn(user.getId(), EnumSet.of(GarmentStatus.ACTIVE));
        LocalDate today = today();
        return new Snapshot(active, active.stream().map(OutfitMapper::toItem).toList(), weights(user.getId()),
                occasions.findAllByOrderBySortOrder(), today, seasonOf(today));
    }

    public Simulation simulate(Snapshot s, OutfitEngine.Item extra) {
        List<OutfitEngine.Item> wardrobe = new ArrayList<>(s.items());
        wardrobe.add(extra);
        Map<String, Candidate> all = new LinkedHashMap<>();
        Set<String> good = new HashSet<>();
        List<String> fits = new ArrayList<>();
        Map<String, Double> bestByOccasion = new LinkedHashMap<>();
        for (Occasion o : s.occasions()) {
            OutfitEngine.Occasion occasion = toEngine(o);
            if (!OutfitEngine.fitsOccasion(extra, occasion)) continue;
            OutfitEngine.Result r = OutfitEngine.generate(wardrobe, new OutfitEngine.Request(occasion, s.season(), null,
                    s.today(), Set.of(extra.id()), Set.of(), s.preferences(), MAX_OUTFITS));
            if (!r.outfits().isEmpty()) {
                fits.add(o.getCode());
                bestByOccasion.put(o.getCode(), r.outfits().get(0).score());
            }
            for (Candidate c : r.outfits()) {
                all.merge(c.combinationHash(), c, (a, b) -> a.score() >= b.score() ? a : b);
                if (c.score() >= GOOD_SCORE) good.add(c.combinationHash());
            }
        }
        List<Candidate> best = all.values().stream()
                .sorted(Comparator.comparingDouble(Candidate::score).reversed())
                .limit(5)
                .toList();
        return new Simulation(Math.min(MAX_OUTFITS, good.size()), best, fits, bestByOccasion);
    }

    /** Mejor puntuación posible hoy para cada ocasión (null si con el armario actual no se puede vestir para ella). */
    public Map<String, Double> coverage(Snapshot s) {
        Map<String, Double> result = new LinkedHashMap<>();
        for (Occasion o : s.occasions()) {
            OutfitEngine.Result r = OutfitEngine.generate(s.items(), new OutfitEngine.Request(toEngine(o), s.season(),
                    null, s.today(), Set.of(), Set.of(), s.preferences(), 1));
            result.put(o.getCode(), r.outfits().isEmpty() ? null : r.outfits().get(0).score());
        }
        return result;
    }

    /** Pesos de los gustos; vacíos si el usuario no ha consentido la personalización. */
    public Map<String, Double> weights(Long userId) {
        if (!consents.isGranted(userId, ConsentType.PERSONALIZATION)) {
            return Map.of();
        }
        return preferences.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserPreference::featureId, p -> p.getWeight().doubleValue()));
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(TimeConfig.USER_ZONE));
    }

    public static Season seasonOf(LocalDate date) {
        return switch (date.getMonth()) {
            case DECEMBER, JANUARY, FEBRUARY -> Season.WINTER;
            case MARCH, APRIL, MAY -> Season.SPRING;
            case JUNE, JULY, AUGUST -> Season.SUMMER;
            default -> Season.AUTUMN;
        };
    }

    public static OutfitEngine.Occasion toEngine(Occasion o) {
        return new OutfitEngine.Occasion(o.getCode(), o.getMinFormality(), o.getMaxFormality());
    }
}
