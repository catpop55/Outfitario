package com.outfitario.wardrobe;

import com.jayway.jsonpath.JsonPath;
import com.outfitario.auth.TokenService;
import com.outfitario.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Prueba de integración del armario contra la BD real (perfil dev). Cada test va en una transacción
 * que se deshace al terminar, así que los datos de demostración no cambian. Las fotos van a una carpeta temporal.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GarmentApiTest {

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
    @Autowired
    JdbcTemplate jdbc;

    String demo;
    String admin;

    @BeforeEach
    void tokens() {
        demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("demo@outfitario.test").orElseThrow()).value();
        admin = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("admin@outfitario.test").orElseThrow()).value();
    }

    @Test
    void cicloCompletoDeUnaPrendaConFoto() throws Exception {
        // 1. Alta con foto: borrador con el color detectado y sin tipo concreto (modo manual, sin IA)
        String created = mvc.perform(multipart("/api/v1/garments").file(photo()).header("Authorization", demo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.categoryConfirmed").value(false))
                .andExpect(jsonPath("$.colors[0].code").value("NAVY"))
                .andExpect(jsonPath("$.colors[0].primary").value(true))
                .andExpect(jsonPath("$.thumbnailUrl").isNotEmpty())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String id = JsonPath.read(created, "$.id");
        String thumbnailUrl = JsonPath.read(created, "$.thumbnailUrl");

        // 2. La miniatura se sirve con la URL firmada (sin JWT) y ya no lleva EXIF
        mvc.perform(get(URI.create(thumbnailUrl))).andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mvc.perform(get(URI.create(thumbnailUrl.replaceAll("sig=.*", "sig=falsa")))).andExpect(status().isForbidden());

        // 3. No se puede confirmar sin elegir el tipo de prenda
        mvc.perform(patch("/api/v1/garments/" + id).header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirm\":true}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("garment.categoryRequired"));

        // 4. Con tipo, nombre y colores corregidos se confirma y pasa al armario
        mvc.perform(patch("/api/v1/garments/" + id).header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryCode":"TSHIRT","name":"Camiseta de prueba","colorCodes":["NAVY","WHITE"],
                                 "styleCodes":["CASUAL"],"confirm":true}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.slot").value("TOP"))
                .andExpect(jsonPath("$.colors[0].percentage").value(60))
                .andExpect(jsonPath("$.colors[1].code").value("WHITE"))
                .andExpect(jsonPath("$.styles[0]").value("CASUAL"));

        // 5. Otro usuario no puede verla ni borrarla (404, no 403: ni siquiera sabe que existe)
        mvc.perform(get("/api/v1/garments/" + id).header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/garments/" + id).header("Authorization", admin)).andExpect(status().isNotFound());

        // 6. «Me la he puesto» y «a la lavadora»
        mvc.perform(post("/api/v1/garments/" + id + "/worn").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timesWorn").value(1))
                .andExpect(jsonPath("$.lastWornOn").isNotEmpty());
        mvc.perform(patch("/api/v1/garments/" + id).header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_LAUNDRY\"}"))
                .andExpect(jsonPath("$.status").value("IN_LAUNDRY"));

        // 7. Borrado
        mvc.perform(delete("/api/v1/garments/" + id).header("Authorization", demo)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/garments/" + id).header("Authorization", demo)).andExpect(status().isNotFound());
    }

    @Test
    void unFicheroQueNoEsUnaImagenSeRechazaCon400() throws Exception {
        MockMultipartFile fake = new MockMultipartFile("photo", "virus.jpg", "image/jpeg",
                "<?php echo 'hola'; ?>".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/v1/garments").file(fake).header("Authorization", demo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("image.unsupportedFormat"));
    }

    @Test
    void sinSesionNoSePuedeSubirNada() throws Exception {
        mvc.perform(multipart("/api/v1/garments").file(photo())).andExpect(status().isUnauthorized());
    }

    @Test
    void unCodigoDeCatalogoInventadoSeRechaza() throws Exception {
        int active = jdbc.queryForObject("""
                SELECT COUNT(*) FROM garments g JOIN users u ON u.id = g.user_id
                WHERE u.email = 'demo@outfitario.test' AND g.status IN ('ACTIVE')""", Integer.class);
        String list = mvc.perform(get("/api/v1/garments?status=ACTIVE").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(active))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String id = JsonPath.read(list, "$.content[0].id");

        mvc.perform(patch("/api/v1/garments/" + id).header("Authorization", demo)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"colorCodes\":[\"ARCOIRIS\"]}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.messageKey").value("catalog.unknownCode"));
    }

    /** Foto sintética: una prenda azul marino sobre una sábana blanca. */
    private static MockMultipartFile photo() throws Exception {
        BufferedImage img = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(0xF5F5F3));
        g.fillRect(0, 0, 600, 800);
        g.setColor(new java.awt.Color(0x1F2A44));
        g.fillRect(150, 160, 300, 480);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return new MockMultipartFile("photo", "camiseta.jpg", "image/jpeg", out.toByteArray());
    }
}
