package com.outfitario.auth;

import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Registro y perfil con la configuración de desarrollo (sin verificación por email). Todo se deshace al acabar. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegistrationApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;
    @Autowired
    JdbcTemplate jdbc;

    private static String body(String email, String password, LocalDate birthDate, boolean acceptTerms) {
        return """
                {"email":"%s","password":"%s","displayName":"Lucía","birthDate":"%s","fashionPreference":"BOTH",
                 "acceptTerms":%s,"acceptPrivacy":true,"consentAiAnalysis":true,"consentPersonalization":false}"""
                .formatted(email, password, birthDate, acceptTerms);
    }

    @Test
    void unAdultoSeRegistraYPuedeEntrarAlMomento() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("lucia@ejemplo.test", "me gusta el café con leche", LocalDate.of(2000, 3, 1), true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificationRequired").value(false));

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"LUCIA@ejemplo.test\",\"password\":\"me gusta el café con leche\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        String token = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("lucia@ejemplo.test").orElseThrow()).value();
        mvc.perform(get("/api/v1/me").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Lucía"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))
                .andExpect(jsonPath("$.stats.garments").value(0))
                .andExpect(jsonPath("$.consents.AI_GARMENT_ANALYSIS").value(true))
                .andExpect(jsonPath("$.consents.PERSONALIZATION").value(false));
    }

    @Test
    void unMenorDeEdadNoPuedeRegistrarse() throws Exception {
        LocalDate seventeen = LocalDate.now().minusYears(17);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("menor@ejemplo.test", "me gusta el café con leche", seventeen, true)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.underage"));
    }

    @Test
    void sinAceptarLosTerminosNoHayRegistro() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("x@ejemplo.test", "me gusta el café con leche", LocalDate.of(2000, 3, 1), false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("acceptTerms"));
    }

    @Test
    void unaContraseñaComunSeRechaza() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("x@ejemplo.test", "password1234", LocalDate.of(2000, 3, 1), true)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.weakPassword"));
    }

    @Test
    void unEmailYaRegistradoSeAvisa() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("demo@outfitario.test", "me gusta el café con leche", LocalDate.of(2000, 3, 1), true)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.emailTaken"));
    }

    @Test
    void elPerfilPermiteCambiarDatosConsentimientosYContraseña() throws Exception {
        String demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("demo@outfitario.test").orElseThrow()).value();

        // La cuenta demo cambia al usar la app: se compara con lo que hay en la BD, no con un número fijo
        int garments = jdbc.queryForObject("""
                SELECT COUNT(*) FROM garments g JOIN users u ON u.id = g.user_id
                WHERE u.email = 'demo@outfitario.test' AND g.status IN ('ACTIVE','IN_LAUNDRY')""", Integer.class);
        mvc.perform(get("/api/v1/me").header("Authorization", demo))
                .andExpect(jsonPath("$.stats.garments").value(garments))
                .andExpect(jsonPath("$.consents.AI_GARMENT_ANALYSIS").value(true));

        mvc.perform(patch("/api/v1/me").header("Authorization", demo).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"  Demo Renombrado \",\"fashionPreference\":\"MENSWEAR\"}"))
                .andExpect(jsonPath("$.displayName").value("Demo Renombrado"))
                .andExpect(jsonPath("$.fashionPreference").value("MENSWEAR"));

        mvc.perform(put("/api/v1/me/consents/AI_GARMENT_ANALYSIS").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"granted\":false}"))
                .andExpect(jsonPath("$.consents.AI_GARMENT_ANALYSIS").value(false));

        // Términos y privacidad no se retiran desde aquí (para eso está la baja de la cuenta)
        mvc.perform(put("/api/v1/me/consents/TERMS").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"granted\":false}"))
                .andExpect(status().is(422));

        mvc.perform(put("/api/v1/me/password").header("Authorization", demo).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"no-es-la-buena\",\"newPassword\":\"una frase nueva y larga\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.wrongPassword"));
    }
}
