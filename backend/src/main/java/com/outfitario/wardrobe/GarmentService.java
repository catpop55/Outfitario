package com.outfitario.wardrobe;

import com.outfitario.common.NotFoundException;
import com.outfitario.common.PageResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GarmentService {

    private final GarmentRepository garmentRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<GarmentResponse> list(String userPublicId, GarmentStatus status,
                                              String categoryCode, Pageable pageable) {
        return PageResponse.of(garmentRepository.search(userPublicId, status, categoryCode, pageable)
                .map(GarmentResponse::from));
    }

    @Transactional(readOnly = true)
    public GarmentResponse get(String userPublicId, String garmentId) {
        return GarmentResponse.from(findOwned(userPublicId, garmentId));
    }

    @Transactional
    public GarmentResponse update(String userPublicId, String garmentId, GarmentUpdateRequest req) {
        Garment g = findOwned(userPublicId, garmentId);
        if (req.name() != null) g.setName(req.name().strip());
        if (req.notes() != null) g.setNotes(req.notes().strip());
        if (req.formality() != null) g.setFormality(req.formality());
        if (req.warmth() != null) g.setWarmth(req.warmth());
        if (req.favorite() != null) g.setFavorite(req.favorite());
        if (req.seasons() != null) {
            g.getSeasons().clear();
            g.getSeasons().addAll(req.seasons());
        }
        if (Boolean.TRUE.equals(req.confirm())) g.confirm(Instant.now(clock));
        return GarmentResponse.from(g);   // los cambios se guardan al cerrar la transacción
    }

    private Garment findOwned(String userPublicId, String garmentId) {
        // 404 tanto si no existe como si es de otro usuario: no se revela su existencia
        return garmentRepository.findByPublicIdAndUser_PublicId(garmentId, userPublicId)
                .orElseThrow(() -> new NotFoundException("garment.notFound"));
    }
}
