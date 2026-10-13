package com.outfitario.outfit;

import com.outfitario.catalog.Occasion;
import com.outfitario.catalog.OccasionRepository;
import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import com.outfitario.outfit.OutfitDtos.GenerateRequest;
import com.outfitario.outfit.OutfitDtos.GenerateResponse;
import com.outfitario.outfit.OutfitDtos.OutfitResponse;
import com.outfitario.recommendation.OutfitEngine;
import com.outfitario.recommendation.PreferenceModel;
import com.outfitario.recommendation.PreferenceModel.Feature;
import com.outfitario.user.ConsentType;
import com.outfitario.user.User;
import com.outfitario.user.UserConsentRepository;
import com.outfitario.user.UserRepository;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentRepository;
import com.outfitario.wardrobe.GarmentStatus;
import com.outfitario.wardrobe.Season;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Une el motor (Java puro) con la base de datos: carga el armario, genera, guarda y aprende de las valoraciones. */
@Service
@RequiredArgsConstructor
public class OutfitService {

    private static final int DEFAULT_COUNT = 5;
    private static final Duration REJECTION_MEMORY = Duration.ofDays(30);

    private final OutfitRepository outfits;
    private final OutfitFeedbackRepository feedbacks;
    private final UserPreferenceRepository preferences;
    private final GarmentRepository garments;
    private final OccasionRepository occasions;
    private final UserRepository users;
    private final UserConsentRepository consents;
    private final OutfitSimulator simulator;
    private final OutfitMapper mapper;
    private final Clock clock;

    /** CU-09: genera outfits para una ocasión y los guarda como sugerencias. */
    @Transactional
    public GenerateResponse generate(String userPublicId, GenerateRequest r) {
        User user = user(userPublicId);
        Occasion occasion = occasions.findByCode(r.occasionCode())
                .orElseThrow(() -> new DomainException("catalog.unknownCode"));
        LocalDate today = simulator.today();
        Season season = OutfitSimulator.seasonOf(today);

        List<Garment> wardrobe = new ArrayList<>(garments.findByUser_IdAndStatusIn(user.getId(), EnumSet.of(GarmentStatus.ACTIVE)));
        Set<Long> pinned = new HashSet<>();
        if (r.pinnedGarmentId() != null) {
            Garment p = garments.findByPublicIdAndUser_PublicId(r.pinnedGarmentId(), userPublicId)
                    .orElseThrow(() -> new NotFoundException("garment.notFound"));
            if (p.getStatus() == GarmentStatus.DRAFT || p.getStatus() == GarmentStatus.ARCHIVED) {
                throw new DomainException("outfit.garmentNotUsable");
            }
            if (!wardrobe.contains(p)) wardrobe.add(p);   // p. ej. en la lavadora: se puede fijar igualmente
            pinned.add(p.getId());
        }
        Map<Long, Garment> byId = wardrobe.stream().collect(Collectors.toMap(Garment::getId, Function.identity()));

        OutfitEngine.Result result = OutfitEngine.generate(
                wardrobe.stream().map(OutfitMapper::toItem).toList(),
                new OutfitEngine.Request(
                        OutfitSimulator.toEngine(occasion),
                        season, r.temperatureC(), today, pinned, rejectedHashes(user.getId()),
                        simulator.weights(user.getId()), r.count() == null ? DEFAULT_COUNT : r.count()));

        List<OutfitResponse> saved = result.outfits().stream()
                .map(c -> persist(user, occasion, season, r.temperatureC(), c, byId))
                .map(mapper::toResponse)
                .toList();
        return new GenerateResponse(saved, result.missing(), result.lowScores());
    }

