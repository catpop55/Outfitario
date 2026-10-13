package com.outfitario.auth;

import com.outfitario.audit.AuditLog;
import com.outfitario.audit.AuditLogRepository;
import com.outfitario.common.DomainException;
import com.outfitario.config.TimeConfig;
import com.outfitario.integration.mail.MailSender;
import com.outfitario.legal.LegalDocument;
import com.outfitario.legal.LegalDocumentRepository;
import com.outfitario.user.ConsentType;
import com.outfitario.user.FashionPreference;
import com.outfitario.user.RoleRepository;
import com.outfitario.user.User;
import com.outfitario.user.UserConsent;
import com.outfitario.user.UserConsentRepository;
import com.outfitario.user.UserRepository;
import com.outfitario.user.UserStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

/**
 * Alta de cuentas (CU-01). Reglas: mayor de 18 años (RN-01), contraseña robusta, aceptación expresa de
 * términos y privacidad (se guarda qué versión se aceptó) y consentimientos opcionales separados (RGPD).
 */
@Service
public class RegistrationService {

    private static final Duration VERIFICATION_VALIDITY = Duration.ofHours(48);

    public record RegisterCommand(String email, String password, String displayName, LocalDate birthDate,
                                  FashionPreference fashionPreference, boolean aiAnalysis, boolean personalization,
                                  String userAgent) {}

    public record RegisterResult(boolean verificationRequired) {}

    private final UserRepository users;
    private final RoleRepository roles;
    private final UserConsentRepository consents;
    private final LegalDocumentRepository legalDocuments;
    private final AuditLogRepository auditLogs;
    private final VerificationTokenService verificationTokens;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final MailSender mail;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final boolean emailVerification;
    private final String frontendUrl;

    public RegistrationService(UserRepository users, RoleRepository roles, UserConsentRepository consents,
                               LegalDocumentRepository legalDocuments, AuditLogRepository auditLogs,
                               VerificationTokenService verificationTokens, PasswordPolicy passwordPolicy,
                               PasswordEncoder passwordEncoder, MailSender mail, JdbcTemplate jdbc, Clock clock,
                               @Value("${outfitario.auth.email-verification}") boolean emailVerification,
                               @Value("${outfitario.frontend-url}") String frontendUrl) {
        this.users = users;
        this.roles = roles;
        this.consents = consents;
        this.legalDocuments = legalDocuments;
        this.auditLogs = auditLogs;
        this.verificationTokens = verificationTokens;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.mail = mail;
        this.jdbc = jdbc;
        this.clock = clock;
        this.emailVerification = emailVerification;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public RegisterResult register(RegisterCommand cmd) {
        String email = cmd.email().strip().toLowerCase(Locale.ROOT);
        String displayName = cmd.displayName().strip();
        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.USER_ZONE));
        if (cmd.birthDate().isBefore(today.minusYears(120)) || cmd.birthDate().isAfter(today)) {
            throw new DomainException("auth.invalidBirthDate");
        }
        if (cmd.birthDate().plusYears(18).isAfter(today)) {
            throw new DomainException("auth.underage");
        }
        passwordPolicy.check(cmd.password(), email, displayName);

        if (users.findByEmailIgnoreCase(email).isPresent()) {
            if (!emailVerification) {
                // Sin verificación por email no hay otra forma de avisar al dueño real de la cuenta
                throw new DomainException("auth.emailTaken");
            }
            // Con verificación, la respuesta es idéntica a la de un alta nueva: no se revela qué emails existen
            mail.send(email, "Ya tienes una cuenta en Outfitario",
                    "Alguien ha intentado registrarse con tu email. Si has sido tú, inicia sesión en " + frontendUrl
                            + "/auth/login. Si no, puedes ignorar este mensaje.");
            return new RegisterResult(true);
        }

        Instant now = Instant.now(clock);
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(cmd.password()));
        user.setDisplayName(displayName);
        user.setBirthDate(cmd.birthDate());
        user.setFashionPreference(cmd.fashionPreference());
        user.setStatus(emailVerification ? UserStatus.PENDING_VERIFICATION : UserStatus.ACTIVE);
        user.getRoles().add(roles.findByName("ROLE_USER").orElseThrow());
        users.save(user);
        jdbc.update("INSERT INTO user_settings (user_id) VALUES (?)", user.getId());

        // Consentimientos: obligatorios con la versión exacta del texto aceptado; opcionales solo si se marcan
        saveConsent(user, ConsentType.TERMS, "TERMS", cmd.userAgent(), now);
        saveConsent(user, ConsentType.PRIVACY, "PRIVACY", cmd.userAgent(), now);
        if (cmd.aiAnalysis()) saveConsent(user, ConsentType.AI_GARMENT_ANALYSIS, "AI_NOTICE", cmd.userAgent(), now);
        if (cmd.personalization()) saveConsent(user, ConsentType.PERSONALIZATION, null, cmd.userAgent(), now);
        auditLogs.save(new AuditLog(user.getId(), "REGISTERED", Map.of("verification", emailVerification), now));

        if (emailVerification) {
            String token = verificationTokens.create(user, VerificationToken.Purpose.EMAIL_VERIFICATION, VERIFICATION_VALIDITY);
            mail.send(email, "Confirma tu email en Outfitario",
                    "Hola, " + displayName + ". Abre este enlace para activar tu cuenta (caduca en 48 horas):\n"
                            + frontendUrl + "/auth/verificar?token=" + token);
        }
        return new RegisterResult(emailVerification);
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        VerificationToken token = verificationTokens.consume(rawToken, VerificationToken.Purpose.EMAIL_VERIFICATION);
        User user = token.getUser();
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            user.setStatus(UserStatus.ACTIVE);
        }
        user.setEmailVerifiedAt(Instant.now(clock));
        auditLogs.save(new AuditLog(user.getId(), "EMAIL_VERIFIED", Map.of(), Instant.now(clock)));
    }

    private void saveConsent(User user, ConsentType type, String legalDocType, String userAgent, Instant now) {
        Long documentId = legalDocType == null ? null
                : legalDocuments.findFirstByDocTypeAndLocaleAndCurrentTrue(legalDocType, "es-ES")
                        .map(LegalDocument::getId)
                        .orElse(null);
        consents.save(new UserConsent(user.getId(), type, true, documentId, userAgent, now));
    }
}
