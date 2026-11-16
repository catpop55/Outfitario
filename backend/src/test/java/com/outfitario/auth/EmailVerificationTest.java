package com.outfitario.auth;

import com.outfitario.integration.mail.MailSender;
import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Con la verificación por email activada (como en producción): la cuenta no entra hasta abrir el enlace. */
@SpringBootTest(properties = "outfitario.auth.email-verification=true")
@AutoConfigureMockMvc
@Transactional
class EmailVerificationTest {

    /** Sustituye el envío real por un buzón en memoria para leer el enlace desde el test. */
    @TestConfiguration
    static class Inbox {
        static final List<String> MESSAGES = new ArrayList<>();

        @Bean
        @Primary
        MailSender capturingMailSender() {
            return (to, subject, body) -> MESSAGES.add(to + "|" + subject + "|" + body);
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void laCuentaSeActivaConElEnlaceDelEmailYElEnlaceSoloSirveUnaVez() throws Exception {
        Inbox.MESSAGES.clear();
        String login = "{\"email\":\"marta@ejemplo.test\",\"password\":\"una frase segura de verdad\"}";

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"marta@ejemplo.test","password":"una frase segura de verdad","displayName":"Marta",
                         "birthDate":"1999-07-20","fashionPreference":"WOMENSWEAR","acceptTerms":true,"acceptPrivacy":true}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificationRequired").value(true));

        // Antes de verificar: mismo error que una contraseña incorrecta (no se revela que la cuenta existe)
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isUnauthorized());

        assertThat(Inbox.MESSAGES).hasSize(1);
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(Inbox.MESSAGES.get(0));
        assertThat(m.find()).isTrue();
        String token = m.group(1);

        mvc.perform(post("/api/v1/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.invalidToken"));
    }

    @Test
    void registrarseConUnEmailExistenteRespondeIgualQueUnAltaNueva() throws Exception {
        Inbox.MESSAGES.clear();
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"demo@outfitario.test","password":"una frase segura de verdad","displayName":"Otro",
                         "birthDate":"1990-01-01","fashionPreference":"BOTH","acceptTerms":true,"acceptPrivacy":true}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificationRequired").value(true));
        assertThat(Inbox.MESSAGES).singleElement().asString().contains("Ya tienes una cuenta", "demo@outfitario.test");
    }

    @Test
    void unaCuentaSinVerificarSeBorraALos7DiasYElEmailQuedaLibre() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"nunca@ejemplo.test","password":"una frase segura de verdad","displayName":"Nora",
                         "birthDate":"1999-07-20","fashionPreference":"BOTH","acceptTerms":true,"acceptPrivacy":true}"""))
                .andExpect(status().isCreated());
        String count = "SELECT COUNT(*) FROM users WHERE email = 'nunca@ejemplo.test'";

        // Con 6 días todavía no se borra
        jdbc.update("UPDATE users SET created_at = NOW(6) - INTERVAL 6 DAY WHERE email = 'nunca@ejemplo.test'");
        users.deleteUnverifiedCreatedBefore(java.time.Instant.now().minus(java.time.Duration.ofDays(7)));
        assertThat(jdbc.queryForObject(count, Integer.class)).isEqualTo(1);

        // Con 8 días, sí (y nunca se borra una cuenta activa, como la demo)
        jdbc.update("UPDATE users SET created_at = NOW(6) - INTERVAL 8 DAY WHERE email = 'nunca@ejemplo.test'");
        users.deleteUnverifiedCreatedBefore(java.time.Instant.now().minus(java.time.Duration.ofDays(7)));
        assertThat(jdbc.queryForObject(count, Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = 'demo@outfitario.test'", Integer.class))
                .isEqualTo(1);
    }
}
