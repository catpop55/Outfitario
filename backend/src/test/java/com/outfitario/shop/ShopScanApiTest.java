package com.outfitario.shop;

import com.jayway.jsonpath.JsonPath;
import com.outfitario.auth.TokenService;
import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Modo tienda (apartado 7.10) con el armario de ejemplo (sql/example-wardrobe.sql). */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/sql/example-wardrobe.sql", config = @SqlConfig(encoding = "UTF-8"))
@Transactional
class ShopScanApiTest {

    @TempDir
    static Path uploads;

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("outfitario.storage.local-dir", () -> uploads.toString());
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;

    String demo;

    @BeforeEach
    void token() {
        demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("armario@outfitario.test").orElseThrow()).value();
    }

    private String scan(int rgb, String category, String price) throws Exception {
        return mvc.perform(multipart("/api/v1/shop-scans").file(photo(rgb))
                        .param("categoryCode", category).param("price", price).header("Authorization", demo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void unaCamisaCasiIgualAUnaQueYaTieneNoSeRecomienda() throws Exception {
        String body = scan(0xA9CBE8, "SHIRT", "39.95");   // celeste: ya tiene la camisa oxford azul claro

        assertThat(JsonPath.<String>read(body, "$.verdict")).isEqualTo("NOT_RECOMMENDED");
        assertThat(JsonPath.<Integer>read(body, "$.similar.length()")).isEqualTo(1);
        assertThat(JsonPath.<String>read(body, "$.similar[0].name")).isEqualTo("Camisa oxford azul claro");
        assertThat(JsonPath.<List<String>>read(body, "$.cons")).contains("shop.duplicate:1");
        // Los outfits que permitiría ya se pueden hacer con la camisa que tiene: no son nuevos
        assertThat(JsonPath.<Integer>read(body, "$.newOutfits")).isZero();
        assertThat(JsonPath.<String>read(body, "$.candidate.status")).isEqualTo("CANDIDATE");
    }

    @Test
    void unaCamisaBlancaCubreUnHuecoYSePuedeComprar() throws Exception {
        String body = scan(0xFFFFFF - 0x050505, "SHIRT", "29.90");   // blanco roto sobre fondo gris: cubre WHITE_SHIRT

        assertThat(JsonPath.<String>read(body, "$.coversGap")).isEqualTo("WHITE_SHIRT");
        assertThat(JsonPath.<Integer>read(body, "$.newOutfits")).isPositive();
        // Para qué es ideal (máx. 3, solo ocasiones de su formalidad), en vez del coste por puesta (interno)
        List<String> ideal = JsonPath.read(body, "$.idealFor");
        assertThat(ideal).isNotEmpty().hasSizeLessThanOrEqualTo(3);
        assertThat(JsonPath.<List<String>>read(body, "$.newOccasions")).isNotNull();
        assertThat(body).doesNotContain("costPerUse").doesNotContain("CostPerUse");
        assertThat(JsonPath.<String>read(body, "$.verdict")).isIn("RECOMMENDED", "CONSIDER");
        String id = JsonPath.read(body, "$.id");
        String candidate = JsonPath.read(body, "$.candidate.id");

        // Mientras no se compra, la candidata no aparece en el armario
        mvc.perform(get("/api/v1/garments?size=200").header("Authorization", demo))
                .andExpect(jsonPath("$.content[?(@.id == '" + candidate + "')]").isEmpty());

        mvc.perform(post("/api/v1/shop-scans/" + id + "/purchase").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("BOUGHT"))
                .andExpect(jsonPath("$.candidate.status").value("ACTIVE"))
                .andExpect(jsonPath("$.candidate.source").value("SHOP_SCAN"));
        mvc.perform(post("/api/v1/shop-scans/" + id + "/purchase").header("Authorization", demo))
                .andExpect(status().is(422));
    }

    @Test
    void unaAmericanaNoEsParaClaseNiParaLaPlaya() throws Exception {
        String body = scan(0x1F2A44, "BLAZER", "89");   // americana marino (formalidad 4)

        List<String> ideal = JsonPath.read(body, "$.idealFor");
        List<String> nuevas = JsonPath.read(body, "$.newOccasions");
        assertThat(ideal).doesNotContain("UNIVERSITY", "TRAVEL", "CASUAL_DAY", "BEACH", "SPORT");
        assertThat(nuevas).doesNotContain("UNIVERSITY", "TRAVEL", "CASUAL_DAY", "BEACH", "SPORT");
    }

    @Test
    void descartarBorraElEscaneoYLaFoto() throws Exception {
        String body = scan(0x2E8B57, "TSHIRT", "12");
        String id = JsonPath.read(body, "$.id");
        String candidate = JsonPath.read(body, "$.candidate.id");

        mvc.perform(get("/api/v1/shop-scans").header("Authorization", demo))
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(delete("/api/v1/shop-scans/" + id).header("Authorization", demo)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/shop-scans/" + id).header("Authorization", demo)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/garments/" + candidate).header("Authorization", demo)).andExpect(status().isNotFound());
    }

    @Test
    void sinIndicarQuéPrendaEsNoSeAnaliza() throws Exception {
        mvc.perform(multipart("/api/v1/shop-scans").file(photo(0x000000)).param("categoryCode", "")
                        .header("Authorization", demo))
                .andExpect(status().is(422));
    }

    /** Foto sintética: la prenda en el centro sobre un fondo gris claro. */
    private static MockMultipartFile photo(int rgb) throws Exception {
        BufferedImage img = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(0xB8B8B8));
        g.fillRect(0, 0, 600, 800);
        g.setColor(new java.awt.Color(rgb));
        g.fillRect(150, 160, 300, 480);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return new MockMultipartFile("photo", "tienda.png", "image/png", out.toByteArray());
    }
}
