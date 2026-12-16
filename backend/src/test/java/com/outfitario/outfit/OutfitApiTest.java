package com.outfitario.outfit;

import com.jayway.jsonpath.JsonPath;
import com.outfitario.auth.TokenService;
import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Outfits contra la BD real con el armario de ejemplo (sql/example-wardrobe.sql). Cada test se deshace al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/sql/example-wardrobe.sql", config = @SqlConfig(encoding = "UTF-8"))
@Transactional
class OutfitApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;
    @Autowired
    UserPreferenceRepository preferences;

    String demo;
    String admin;

    @BeforeEach
    void tokens() {
        demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("armario@outfitario.test").orElseThrow()).value();
        admin = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("admin@outfitario.test").orElseThrow()).value();
    }

    private String generate(String occasion) throws Exception {
        return mvc.perform(post("/api/v1/outfits/generate").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"occasionCode\":\"" + occasion + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void generaOutfitsCompletosConSuPuntuacionYSusMotivos() throws Exception {
        String body = generate("CASUAL_DAY");

        List<Object> outfits = JsonPath.read(body, "$.outfits");
        assertThat(outfits).hasSizeBetween(1, 5);
        assertThat(JsonPath.<List<String>>read(body, "$.outfits[0].garments[*].slot")).contains("FOOTWEAR");
        assertThat(JsonPath.<Double>read(body, "$.outfits[0].score")).isBetween(0.0, 100.0);
        assertThat(JsonPath.<List<String>>read(body, "$.outfits[0].reasons")).isNotEmpty();
        assertThat(JsonPath.<String>read(body, "$.outfits[0].status")).isEqualTo("SUGGESTED");
    }

    @Test
    void paraUnaEntrevistaSoloUsaPrendasArregladas() throws Exception {
        String body = generate("JOB_INTERVIEW");

        List<Integer> formality = JsonPath.read(body, "$.outfits[*].garments[?(@.slot != 'ACCESSORY' && @.slot != 'BAG')].formality");
        assertThat(formality).isNotEmpty().allMatch(f -> f >= 4);
    }

    @Test
    void valorarGuardarYPonerseUnOutfit() throws Exception {
        String body = generate("CASUAL_DAY");
        String first = JsonPath.read(body, "$.outfits[0].id");
        String second = JsonPath.read(body, "$.outfits[1].id");
        Long demoId = users.findByEmailIgnoreCase("armario@outfitario.test").orElseThrow().getId();
        int before = interactions(demoId);

        // Me gusta → el usuario consintió la personalización, así que se aprenden sus rasgos
        String liked = mvc.perform(post("/api/v1/outfits/" + first + "/feedback").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"LIKE\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        int wornBefore = JsonPath.read(liked, "$.garments[0].timesWorn");
        assertThat(interactions(demoId)).isGreaterThan(before);

        // Me lo pongo → pasa a guardados y suma un uso a cada prenda
        mvc.perform(post("/api/v1/outfits/" + first + "/feedback").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"WEAR\"}"))
                .andExpect(jsonPath("$.status").value("SAVED"))
                .andExpect(jsonPath("$.garments[0].timesWorn").value(wornBefore + 1));
        mvc.perform(get("/api/v1/outfits").header("Authorization", demo))
                .andExpect(jsonPath("$[?(@.id == '" + first + "')]").exists());

        // No me gusta (por los colores) → descartado y no se vuelve a proponer
        String rejected = mvc.perform(post("/api/v1/outfits/" + second + "/feedback").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"DISLIKE\",\"reason\":\"COLORS\"}"))
                .andExpect(jsonPath("$.status").value("DISCARDED"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> rejectedGarments = JsonPath.read(rejected, "$.garments[*].id");
        String again = generate("CASUAL_DAY");
        int count = JsonPath.read(again, "$.outfits.length()");
        for (int i = 0; i < count; i++) {
            List<String> ids = JsonPath.read(again, "$.outfits[" + i + "].garments[*].id");
            assertThat(ids.size() == rejectedGarments.size() && ids.containsAll(rejectedGarments)).isFalse();
        }

        // Otro usuario no puede ver ni valorar outfits ajenos
        mvc.perform(get("/api/v1/outfits/" + first).header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/outfits/" + first + "/feedback").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"LIKE\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unaOcasionInventadaSeRechaza() throws Exception {
        mvc.perform(post("/api/v1/outfits/generate").header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"occasionCode\":\"FIESTA_EN_MARTE\"}"))
                .andExpect(status().is(422));
    }

    @Test
    void sinPrendasSuficientesSeExplicaQueFalta() throws Exception {
        mvc.perform(post("/api/v1/outfits/generate").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"occasionCode\":\"CASUAL_DAY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outfits").isEmpty())
                .andExpect(jsonPath("$.missing").isNotEmpty());
    }

    private int interactions(Long userId) {
        return preferences.findByUserId(userId).stream().mapToInt(p -> p.getInteractions()).sum();
    }
}
