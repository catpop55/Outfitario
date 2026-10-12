package com.outfitario.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "outfitario_rt";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService authService;
    private final RefreshTokenService refreshTokens;
    private final List<String> allowedOrigins;

    public AuthController(AuthService authService, RefreshTokenService refreshTokens,
                          @Value("${outfitario.cors.allowed-origins}") List<String> allowedOrigins) {
        this.authService = authService;
        this.refreshTokens = refreshTokens;
        this.allowedOrigins = allowedOrigins;
    }

    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Size(max = 128) String password) {}

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request,
                                               @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        return withRefreshCookie(authService.login(request.email(), request.password(), userAgent));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
                                                 @RequestHeader(value = HttpHeaders.ORIGIN, required = false) String origin,
                                                 @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        checkOrigin(origin);
        if (refreshToken == null) {
            throw new BadCredentialsException("refresh.missing");
        }
        return withRefreshCookie(authService.refresh(refreshToken, userAgent));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
                                       @RequestHeader(value = HttpHeaders.ORIGIN, required = false) String origin) {
        checkOrigin(origin);
        if (refreshToken != null) {
            refreshTokens.revoke(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    private ResponseEntity<TokenResponse> withRefreshCookie(AuthService.LoginResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(result.refreshToken(), RefreshTokenService.VALIDITY).toString())
                .body(new TokenResponse(result.accessToken(), "Bearer", result.expiresInSeconds()));
    }

    /** HttpOnly: JavaScript no puede leerla · Secure: solo HTTPS (y localhost) · SameSite=Strict: no viaja desde otras webs. */
    private static ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }

    /** Defensa adicional contra CSRF en los endpoints que usan la cookie. */
    private void checkOrigin(String origin) {
        if (origin != null && !allowedOrigins.contains(origin)) {
            throw new AccessDeniedException("origin.notAllowed");
        }
    }
}
