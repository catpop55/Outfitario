package com.outfitario.wardrobe;

import com.outfitario.common.PageResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentUpdateRequest;
import com.outfitario.wardrobe.GarmentDtos.WornRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/garments")
@RequiredArgsConstructor
public class GarmentController {

    private final GarmentService garmentService;

    /** status admite varios valores (?status=ACTIVE,DRAFT). Sin él, todo el armario salvo las candidatas de tienda. */
    @GetMapping
    public PageResponse<GarmentResponse> list(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(required = false) List<GarmentStatus> status,
                                              @RequestParam(required = false) String category,
                                              @PageableDefault(size = 30, sort = "createdAt", direction = Sort.Direction.DESC)
                                              Pageable pageable) {
        return garmentService.list(jwt.getSubject(), status, category, pageable);
    }

    /** Alta con foto (multipart, campo "photo"): devuelve 201 con el borrador y los datos sugeridos. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GarmentResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestPart("photo") MultipartFile photo) throws IOException {
        GarmentResponse created = garmentService.create(jwt.getSubject(), photo.getBytes());
        return ResponseEntity.created(URI.create("/api/v1/garments/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public GarmentResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return garmentService.get(jwt.getSubject(), id);
    }

    @PatchMapping("/{id}")
    public GarmentResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                  @Valid @RequestBody GarmentUpdateRequest request) {
        return garmentService.update(jwt.getSubject(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        garmentService.delete(jwt.getSubject(), id);
        return ResponseEntity.noContent().build();
    }

    /** Quita el fondo a la foto (o lo vuelve a intentar). 503 si el servicio de imágenes no responde. */
    @PostMapping("/{id}/cutout")
    public GarmentResponse removeBackground(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return garmentService.removeBackground(jwt.getSubject(), id);
    }

    /** Vuelve a la foto original, con su fondo. */
    @DeleteMapping("/{id}/cutout")
    public GarmentResponse restoreOriginalPhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return garmentService.restoreOriginalPhoto(jwt.getSubject(), id);
    }

    /** «Me la he puesto»: suma un uso (el motor favorece rotar el armario). */
    @PostMapping("/{id}/worn")
    public GarmentResponse markWorn(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                    @RequestBody(required = false) WornRequest request) {
        return garmentService.markWorn(jwt.getSubject(), id, request == null ? null : request.date());
    }
}
