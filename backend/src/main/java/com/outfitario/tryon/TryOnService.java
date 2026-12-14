package com.outfitario.tryon;

import com.outfitario.catalog.Category;
import com.outfitario.catalog.Slot;
import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import com.outfitario.integration.storage.StorageService;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentImage;
import com.outfitario.wardrobe.GarmentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * Probador virtual (PROTOTIPO): viste un modelo ficticio con las fotos de las prendas del usuario, una pasada por
 * prenda, de dentro afuera. El resultado se guarda en el almacenamiento del usuario (se borra con su cuenta) y se
 * reutiliza si se pide exactamente lo mismo.
 */
@Service
@Slf4j
public class TryOnService {

    public static final int MAX_GARMENTS = 3;

    /** Qué sabe vestir el modelo de cada hueco; lo demás (zapatos, bolsos, complementos) se ignora. */
    private static final Map<Slot, String> CATEGORY = Map.of(
            Slot.ONE_PIECE, "one-pieces", Slot.BOTTOM, "bottoms",
            Slot.TOP, "tops", Slot.MIDLAYER, "tops", Slot.OUTERWEAR, "tops");
    /** Orden de vestir: primero lo de abajo, la camiseta antes que el jersey y el jersey antes que el abrigo. */
    private static final List<Slot> ORDER = List.of(Slot.ONE_PIECE, Slot.BOTTOM, Slot.TOP, Slot.MIDLAYER, Slot.OUTERWEAR);

    private final TryOnClient client;
    private final GarmentRepository garments;
    private final StorageService storage;
    private final TransactionTemplate readOnly;

    public TryOnService(TryOnClient client, GarmentRepository garments, StorageService storage,
                        PlatformTransactionManager tx) {
        this.client = client;
        this.garments = garments;
        this.storage = storage;
        this.readOnly = new TransactionTemplate(tx);
        this.readOnly.setReadOnly(true);
    }

    private record Piece(String id, Slot slot, byte[] photo) {}

    public byte[] tryOn(String userPublicId, TryOnRequest req) {
        // Las fotos se leen dentro de una transacción corta: la generación tarda y no debe tener la BD ocupada
        List<Piece> pieces = readOnly.execute(s -> load(userPublicId, req.garmentIds()));
        if (pieces.isEmpty()) throw new DomainException("tryon.nothingToWear");

        String photoType = req.flatLay() ? "flat-lay" : "model";
        String key = "users/" + userPublicId + "/tryon/" + hash(req.modelId(), pieces, photoType, req.seed()) + ".png";
        try {
            return storage.get(key);
        } catch (UncheckedIOException notCached) {
            // se genera
        }
        byte[] image = null;
        for (Piece p : pieces) {
            long t0 = System.currentTimeMillis();
            image = client.tryOn(req.modelId(), image, p.photo(), CATEGORY.get(p.slot()), photoType, req.seed());
            log.debug("Probador: prenda {} ({}) en {} ms", p.id(), p.slot(), System.currentTimeMillis() - t0);
        }
        storage.put(key, image, "image/png");
        return image;
    }

    private List<Piece> load(String userPublicId, List<String> ids) {
        List<Piece> out = new ArrayList<>();
        for (String id : ids.stream().distinct().limit(MAX_GARMENTS).toList()) {
            Garment g = garments.findByPublicIdAndUser_PublicId(id, userPublicId)
                    .orElseThrow(() -> new NotFoundException("garment.notFound"));
            Slot slot = slotOf(g.getCategory());
            if (slot == null || !CATEGORY.containsKey(slot)) continue;
            GarmentImage img = g.image(GarmentImage.ImageType.CUTOUT)
                    .or(() -> g.image(GarmentImage.ImageType.ORIGINAL))
                    .orElse(null);
            if (img == null) continue;
            out.add(new Piece(id, slot, storage.get(img.getStorageKey())));
        }
        out.sort(Comparator.comparingInt(p -> ORDER.indexOf(p.slot())));
        return out;
    }

    private static Slot slotOf(Category c) {
        for (Category k = c; k != null; k = k.getParent()) {
            if (k.getSlot() != null) return k.getSlot();
        }
        return null;
    }

    private static String hash(String modelId, List<Piece> pieces, String photoType, int seed) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update((modelId + "|" + photoType + "|" + seed).getBytes(StandardCharsets.UTF_8));
            for (Piece p : pieces) {
                md.update(p.id().getBytes(StandardCharsets.UTF_8));
                md.update(p.photo()); // si cambia la foto de la prenda, cambia el resultado
            }
            return HexFormat.of().formatHex(md.digest(), 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
