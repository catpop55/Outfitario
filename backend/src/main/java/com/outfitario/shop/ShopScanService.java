package com.outfitario.shop;

import com.outfitario.catalog.EssentialItem;
import com.outfitario.catalog.EssentialItemRepository;
import com.outfitario.catalog.PatternRepository;
import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import com.outfitario.insights.InsightsService;
import com.outfitario.outfit.OutfitMapper;
import com.outfitario.outfit.OutfitSimulator;
import com.outfitario.outfit.OutfitSimulator.Simulation;
import com.outfitario.outfit.OutfitSimulator.Snapshot;
import com.outfitario.recommendation.OutfitEngine;
import com.outfitario.recommendation.OutfitEngine.Candidate;
import com.outfitario.shop.ShopScan.Decision;
import com.outfitario.shop.ShopScan.Verdict;
import com.outfitario.shop.ShopScanDtos.ShopOutfit;
import com.outfitario.shop.ShopScanDtos.ShopScanResponse;
import com.outfitario.user.FashionPreference;
import com.outfitario.user.User;
import com.outfitario.user.UserRepository;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentMapper;
import com.outfitario.wardrobe.GarmentRepository;
import com.outfitario.wardrobe.GarmentService;
import com.outfitario.wardrobe.GarmentSource;
import com.outfitario.wardrobe.GarmentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Modo tienda (CU-12, apartado 7.10): «¿me compro esta prenda?». Se guarda como candidata invisible, se simula en el
 * armario y se emite un veredicto con sus motivos a favor y en contra.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShopScanService {

    static final Duration LIFETIME = Duration.ofDays(30);

    private final ShopScanRepository scans;
    private final UserRepository users;
    private final GarmentService garmentService;
    private final GarmentRepository garments;
    private final PatternRepository patterns;
    private final EssentialItemRepository essentials;
    private final OutfitSimulator simulator;
    private final GarmentMapper garmentMapper;
    private final Clock clock;

    @Transactional
    public ShopScanResponse analyze(String userPublicId, byte[] photo, String categoryCode, BigDecimal price,
                                    String storeName, String patternCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            throw new DomainException("garment.categoryRequired");
        }
        User user = user(userPublicId);
        Garment candidate = garmentService.createFromPhoto(user, photo, GarmentStatus.CANDIDATE, GarmentSource.SHOP_SCAN, categoryCode);
        candidate.setPurchasePrice(price);
        if (patternCode != null && !patternCode.isBlank()) {
            candidate.setPattern(patterns.findByCode(patternCode).orElseThrow(() -> new DomainException("catalog.unknownCode")));
        }

        Snapshot snapshot = simulator.snapshot(user);
        Simulation sim = simulator.simulate(snapshot, OutfitMapper.toItem(candidate));
        double compatibility = round(sim.best().stream().mapToDouble(Candidate::score).average().orElse(0));
        // «Casi igual»: misma categoría, misma mezcla de colores y estampado de la misma intensidad.
        // «Parecido»: misma categoría y colores cercanos. Se enseñan los dos, primero los casi iguales.
        List<Garment> twins = snapshot.garments().stream().filter(g -> isSimilar(g, candidate)).toList();
        List<Garment> alike = snapshot.garments().stream().filter(g -> !twins.contains(g) && isAlike(g, candidate)).toList();
        List<Garment> similar = new ArrayList<>(twins);
        similar.addAll(alike);
        boolean duplicate = !twins.isEmpty();
        // Con una casi igual en el armario, los outfits que permitiría ya se pueden hacer con la tuya: no son nuevos
        int newOutfits = duplicate ? 0 : sim.newOutfits();
        Optional<EssentialItem> gap = coveredGap(snapshot.garments(), candidate, user.getFashionPreference());
        Double costPerUse = price == null ? null
                : round(price.doubleValue() / Math.min(60, 4 + 2 * newOutfits));   // usos al año estimados

        // Veredicto (tabla del apartado 7.10)
        Verdict verdict = newOutfits < 3 || compatibility < 55 || duplicate ? Verdict.NOT_RECOMMENDED
                : newOutfits >= 8 && compatibility >= 70 && alike.isEmpty() ? Verdict.RECOMMENDED
                : Verdict.CONSIDER;   // con algo parecido en el armario, como mucho «piénsatelo»

        List<String> pros = new ArrayList<>();
        List<String> cons = new ArrayList<>();
        if (duplicate) {
            cons.add("shop.duplicate:" + twins.size());
        } else {
            (newOutfits >= 3 ? pros : cons).add((newOutfits >= 3 ? "shop.newOutfits:" : "shop.fewOutfits:") + newOutfits);
        }
        if (compatibility >= 70) pros.add("shop.highCompatibility:" + Math.round(compatibility));
        if (compatibility < 55) cons.add("shop.lowCompatibility:" + Math.round(compatibility));
        gap.ifPresent(b -> pros.add("shop.coversGap:" + b.getCategory().getCode()
                + (b.getColor() == null ? "" : "+" + b.getColor().getCode())));
        if (!alike.isEmpty()) cons.add("shop.alike:" + alike.size());
        if (costPerUse != null && costPerUse <= 2) pros.add("shop.lowCostPerUse:" + costPerUse);
        if (costPerUse != null && costPerUse >= 6) cons.add("shop.highCostPerUse:" + costPerUse);

        Map<Long, Garment> byId = new HashMap<>();
        snapshot.garments().forEach(g -> byId.put(g.getId(), g));
        byId.put(candidate.getId(), candidate);
        List<Map<String, Object>> outfits = sim.best().stream().limit(3).map(c -> {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("score", c.score());
            o.put("reasons", c.reasons());
            o.put("garments", c.items().stream().map(i -> byId.get(i.id()).getPublicId()).toList());
            return o;
        }).toList();

        Map<String, Object> analysis = new LinkedHashMap<>();
        analysis.put("pros", pros);
        analysis.put("cons", cons);
        analysis.put("coversGap", gap.map(EssentialItem::getCode).orElse(null));
        analysis.put("similar", similar.stream().map(Garment::getPublicId).toList());
        analysis.put("outfits", outfits);
        analysis.put("costPerUse", costPerUse);
        analysis.put("algorithmVersion", OutfitEngine.VERSION);

        Instant now = Instant.now(clock);
        ShopScan scan = new ShopScan();
        scan.setUser(user);
        scan.setCandidate(candidate);
        scan.setStoreName(storeName == null || storeName.isBlank() ? null : storeName.strip());
        scan.setPrice(price);
        scan.setCompatibilityScore(BigDecimal.valueOf(compatibility).setScale(2, RoundingMode.HALF_UP));
        scan.setNewOutfitsCount(newOutfits);
        scan.setSimilarGarmentsCount(twins.size());
        scan.setVerdict(verdict);
        scan.setAnalysis(analysis);
        scan.setCreatedAt(now);
        scan.setExpiresAt(now.plus(LIFETIME));
        scans.save(scan);
        return toResponse(scan, byId.values());
    }

    @Transactional(readOnly = true)
    public List<ShopScanResponse> history(String userPublicId) {
        User user = user(userPublicId);
        return scans.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream().limit(20)
                .map(s -> toResponse(s, referencedGarments(user, s)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ShopScanResponse get(String userPublicId, String scanId) {
        User user = user(userPublicId);
        ShopScan scan = findOwned(user, scanId);
        return toResponse(scan, referencedGarments(user, scan));
    }

    /** «La he comprado»: la candidata pasa al armario (RN-18). */
    @Transactional
    public ShopScanResponse purchase(String userPublicId, String scanId) {
        User user = user(userPublicId);
        ShopScan scan = findOwned(user, scanId);
        if (scan.getDecision() != Decision.UNDECIDED || scan.getCandidate() == null) {
            throw new DomainException("shop.alreadyDecided");
        }
        scan.getCandidate().purchase(Instant.now(clock));
        scan.setDecision(Decision.BOUGHT);
        return toResponse(scan, referencedGarments(user, scan));
    }

    /** Descartar: se borra el análisis y, si no se compró, también la foto de la prenda. */
    @Transactional
    public void discard(String userPublicId, String scanId) {
        User user = user(userPublicId);
        ShopScan scan = findOwned(user, scanId);
        Garment candidate = scan.getDecision() == Decision.BOUGHT ? null : scan.getCandidate();
        scans.delete(scan);
        if (candidate != null) {
            garmentService.delete(userPublicId, candidate.getPublicId());
        }
    }

    /** Limpieza nocturna: escaneos de más de 30 días que no acabaron en compra. */
    @Transactional
    public int deleteExpired(Instant now) {
        List<ShopScan> expired = scans.findByExpiresAtBeforeAndDecisionIn(now, EnumSet.of(Decision.UNDECIDED, Decision.DISCARDED));
        for (ShopScan scan : expired) {
            Garment candidate = scan.getCandidate();
            String owner = scan.getUser().getPublicId();
            scans.delete(scan);
            if (candidate != null && candidate.getStatus() == GarmentStatus.CANDIDATE) {
                garmentService.delete(owner, candidate.getPublicId());
            }
        }
        return expired.size();
    }

    // ------------------------------------------------------------------

    /** Casi igual: misma categoría, misma mezcla de colores (distancia < 10) y estampado de la misma intensidad. */
    static boolean isSimilar(Garment g, Garment candidate) {
        int boldness = g.getPattern() == null ? 0 : g.getPattern().getBoldness();
        int candidateBoldness = candidate.getPattern() == null ? 0 : candidate.getPattern().getBoldness();
        return g.getCategory().getId().equals(candidate.getCategory().getId())
                && boldness == candidateBoldness
                && InsightsService.paletteDistance(g, candidate) < InsightsService.SAME_COLOR_DELTA_E;
    }

    /** Parecido: misma categoría y colores cercanos (distancia < 20), aunque cambie el estampado. */
    static boolean isAlike(Garment g, Garment candidate) {
        return g.getCategory().getId().equals(candidate.getCategory().getId())
                && InsightsService.paletteDistance(g, candidate) < InsightsService.ALIKE_PALETTE_DELTA_E;
    }

    /** ¿Coincide con un básico que el usuario aún no tiene? (categoría + color) */
    private Optional<EssentialItem> coveredGap(List<Garment> wardrobe, Garment candidate, FashionPreference preference) {
        return essentials.findByActiveTrue().stream()
                .filter(b -> b.getCategory().getId().equals(candidate.getCategory().getId()))
                .filter(b -> b.getColor() == null || InsightsService.hasColor(candidate, b.getColor()))
                .filter(b -> InsightsService.suits(b, preference))
                .filter(b -> !InsightsService.owns(wardrobe, b))
                .min(Comparator.comparingInt(EssentialItem::getPriority));
    }

    @SuppressWarnings("unchecked")
    private List<Garment> referencedGarments(User user, ShopScan scan) {
        Set<String> ids = new HashSet<>();
        Map<String, Object> a = scan.getAnalysis() == null ? Map.of() : scan.getAnalysis();
        ids.addAll((List<String>) a.getOrDefault("similar", List.of()));
        for (Map<String, Object> o : (List<Map<String, Object>>) a.getOrDefault("outfits", List.of())) {
            ids.addAll((List<String>) o.getOrDefault("garments", List.of()));
        }
        List<Garment> found = new ArrayList<>(ids.isEmpty() ? List.of() : garments.findByUser_IdAndPublicIdIn(user.getId(), ids));
        if (scan.getCandidate() != null) found.add(scan.getCandidate());
        return found;
    }

    @SuppressWarnings("unchecked")
    private ShopScanResponse toResponse(ShopScan scan, Collection<Garment> known) {
        Map<String, Garment> byPublicId = known.stream()
                .collect(Collectors.toMap(Garment::getPublicId, Function.identity(), (x, y) -> x));
        Map<String, Object> a = scan.getAnalysis() == null ? Map.of() : scan.getAnalysis();
        List<GarmentResponse> similar = ((List<String>) a.getOrDefault("similar", List.of())).stream()
                .map(byPublicId::get).filter(Objects::nonNull).map(garmentMapper::toResponse).toList();
        List<ShopOutfit> outfits = ((List<Map<String, Object>>) a.getOrDefault("outfits", List.of())).stream()
                .map(o -> {
                    List<GarmentResponse> pieces = ((List<String>) o.get("garments")).stream()
                            .map(byPublicId::get).filter(Objects::nonNull).map(garmentMapper::toResponse).toList();
                    return new ShopOutfit(((Number) o.get("score")).doubleValue(), (List<String>) o.get("reasons"), pieces);
                })
                .toList();
        Object cost = a.get("costPerUse");
        return new ShopScanResponse(scan.getPublicId(),
                scan.getCandidate() == null ? null : garmentMapper.toResponse(scan.getCandidate()),
                scan.getPrice(), scan.getStoreName(), scan.getVerdict(),
                scan.getCompatibilityScore() == null ? 0 : scan.getCompatibilityScore().doubleValue(),
                scan.getNewOutfitsCount(), cost == null ? null : ((Number) cost).doubleValue(), similar,
                (String) a.get("coversGap"), (List<String>) a.getOrDefault("pros", List.of()),
                (List<String>) a.getOrDefault("cons", List.of()), outfits, scan.getDecision(),
                scan.getCreatedAt(), scan.getExpiresAt());
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private User user(String userPublicId) {
        return users.findByPublicId(userPublicId).orElseThrow(() -> new NotFoundException("user.notFound"));
    }

    private ShopScan findOwned(User user, String scanId) {
        return scans.findByPublicIdAndUser_Id(scanId, user.getId())
                .orElseThrow(() -> new NotFoundException("shop.notFound"));
    }
}