    @Transactional(readOnly = true)
    public List<OutfitResponse> list(String userPublicId, OutfitStatus status) {
        return outfits.findByUser_IdAndStatusOrderByCreatedAtDesc(user(userPublicId).getId(), status).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OutfitResponse get(String userPublicId, String outfitId) {
        return mapper.toResponse(findOwned(user(userPublicId), outfitId));
    }

    @Transactional
    public OutfitResponse update(String userPublicId, String outfitId, String name, Boolean favorite) {
        Outfit o = findOwned(user(userPublicId), outfitId);
        if (name != null) o.setName(name.isBlank() ? null : name.strip());
        if (favorite != null) o.setFavorite(favorite);
        return mapper.toResponse(o);
    }

    @Transactional
    public void delete(String userPublicId, String outfitId) {
        outfits.delete(findOwned(user(userPublicId), outfitId));
    }

    /**
     * Valoración (apartado 7.8): se guarda siempre con la copia de sus rasgos; los pesos de los gustos solo se
     * actualizan si el usuario consintió la personalización. Guardar o ponérselo lo pasan a «guardados».
     */
    @Transactional
    public OutfitResponse feedback(String userPublicId, String outfitId, FeedbackType type, FeedbackReason reason) {
        User user = user(userPublicId);
        Outfit o = findOwned(user, outfitId);
        List<OutfitEngine.Item> items = o.getItems().stream().map(i -> OutfitMapper.toItem(i.getGarment())).toList();
        Set<Feature> features = PreferenceModel.features(items);
        Instant now = Instant.now(clock);

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("features", features.stream().map(Feature::id).toList());
        snapshot.put("combinationHash", o.getCombinationHash());
        snapshot.put("occasion", o.getOccasion() == null ? null : o.getOccasion().getCode());
        snapshot.put("score", o.getScore());
        feedbacks.save(new OutfitFeedback(user.getId(), o.getId(), type, reason, snapshot, now));

        if (consents.isGranted(user.getId(), ConsentType.PERSONALIZATION)) {
            learn(user.getId(), features, signalOf(type), reason);
        }
        switch (type) {
            case SAVE -> o.setStatus(OutfitStatus.SAVED);
            case WEAR -> {
                o.setStatus(OutfitStatus.SAVED);
                LocalDate today = simulator.today();
                o.getItems().forEach(i -> i.getGarment().markWorn(today));
            }
            case DISLIKE, DISCARD -> o.setStatus(OutfitStatus.DISCARDED);
            default -> { }
        }
        return mapper.toResponse(o);
    }

    /** w ← limitar(w·0,98 + 0,1·señal·c_tipo·foco, −3, +3) para cada rasgo del outfit. */
    private void learn(Long userId, Set<Feature> features, PreferenceModel.Signal signal, FeedbackReason reason) {
        Map<String, UserPreference> current = preferences.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserPreference::featureId, Function.identity()));
        for (Feature f : features) {
            UserPreference p = current.computeIfAbsent(f.id(), id -> new UserPreference(userId, f.type().name(), f.key()));
            double w = PreferenceModel.update(p.getWeight().doubleValue(), signal, f.type(),
                    PreferenceModel.focus(reason == null ? null : reason.name(), f.type()));
            p.setWeight(BigDecimal.valueOf(w).setScale(4, RoundingMode.HALF_UP));
            p.setInteractions(p.getInteractions() + 1);
            preferences.save(p);
        }
    }

    private static PreferenceModel.Signal signalOf(FeedbackType type) {
        return switch (type) {
            case WEAR -> PreferenceModel.Signal.WEAR;
            case SAVE -> PreferenceModel.Signal.SAVE;
            case LIKE -> PreferenceModel.Signal.LIKE;
            case SKIP -> PreferenceModel.Signal.SKIP;
            case DISLIKE, DISCARD -> PreferenceModel.Signal.DISLIKE;
        };
    }

    private Outfit persist(User user, Occasion occasion, Season season, Double temperature,
                           OutfitEngine.Candidate c, Map<Long, Garment> byId) {
        Outfit o = new Outfit();
        o.setUser(user);
        o.setSource(OutfitSource.GENERATED);
        o.setStatus(OutfitStatus.SUGGESTED);
        o.setOccasion(occasion);
        o.setSeason(season);
        o.setTargetTempC(temperature == null ? null : BigDecimal.valueOf(temperature).setScale(1, RoundingMode.HALF_UP));
        o.setScore(BigDecimal.valueOf(c.score()).setScale(2, RoundingMode.HALF_UP));
        Map<String, Object> breakdown = new LinkedHashMap<>();
        c.breakdown().forEach((k, v) -> breakdown.put(k, Math.round(v * 1000) / 1000.0));
        o.setScoreBreakdown(breakdown);
        o.setExplanation(c.reasons());
        o.setAlgorithmVersion(OutfitEngine.VERSION);
        o.setCombinationHash(c.combinationHash());
        outfits.save(o);
        for (OutfitEngine.Item item : c.items()) {
            Garment g = byId.get(item.id());
            o.addItem(g, g.getCategory().getSlot(), g.getCategory().getLayerLevel());
        }
        return o;
    }

    /** Combinaciones que el usuario rechazó en los últimos 30 días (aunque el outfit ya se haya borrado). */
    private Set<String> rejectedHashes(Long userId) {
        Instant since = Instant.now(clock).minus(REJECTION_MEMORY);
        Set<String> hashes = new HashSet<>(outfits.findHashes(userId, OutfitStatus.DISCARDED, since));
        feedbacks.findByUserIdAndTypeInAndCreatedAtAfter(userId, EnumSet.of(FeedbackType.DISLIKE, FeedbackType.DISCARD), since)
                .forEach(f -> {
                    Object hash = f.getFeatures().get("combinationHash");
                    if (hash != null) hashes.add(hash.toString());
                });
        return hashes;
    }

    private User user(String userPublicId) {
        return users.findByPublicId(userPublicId).orElseThrow(() -> new NotFoundException("user.notFound"));
    }

    private Outfit findOwned(User user, String outfitId) {
        return outfits.findByPublicIdAndUser_Id(outfitId, user.getId())
                .orElseThrow(() -> new NotFoundException("outfit.notFound"));
    }
}
