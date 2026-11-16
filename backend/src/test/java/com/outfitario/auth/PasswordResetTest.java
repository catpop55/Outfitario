package com.outfitario.auth;

import com.outfitario.integration.mail.MailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** «He olvidado mi contraseña» (RF-05): enlace por email, de un solo uso, que cierra las sesiones abiertas. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordResetTest {

    @TestConfiguration
    static class Inbox {
        static final List<String> MESSAGES = new ArrayList<>();

        @Bean
        @Primary
        MailSender capturingMailSender() {
            return (to, subject, body) -> MESSAGES.add(to + "|" + subject + "|" + body);
        }
    }

    private static final String OLD = "me gusta el café con leche";
    private static final String NEW = "una frase nueva y muy segura";

    @Autowired
    MockMvc mvc;

    @BeforeEach
    void registerUser() throws Exception {
        Inbox.MESSAGES.clear();
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"olvido@ejemplo.test","password":"%s","displayName":"Olga","birthDate":"1998-02-11",
                         "fashionPreference":"BOTH","acceptTerms":true,"acceptPrivacy":true}""".formatted(OLD)))
                .andExpect(status().isCreated());
    }

    @Test
    void conElEnlaceDelEmailSeCambiaLaContraseñaYElEnlaceSoloSirveUnaVez() throws Exception {
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"OLVIDO@ejemplo.test\"}"))
                .andExpect(status().isAccepted());

        assertThat(Inbox.MESSAGES).hasSize(1);
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(Inbox.MESSAGES.getFirst());
        assertThat(m.find()).isTrue();
        String reset = "{\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(m.group(1), NEW);

        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON).content(reset))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"olvido@ejemplo.test\",\"password\":\"%s\"}".formatted(NEW)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"olvido@ejemplo.test\",\"password\":\"%s\"}".formatted(OLD)))
                .andExpect(status().isUnauthorized());

        // El mismo enlace ya no vale
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON).content(reset))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.invalidToken"));
    }

    @Test
    void unEmailQueNoExisteRecibeLaMismaRespuestaPeroNoSeEnviaNada() throws Exception {
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nadie@ejemplo.test\"}"))
                .andExpect(status().isAccepted());
        assertThat(Inbox.MESSAGES).isEmpty();
    }

    @Test
    void alPedirOtroEnlaceElAnteriorDejaDeFuncionar() throws Exception {
        String request = "{\"email\":\"olvido@ejemplo.test\"}";
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON).content(request));
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON).content(request));
        assertThat(Inbox.MESSAGES).hasSize(2);

        Matcher first = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(Inbox.MESSAGES.getFirst());
        assertThat(first.find()).isTrue();
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(first.group(1), NEW)))
                .andExpect(status().is(422));
    }

    @Test
    void laContraseñaNuevaTambiénDebeSerSegura() throws Exception {
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"olvido@ejemplo.test\"}"));
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(Inbox.MESSAGES.getFirst());
        assertThat(m.find()).isTrue();
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"%s\",\"newPassword\":\"password1234\"}".formatted(m.group(1))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.weakPassword"));
    }
}
