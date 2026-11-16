package com.outfitario.privacy;

import com.outfitario.auth.TokenService;
import com.outfitario.user.UserRepository;
import com.outfitario.user.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Exportar los datos y darse de baja (RF-08, RF-09, RF-47, RN-12). Todo se deshace al acabar cada test. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PrivacyApiTest {

    private static final String PASSWORD = "me gusta el café con leche";

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;
    @Autowired
    AccountDeletionService accountDeletion;
    @Autowired
    JdbcTemplate jdbc;

    private String bearer(String email) {
        return "Bearer " + tokens.issue(users.findByEmailIgnoreCase(email).orElseThrow()).value();
    }

    private String newUser() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"baja@ejemplo.test","password":"%s","displayName":"Bea","birthDate":"1997-09-03",
                         "fashionPreference":"BOTH","acceptTerms":true,"acceptPrivacy":true}""".formatted(PASSWORD)))
                .andExpect(status().isCreated());
        return bearer("baja@ejemplo.test");
    }

    @Test
    void laExportacionEsUnZipConTodosLosDatosYSinLaContraseña() throws Exception {
        // La demo puede tener ya exportaciones hechas desde el navegador: se cuenta la diferencia
        Long demoId = users.findByEmailIgnoreCase("demo@outfitario.test").orElseThrow().getId();
        String exports = """
                SELECT COUNT(*) FROM gdpr_requests
                WHERE user_id = ? AND request_type = 'PORTABILITY' AND status = 'COMPLETED'""";
        int before = jdbc.queryForObject(exports, Integer.class, demoId);

        byte[] zip = mvc.perform(post("/api/v1/me/export").header("Authorization", bearer("demo@outfitario.test")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andReturn().getResponse().getContentAsByteArray();

        Map<String, String> files = unzip(zip);
        assertThat(files).containsKeys("LEEME.txt", "datos.json");
        String data = files.get("datos.json");
        assertThat(data).contains("\"cuenta\"", "\"prendas\"", "\"outfits\"", "\"consentimientos\"",
                "demo@outfitario.test");
        assertThat(data).doesNotContain("password_hash", "$2b$");

        // Queda constancia de que se atendió el derecho de portabilidad
        assertThat(jdbc.queryForObject(exports, Integer.class, demoId)).isEqualTo(before + 1);
    }

    @Test
    void sinSesionNoSePuedeExportar() throws Exception {
        mvc.perform(post("/api/v1/me/export")).andExpect(status().isUnauthorized());
    }

    @Test
    void laBajaPideLaContraseñaYSePuedeCancelarDentroDelPlazo() throws Exception {
        String token = newUser();

        mvc.perform(delete("/api/v1/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"no es esta\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("auth.wrongPassword"));

        mvc.perform(delete("/api/v1/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_DELETION"))
                .andExpect(jsonPath("$.deletionScheduledAt").isNotEmpty());

        // Durante el plazo puede entrar (para poder cancelar la baja)
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"baja@ejemplo.test\",\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/me/cancel-deletion").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.deletionScheduledAt").doesNotExist());

        mvc.perform(post("/api/v1/me/cancel-deletion").header("Authorization", token))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("account.notPendingDeletion"));
    }

    @Test
    void pasadosLos14DiasLaCuentaSeBorraYSoloQuedaLaPruebaDeQueSeAtendio() throws Exception {
        String token = newUser();
        mvc.perform(delete("/api/v1/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isOk());
        Long id = users.findByEmailIgnoreCase("baja@ejemplo.test").orElseThrow().getId();

        // A los 13 días todavía no toca
        assertThat(accountDeletion.dueForPurge(Instant.now().plus(java.time.Duration.ofDays(13)))).doesNotContain(id);

        // A los 15 días, sí
        assertThat(accountDeletion.dueForPurge(Instant.now().plus(java.time.Duration.ofDays(15)))).contains(id);
        accountDeletion.purge(id);

        assertThat(users.findById(id)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_consents WHERE user_id = ?", Integer.class, id)).isZero();
        Map<String, Object> request = jdbc.queryForMap("""
                SELECT user_id, status, email_hash FROM gdpr_requests
                WHERE request_type = 'ERASURE' ORDER BY id DESC LIMIT 1""");
        assertThat(request.get("user_id")).isNull();
        assertThat(request.get("status")).isEqualTo("COMPLETED");
        assertThat((String) request.get("email_hash")).hasSize(64).doesNotContain("@");
    }

    @Test
    void unaCuentaActivaNuncaSeBorra() throws Exception {
        newUser();
        Long id = users.findByEmailIgnoreCase("baja@ejemplo.test").orElseThrow().getId();
        accountDeletion.purge(id);
        assertThat(users.findById(id)).get().extracting("status").isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void conLaBajaPendienteSoloSePuedeVerElPerfilExportarYCancelar() throws Exception {
        String token = newUser();
        mvc.perform(delete("/api/v1/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isOk());

        // El mismo token sigue siendo válido, pero ya no sirve para usar el resto de la app
        mvc.perform(get("/api/v1/garments").header("Authorization", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.messageKey").value("account.pendingDeletion"));
        mvc.perform(post("/api/v1/outfits/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"occasionCode\":\"CASUAL_DAY\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/me/export").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/catalog/categories").header("Authorization", token)).andExpect(status().isOk());

        // Al cancelar la baja vuelve a poder usarlo todo
        mvc.perform(post("/api/v1/me/cancel-deletion").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/garments").header("Authorization", token)).andExpect(status().isOk());
    }

    @Test
    void unaCuentaSuspendidaOBorradaNoPuedeSeguirUsandoUnTokenQueAunNoHaCaducado() throws Exception {
        String token = newUser();
        mvc.perform(get("/api/v1/garments").header("Authorization", token)).andExpect(status().isOk());

        jdbc.update("UPDATE users SET status = 'SUSPENDED' WHERE email = 'baja@ejemplo.test'");
        mvc.perform(get("/api/v1/garments").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.messageKey").value("auth.sessionEnded"));

        jdbc.update("DELETE FROM users WHERE email = 'baja@ejemplo.test'");
        mvc.perform(get("/api/v1/me").header("Authorization", token)).andExpect(status().isUnauthorized());
    }

    private static Map<String, String> unzip(byte[] zip) throws Exception {
        Map<String, String> files = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                files.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return files;
    }
}
