package com.outfitario.insights;

import com.jayway.jsonpath.JsonPath;
import com.outfitario.auth.TokenService;
import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** «Qué me falta» con el armario de ejemplo (sql/example-wardrobe.sql) (apartado 7.9). */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/sql/example-wardrobe.sql", config = @SqlConfig(encoding = "UTF-8"))
@Transactional
class InsightsApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;
    @Autowired
    JdbcTemplate jdbc;

    String demo;

    @BeforeEach
    void token() {
        demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("armario@outfitario.test").orElseThrow()).value();
    }

    private List<String> gapCodes() throws Exception {
        String body = mvc.perform(get("/api/v1/insights/gaps").header("Authorization", demo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$[*].code");
    }

    @Test
    void proponeBasicosQueFaltanYNuncaLosQueYaTiene() throws Exception {
        List<String> codes = gapCodes();

        assertThat(codes).isNotEmpty().hasSizeLessThanOrEqualTo(5);
        // El armario de ejemplo ya tiene todo esto (misma categoría y mismo color)
        assertThat(codes).doesNotContain("WHITE_TSHIRT", "DARK_JEANS", "BEIGE_CHINOS", "NAVY_BLAZER",
                "WHITE_SNEAKERS", "BROWN_CHELSEA_BOOTS", "BROWN_BELT", "CAMEL_COAT", "DENIM_JACKET");
    }

    @Test
    void unBasicoDescartadoNoVuelveASalir() throws Exception {
        String first = gapCodes().get(0);

        mvc.perform(post("/api/v1/insights/gaps/" + first + "/dismiss").header("Authorization", demo))
                .andExpect(status().isNoContent());

        assertThat(gapCodes()).doesNotContain(first);
    }

    @Test
    void cadaHuecoIndicaCuantosOutfitsNuevosPermitiria() throws Exception {
        String body = mvc.perform(get("/api/v1/insights/gaps").header("Authorization", demo))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Integer> newOutfits = JsonPath.read(body, "$[*].newOutfits");
        List<Double> priorities = JsonPath.read(body, "$[*].priorityScore");

        assertThat(newOutfits).allMatch(n -> n >= 0 && n <= 50);
        assertThat(priorities).isSortedAccordingTo((a, b) -> Double.compare(b, a));   // de más a menos prioritario
    }

    @Test
    void ensenaOutfitsConElBasicoQueFaltaMarcandoLaPiezaQueNoTiene() throws Exception {
        String code = gapCodes().get(0);

        String body = mvc.perform(get("/api/v1/insights/gaps/" + code + "/outfits").header("Authorization", demo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Object> outfits = JsonPath.read(body, "$");
        assertThat(outfits).isNotEmpty().hasSizeLessThanOrEqualTo(5);
        for (int i = 0; i < outfits.size(); i++) {
            // En cada outfit, exactamente una pieza es el básico que falta y el resto son prendas del armario
            List<String> missing = JsonPath.read(body, "$[" + i + "].pieces[?(@.essentialCode != null)].essentialCode");
            List<String> owned = JsonPath.read(body, "$[" + i + "].pieces[?(@.garment != null)].garment.id");
            List<Object> pieces = JsonPath.read(body, "$[" + i + "].pieces");
            assertThat(missing).containsExactly(code);
            assertThat(owned).hasSize(pieces.size() - 1).doesNotContainNull();
        }
        List<Double> scores = JsonPath.read(body, "$[*].score");
        assertThat(scores).isSortedAccordingTo((a, b) -> Double.compare(b, a));

        mvc.perform(get("/api/v1/insights/gaps/NO_EXISTE/outfits").header("Authorization", demo))
                .andExpect(status().isNotFound());
    }

    @Test
    void sinCalzadoCadaOcasionSinCubrirDiceQueBasicoLaCubriria() throws Exception {
        // Se archiva todo el calzado del armario de ejemplo: sin zapatos no hay ningún outfit completo
        jdbc.update("""
                UPDATE garments g JOIN categories c ON c.id = g.category_id JOIN users u ON u.id = g.user_id
                SET g.status = 'ARCHIVED' WHERE u.email = 'armario@outfitario.test' AND c.slot = 'FOOTWEAR'""");

        String body = mvc.perform(get("/api/v1/insights/occasions").header("Authorization", demo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        List<Boolean> covered = JsonPath.read(body, "$[*].covered");
        assertThat(covered).containsOnly(false);
        List<String> casualSlot = JsonPath.read(body, "$[?(@.code == 'CASUAL_DAY')].missingBasic.slot");
        assertThat(casualSlot).containsExactly("FOOTWEAR");
        List<String> casualCode = JsonPath.read(body, "$[?(@.code == 'CASUAL_DAY')].missingBasic.code");
        assertThat(casualCode.get(0)).isNotBlank();
    }

    @Test
    void coberturaDeOcasionesYPrendasOlvidadas() throws Exception {
        mvc.perform(get("/api/v1/insights/occasions").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(13))
                .andExpect(jsonPath("$[?(@.code == 'CASUAL_DAY')].covered").value(true))
                // Lo que ya está cubierto no propone ningún básico
                .andExpect(jsonPath("$[?(@.code == 'CASUAL_DAY')].missingBasic").value(org.hamcrest.Matchers.contains((Object) null)));
        // Las prendas de ejemplo se crean en cada test: ninguna lleva 90 días sin usarse
        mvc.perform(get("/api/v1/insights/underused").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
