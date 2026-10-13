package com.outfitario.insights;

import com.jayway.jsonpath.JsonPath;
import com.outfitario.auth.TokenService;
import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** «Qué me falta» con el armario de demostración (apartado 7.9). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InsightsApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;

    String demo;

    @BeforeEach
    void token() {
        demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("demo@outfitario.test").orElseThrow()).value();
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
        // El armario de demo ya tiene todo esto (misma categoría y mismo color)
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
    void coberturaDeOcasionesYPrendasOlvidadas() throws Exception {
        mvc.perform(get("/api/v1/insights/occasions").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(13))
                .andExpect(jsonPath("$[?(@.code == 'CASUAL_DAY')].covered").value(true));
        // Las prendas de demo se crearon hoy: ninguna lleva 90 días sin usarse
        mvc.perform(get("/api/v1/insights/underused").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
