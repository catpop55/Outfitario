package com.outfitario.auth;

import com.outfitario.user.FashionPreference;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "outfitario_rt";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService authService;
    private final RefreshTokenService refreshTokens;
    private final RegistrationService registration;
    private final PasswordResetService passwordReset;
    private final List<String> allowedOrigins;

    public AuthController(AuthService authService, RefreshTokenService refreshTokens, RegistrationService registration,
                          PasswordResetService passwordReset,
                          @Value("${outfitario.cors.allowed-origins}") List<String> allowedOrigins) {
        this.authService = authService;
        this.refreshTokens = refreshTokens;
        this.registration = registration;
        this.passwordReset = passwordReset;
        this.allowedOrigins = allowedOrigins;
    }

    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Size(max = 128) String password) {}

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}

    /** Términos y privacidad se aceptan de forma expresa; los consentimientos opcionales van aparte (RGPD). */
    public record RegisterRequest(@NotBlank @Email @Size(max = 254) String email,
                                  @NotBlank @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH) String password,
                                  @NotBlank @Size(max = 60) String displayName,
                                  @NotNull @Past LocalDate birthDate,
                                  @NotNull FashionPreference fashionPreference,
                                  @NotNull @AssertTrue Boolean acceptTerms,
                                  @NotNull @AssertTrue Boolean acceptPrivacy,
                                  Boolean consentAiAnalysis,
                                  Boolean consentPersonalization) {}

    public record RegisterResponse(boolean verificationRequired) {}

    public record VerifyEmailRequest(@NotBlank @Size(max = 100) String token) {}

    public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {}

    public record ResetPasswordRequest(@NotBlank @Size(max = 100) String token,
                                       @NotBlank @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH)
                                       String newPassword) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest r,
                                     @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        RegistrationService.RegisterResult result = registration.register(new RegistrationService.RegisterCommand(
                r.email(), r.password(), r.displayName(), r.birthDate(), r.fashionPreference(),
                Boolean.TRUE.equals(r.consentAiAnalysis()), Boolean.TRUE.equals(r.consentPersonalization()), userAgent));
        return new RegisterResponse(result.verificationRequired());
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        registration.verifyEmail(request.token());
        return ResponseEntity.noContent().build();
    }

    /** 202 siempre, exista o no la cuenta: así no se puede averiguar qué emails están registrados. */
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordReset.requestReset(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordReset.reset(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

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
