package com.outfitario.wardrobe;

import com.outfitario.catalog.Category;
import com.outfitario.catalog.CategoryRepository;
import com.outfitario.catalog.Color;
import com.outfitario.catalog.ColorRepository;
import com.outfitario.catalog.MaterialRepository;
import com.outfitario.catalog.PatternRepository;
import com.outfitario.catalog.Style;
import com.outfitario.catalog.StyleRepository;
import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import com.outfitario.common.PageResponse;
import com.outfitario.common.ServiceUnavailableException;
import com.outfitario.config.TimeConfig;
import com.outfitario.integration.ai.GarmentAnalysis;
import com.outfitario.integration.ai.GarmentAnalyzer;
import com.outfitario.integration.imaging.BackgroundRemover;
import com.outfitario.integration.imaging.ColorExtractor;
import com.outfitario.integration.imaging.ImageProcessor;
import com.outfitario.integration.imaging.ImageProcessor.ProcessedImage;
import com.outfitario.integration.storage.StorageService;
import com.outfitario.outfit.OutfitRepository;
import com.outfitario.user.ConsentType;
import com.outfitario.user.User;
import com.outfitario.user.UserConsentRepository;
import com.outfitario.user.UserRepository;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentUpdateRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class GarmentService {

    /** Mientras el usuario no elige el tipo, el borrador queda en este grupo genérico. */
    private static final String PROVISIONAL_CATEGORY = "TOPS";
    /** Reparto por defecto cuando los colores se eligen a mano (principal, segundo, tercero). */
    private static final int[][] DEFAULT_SHARES = {{100}, {60, 40}, {55, 30, 15}};

    private final GarmentRepository garmentRepository;
    private final OutfitRepository outfitRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ColorRepository colorRepository;
    private final PatternRepository patternRepository;
    private final MaterialRepository materialRepository;
    private final StyleRepository styleRepository;
    private final UserConsentRepository consentRepository;
    private final ImageProcessor imageProcessor;
    private final BackgroundRemover backgroundRemover;
    private final ColorExtractor colorExtractor;
    private final ColorMatcher colorMatcher;
    private final GarmentAnalyzer analyzer;
    private final StorageService storage;
    private final GarmentMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<GarmentResponse> list(String userPublicId, Collection<GarmentStatus> statuses,
                                              String categoryCode, Pageable pageable) {
        // Por defecto todo menos las candidatas del modo tienda, que no forman parte del armario
        Collection<GarmentStatus> effective = statuses == null || statuses.isEmpty()
                ? EnumSet.complementOf(EnumSet.of(GarmentStatus.CANDIDATE))
                : statuses;
        return PageResponse.of(garmentRepository.search(userPublicId, effective, categoryCode, pageable)
                .map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public GarmentResponse get(String userPublicId, String garmentId) {
        return mapper.toResponse(findOwned(userPublicId, garmentId));
    }

    /**
     * Alta con foto (CU-06): valida y limpia la imagen, quita el fondo (si el servicio de imágenes responde),
     * genera la miniatura, detecta los colores en local,
     * pide sugerencias a la IA si está activada y hay consentimiento, y guarda la prenda como BORRADOR.
     */
    @Transactional
    public GarmentResponse create(String userPublicId, byte[] upload) {
        User user = userRepository.findByPublicId(userPublicId)
                .orElseThrow(() -> new NotFoundException("user.notFound"));
        return mapper.toResponse(createFromPhoto(user, upload, GarmentStatus.DRAFT, GarmentSource.PHOTO, null));
    }

    /**
     * Crea una prenda a partir de una foto. La usan el alta normal (borrador) y el modo tienda (candidata, con el
     * tipo de prenda que indica el usuario en categoryCode). Debe llamarse dentro de una transacción.
     */
    public Garment createFromPhoto(User user, byte[] upload, GarmentStatus status, GarmentSource source, String categoryCode) {
        ProcessedImage original = imageProcessor.normalize(upload);
        ProcessedImage thumbnail = imageProcessor.thumbnail(original.jpeg());
        Optional<Cutout> cutout = cutout(original.jpeg());

        Optional<GarmentAnalysis> ai = analyze(user, original.jpeg());
        if (ai.map(GarmentAnalysis::notAGarment).orElse(false)) {
            throw new DomainException("garment.notAGarment");
        }

        Garment g = new Garment();
        g.setPublicId(UUID.randomUUID().toString());
        g.setUser(user);
        g.setSource(source);
        g.setStatus(status);
        Category chosen = categoryCode == null ? null : categoryRepository.findByCode(categoryCode)
                .filter(c -> c.getParent() != null && c.isActive())
                .orElseThrow(() -> new DomainException("catalog.unknownCode"));
        Category aiCategory = chosen != null ? null : ai.map(GarmentAnalysis::categoryCode)
                .flatMap(categoryRepository::findByCode)
                .filter(c -> c.getParent() != null)
                .orElse(null);
        Category category = chosen != null ? chosen
                : aiCategory != null ? aiCategory
                : categoryRepository.findByCode(PROVISIONAL_CATEGORY).orElseThrow();
        g.setCategory(category);
        g.setFormality(ai.filter(a -> aiCategory != null).map(a -> clamp(a.formality())).orElse(category.getDefaultFormality()));
        g.setWarmth(ai.filter(a -> aiCategory != null).map(a -> clamp(a.warmth())).orElse(category.getDefaultWarmth()));
        g.setPattern(patternRepository.findByCode(ai.map(GarmentAnalysis::patternCode).orElse("SOLID"))
                .or(() -> patternRepository.findByCode("SOLID"))
                .orElse(null));
        g.setMaterial(ai.map(GarmentAnalysis::materialCode).flatMap(materialRepository::findByCode).orElse(null));
        g.replaceStyles(ai.map(a -> styleRepository.findByCodeIn(a.styleCodes())).orElse(List.of()));
        Set<Season> seasons = ai.map(a -> parseSeasons(a.seasons())).orElse(Set.of());
        g.replaceSeasons(seasons.isEmpty() ? EnumSet.allOf(Season.class) : seasons);
        ai.ifPresent(a -> {
            g.setAiAnalyzedAt(Instant.now(clock));
            g.setAiConfidence(BigDecimal.valueOf(Math.max(0, Math.min(1, a.confidence()))).setScale(3, RoundingMode.HALF_UP));
        });
        garmentRepository.save(g);

        List<Garment.ColorPart> aiColors = ai.map(a -> partsFromCodes(a.colorCodes(), g, false)).orElse(List.of());
        g.setColorComposition(!aiColors.isEmpty() ? aiColors
                : colorMatcher.match(colorExtractor.dominantColors(
                        cutout.map(c -> c.thumbnail().jpeg()).orElse(thumbnail.jpeg()))));   // sin fondo, colores más fiables

        String folder = folder(user.getPublicId(), g.getPublicId());
        storage.put(folder + "/original.jpg", original.jpeg(), "image/jpeg");
        storage.put(folder + "/thumbnail.jpg", thumbnail.jpeg(), "image/jpeg");
        deleteFilesIfRolledBack(folder);
        g.addImage(new GarmentImage(GarmentImage.ImageType.ORIGINAL, folder + "/original.jpg",
                original.width(), original.height(), original.jpeg().length));
        g.addImage(new GarmentImage(GarmentImage.ImageType.THUMBNAIL, folder + "/thumbnail.jpg",
                thumbnail.width(), thumbnail.height(), thumbnail.jpeg().length));
        cutout.ifPresent(c -> applyCutout(g, folder, c));
        log.debug("Prenda {} creada como {} (IA: {}, sin fondo: {})", g.getPublicId(), status, ai.isPresent(), cutout.isPresent());
        return g;
    }

    /** Quita el fondo a la foto de una prenda que ya existe (o lo vuelve a intentar). */
    @Transactional
    public GarmentResponse removeBackground(String userPublicId, String garmentId) {
        Garment g = findOwned(userPublicId, garmentId);
        GarmentImage original = g.image(GarmentImage.ImageType.ORIGINAL)
                .orElseThrow(() -> new DomainException("garment.noPhoto"));
        if (!backgroundRemover.isEnabled()) {
            throw new ServiceUnavailableException("garment.cutoutUnavailable");
        }
        Cutout c = cutout(storage.get(original.getStorageKey()))
                .orElseThrow(() -> new ServiceUnavailableException("garment.cutoutUnavailable"));
        applyCutout(g, folder(userPublicId, g.getPublicId()), c);
        return mapper.toResponse(g);
    }

    /** Vuelve a la foto original (con su fondo): para cuando el recorte ha salido mal. */
    @Transactional
    public GarmentResponse restoreOriginalPhoto(String userPublicId, String garmentId) {
        Garment g = findOwned(userPublicId, garmentId);
        GarmentImage original = g.image(GarmentImage.ImageType.ORIGINAL)
                .orElseThrow(() -> new DomainException("garment.noPhoto"));
        if (g.image(GarmentImage.ImageType.CUTOUT).isPresent()) {
            String folder = folder(userPublicId, g.getPublicId());
            ProcessedImage thumbnail = imageProcessor.thumbnail(storage.get(original.getStorageKey()));
            storage.put(folder + "/thumbnail.jpg", thumbnail.jpeg(), "image/jpeg");
            setImage(g, GarmentImage.ImageType.THUMBNAIL, folder + "/thumbnail.jpg", "image/jpeg", thumbnail);
            g.removeImage(GarmentImage.ImageType.CUTOUT);
            afterCommit(() -> {
                storage.delete(folder + "/cutout.png");
                storage.delete(folder + "/thumbnail-cutout.jpg");
            });
        }
        return mapper.toResponse(g);
    }

    /** La prenda sin fondo (PNG con transparencia) y su miniatura cuadrada sobre gris claro. */
    private record Cutout(ProcessedImage png, ProcessedImage thumbnail) {}

    private Optional<Cutout> cutout(byte[] photo) {
        try {
            return backgroundRemover.remove(photo)
                    .map(png -> new Cutout(imageProcessor.cutout(png), imageProcessor.cutoutThumbnail(png)));
        } catch (ImageProcessor.InvalidImageException e) {
            log.warn("El servicio de imágenes ha devuelto un recorte no válido: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Guarda el recorte y hace que la miniatura de la prenda sea la versión sin fondo. */
    private void applyCutout(Garment g, String folder, Cutout c) {
        storage.put(folder + "/cutout.png", c.png().jpeg(), "image/png");
        storage.put(folder + "/thumbnail-cutout.jpg", c.thumbnail().jpeg(), "image/jpeg");
        setImage(g, GarmentImage.ImageType.CUTOUT, folder + "/cutout.png", "image/png", c.png());
        setImage(g, GarmentImage.ImageType.THUMBNAIL, folder + "/thumbnail-cutout.jpg", "image/jpeg", c.thumbnail());
    }

    /**
     * Cambia el fichero de una imagen de la prenda o la añade. Se modifica la fila existente en vez de borrarla y
     * crear otra: Hibernate inserta antes de borrar y chocaría con la clave única (prenda, tipo).
     */
    private static void setImage(Garment g, GarmentImage.ImageType type, String key, String mime, ProcessedImage img) {
        Optional<GarmentImage> existing = g.image(type);
        if (existing.isPresent()) {
            GarmentImage i = existing.get();
            i.setStorageKey(key);
            i.setMimeType(mime);
            i.setWidthPx(img.width());
            i.setHeightPx(img.height());
            i.setSizeBytes(img.jpeg().length);
        } else {
            g.addImage(new GarmentImage(type, key, mime, img.width(), img.height(), img.jpeg().length));
        }
    }

    @Transactional
    public GarmentResponse update(String userPublicId, String garmentId, GarmentUpdateRequest req) {
        Garment g = findOwned(userPublicId, garmentId);
        if (req.name() != null) g.setName(blankToNull(req.name()));
        if (req.notes() != null) g.setNotes(blankToNull(req.notes()));
        if (req.categoryCode() != null) {
            g.setCategory(categoryRepository.findByCode(req.categoryCode())
                    .filter(c -> c.getParent() != null && c.isActive())
                    .orElseThrow(() -> new DomainException("catalog.unknownCode")));
        }
        if (req.patternCode() != null) {
            g.setPattern(req.patternCode().isBlank() ? null : patternRepository.findByCode(req.patternCode())
                    .orElseThrow(() -> new DomainException("catalog.unknownCode")));
        }
        if (req.materialCode() != null) {
            g.setMaterial(req.materialCode().isBlank() ? null : materialRepository.findByCode(req.materialCode())
                    .orElseThrow(() -> new DomainException("catalog.unknownCode")));
        }
        if (req.colorCodes() != null) g.setColorComposition(partsFromCodes(req.colorCodes(), g, true));
        if (req.styleCodes() != null) {
            List<Style> found = styleRepository.findByCodeIn(req.styleCodes());
            if (found.size() != req.styleCodes().size()) {
                throw new DomainException("catalog.unknownCode");
            }
            g.replaceStyles(found);
        }
        if (req.formality() != null) g.setFormality(req.formality());
        if (req.warmth() != null) g.setWarmth(req.warmth());
        if (req.favorite() != null) g.setFavorite(req.favorite());
        if (req.seasons() != null) g.replaceSeasons(req.seasons());
        if (req.status() != null) g.changeStatus(req.status());
        if (Boolean.TRUE.equals(req.confirm())) g.confirm(Instant.now(clock));
        return mapper.toResponse(g);   // los cambios se guardan al cerrar la transacción
    }

    /** Borra la prenda (y, por las claves foráneas, sus colores, estilos, temporadas e imágenes) y luego sus ficheros. */
    @Transactional
    public void delete(String userPublicId, String garmentId) {
        Garment g = findOwned(userPublicId, garmentId);
        String folder = folder(userPublicId, g.getPublicId());
        outfitRepository.deleteContainingGarment(g.getId());   // sin esta prenda esos outfits quedan incompletos
        garmentRepository.delete(g);
        afterCommit(() -> storage.deletePrefix(folder));
    }

    /** RN-10: los borradores que nadie terminó de revisar se borran (con sus fotos) pasados unos días. */
    @Transactional
    public int deleteStaleDrafts(Instant before) {
        List<Garment> stale = garmentRepository.findByStatusAndCreatedAtBefore(GarmentStatus.DRAFT, before);
        for (Garment g : stale) {
            String folder = folder(g.getUser().getPublicId(), g.getPublicId());
            garmentRepository.delete(g);
            afterCommit(() -> storage.deletePrefix(folder));
        }
        return stale.size();
    }

    @Transactional
    public GarmentResponse markWorn(String userPublicId, String garmentId, LocalDate date) {
        Garment g = findOwned(userPublicId, garmentId);
        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.USER_ZONE));
        LocalDate day = date == null ? today : date;
        if (day.isAfter(today)) {
            throw new DomainException("garment.wornInFuture");
        }
        if (g.getStatus() != GarmentStatus.ACTIVE && g.getStatus() != GarmentStatus.IN_LAUNDRY) {
            throw new DomainException("garment.notInWardrobe");
        }
        g.markWorn(day);
        return mapper.toResponse(g);
    }

    Garment findOwned(String userPublicId, String garmentId) {
        // 404 tanto si no existe como si es de otro usuario: no se revela su existencia
        return garmentRepository.findByPublicIdAndUser_PublicId(garmentId, userPublicId)
                .orElseThrow(() -> new NotFoundException("garment.notFound"));
    }

    /** La IA solo se usa si está configurada y el usuario dio su consentimiento; si falla, se sigue en modo manual. */
    private Optional<GarmentAnalysis> analyze(User user, byte[] jpeg) {
        if ("manual".equals(analyzer.provider())
                || !consentRepository.isGranted(user.getId(), ConsentType.AI_GARMENT_ANALYSIS)) {
            return Optional.empty();
        }
        try {
            return Optional.of(analyzer.analyze(jpeg));
        } catch (RuntimeException e) {
            log.warn("Análisis con IA no disponible, se continúa en modo manual: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Colores elegidos por códigos. Si son los mismos que ya tenía, en el mismo orden, se conservan sus porcentajes;
     * si no, se reparten por defecto. Con strict, un código desconocido es un error; sin él (IA) se ignora.
     */
    private List<Garment.ColorPart> partsFromCodes(List<String> codes, Garment g, boolean strict) {
        List<String> unique = new ArrayList<>(new LinkedHashSet<>(codes == null ? List.<String>of() : codes));
        List<Color> found = new ArrayList<>();
        for (String code : unique) {
            Optional<Color> c = colorRepository.findByCode(code);
            if (c.isEmpty() && strict) {
                throw new DomainException("catalog.unknownCode");
            }
            c.ifPresent(found::add);
        }
        if (found.size() > 3) {
            found = found.subList(0, 3);
        }
        List<String> current = g.getColors().stream()
                .sorted(Comparator.comparing(GarmentColor::isPrimary).reversed()
                        .thenComparing(Comparator.comparingInt(GarmentColor::getPercentage).reversed()))
                .map(c -> c.getColor().getCode())
                .toList();
        boolean unchanged = current.equals(found.stream().map(Color::getCode).toList());
        List<Garment.ColorPart> parts = new ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            Color color = found.get(i);
            Optional<GarmentColor> existing = g.getColors().stream()
                    .filter(c -> Objects.equals(c.getColor().getId(), color.getId()))
                    .findFirst();
            int percentage = unchanged ? existing.map(GarmentColor::getPercentage).orElse(100)
                    : DEFAULT_SHARES[found.size() - 1][i];
            parts.add(new Garment.ColorPart(color, percentage, existing.map(GarmentColor::getDetectedHex).orElse(null)));
        }
        return parts;
    }

    private static Set<Season> parseSeasons(List<String> codes) {
        Set<Season> seasons = EnumSet.noneOf(Season.class);
        if (codes != null) {
            for (String code : codes) {
                try {
                    seasons.add(Season.valueOf(code));
                } catch (IllegalArgumentException ignored) {
                    // la IA ha devuelto un valor fuera del catálogo: se ignora
                }
            }
        }
        return seasons;
    }

    private static String folder(String userPublicId, String garmentPublicId) {
        return "users/" + userPublicId + "/garments/" + garmentPublicId;
    }

    private static int clamp(int value) {
        return Math.max(1, Math.min(5, value));
    }

    private static String blankToNull(String value) {
        String s = value.strip();
        return s.isEmpty() ? null : s;
    }

    /** Si la transacción falla después de guardar los ficheros, se borran para no dejar imágenes huérfanas. */
    private void deleteFilesIfRolledBack(String folder) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    storage.deletePrefix(folder);
                }
            }
        });
    }

    private static void afterCommit(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
