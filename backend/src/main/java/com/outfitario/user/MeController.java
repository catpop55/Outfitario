package com.outfitario.user;

import com.outfitario.auth.PasswordPolicy;
import com.outfitario.privacy.AccountDeletionService;
import com.outfitario.privacy.DataExportService;
import com.outfitario.user.MeService.MeResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MeController {

    private final MeService meService;
    private final DataExportService dataExport;
    private final AccountDeletionService accountDeletion;

    public record DeleteAccountRequest(@NotBlank @Size(max = PasswordPolicy.MAX_LENGTH) String password) {}

    public record UpdateMeRequest(@Size(max = 60) String displayName, FashionPreference fashionPreference) {}

    public record ConsentRequest(@NotNull Boolean granted) {}

    public record ChangePasswordRequest(@NotBlank @Size(max = PasswordPolicy.MAX_LENGTH) String currentPassword,
                                        @NotBlank @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH)
                                        String newPassword) {}

    @GetMapping
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return meService.me(jwt.getSubject());
    }

    @PatchMapping
    public MeResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateMeRequest request) {
        return meService.update(jwt.getSubject(), request.displayName(), request.fashionPreference());
    }

    @PutMapping("/consents/{type}")
    public MeResponse setConsent(@AuthenticationPrincipal Jwt jwt, @PathVariable ConsentType type,
                                 @Valid @RequestBody ConsentRequest request,
                                 @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        return meService.setConsent(jwt.getSubject(), type, request.granted(), userAgent);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        meService.changePassword(jwt.getSubject(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    /** Descarga un ZIP con todos los datos personales y las fotos (RGPD, arts. 15 y 20). */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt jwt) {
        DataExportService.Export export = dataExport.export(jwt.getSubject());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.fileName()).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(export.zip());
    }

    /** Pide la baja (confirmando la contraseña). Hay 14 días para cancelarla. */
    @DeleteMapping
    public MeResponse requestDeletion(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteAccountRequest request) {
        accountDeletion.requestDeletion(jwt.getSubject(), request.password());
        return meService.me(jwt.getSubject());
    }

    @PostMapping("/cancel-deletion")
    public MeResponse cancelDeletion(@AuthenticationPrincipal Jwt jwt) {
        accountDeletion.cancelDeletion(jwt.getSubject());
        return meService.me(jwt.getSubject());
    }
}
