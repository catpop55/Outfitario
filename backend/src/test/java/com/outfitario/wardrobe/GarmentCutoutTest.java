package com.outfitario.wardrobe;

import com.jayway.jsonpath.JsonPath;
import com.outfitario.auth.TokenService;
import com.outfitario.integration.imaging.BackgroundRemover;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Quitar el fondo a las fotos de las prendas. El servicio de imágenes (Python) se simula: devuelve una prenda
 * recortada con fondo transparente, o nada si está apagado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GarmentCutoutTest {

    @TempDir
    static Path uploads;

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("outfitario.storage.local-dir", () -> uploads.toString());
    }

    @MockitoBean
    BackgroundRemover remover;

    @Autowired
    MockMvc mvc;
    @Autowired
    TokenService tokens;
    @Autowired
    UserRepository users;

    String demo;
    String admin;

    @BeforeEach
    void setUp() {
        demo = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("demo@outfitario.test").orElseThrow()).value();
        admin = "Bearer " + tokens.issue(users.findByEmailIgnoreCase("admin@outfitario.test").orElseThrow()).value();
        when(remover.isEnabled()).thenReturn(true);
    }

    @Test
    void alSubirLaFotoSeQuitaElFondoYLaMiniaturaEsLaPrendaRecortada() throws Exception {
        when(remover.remove(any())).thenReturn(Optional.of(cutoutPng()));

        String created = mvc.perform(multipart("/api/v1/garments").file(photo()).header("Authorization", demo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imageUrl").isNotEmpty())
                .andExpect(jsonPath("$.cutoutUrl").isNotEmpty())
                .andExpect(jsonPath("$.thumbnailUrl", containsString("thumbnail-cutout.jpg")))
                .andExpect(jsonPath("$.colors[0].code").value("NAVY"))   // los colores salen de la prenda, no del fondo
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        // La miniatura es cuadrada, con la prenda entera sobre gris claro
        BufferedImage thumb = read(JsonPath.read(created, "$.thumbnailUrl"));
        assertThat(thumb.getWidth()).isEqualTo(400);
        assertThat(thumb.getHeight()).isEqualTo(400);
        Color corner = new Color(thumb.getRGB(2, 2));
        assertThat(corner.getRed()).isBetween(235, 250);   // gris claro (JPEG: no exacto)
        assertThat(corner.getBlue()).isBetween(238, 252);
        assertThat(new Color(thumb.getRGB(200, 200)).getBlue()).isLessThan(100);   // en el centro, la prenda

        // El recorte se sirve como PNG con transparencia
        BufferedImage cutout = read(JsonPath.read(created, "$.cutoutUrl"));
        assertThat(cutout.getColorModel().hasAlpha()).isTrue();
    }

    @Test
    void sePuedeVolverALaFotoOriginalYQuitarElFondoOtraVez() throws Exception {
        when(remover.remove(any())).thenReturn(Optional.of(cutoutPng()));
        String id = upload();

        mvc.perform(delete("/api/v1/garments/" + id + "/cutout").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cutoutUrl").value(nullValue()))
                .andExpect(jsonPath("$.thumbnailUrl", containsString("%2Fthumbnail.jpg")));

        mvc.perform(post("/api/v1/garments/" + id + "/cutout").header("Authorization", demo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cutoutUrl").isNotEmpty())
                .andExpect(jsonPath("$.thumbnailUrl", containsString("thumbnail-cutout.jpg")));
    }

    @Test
    void siElServicioNoRespondeLaPrendaSeGuardaConSuFotoYQuitarElFondoDa503() throws Exception {
        when(remover.remove(any())).thenReturn(Optional.empty());
        String created = mvc.perform(multipart("/api/v1/garments").file(photo()).header("Authorization", demo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cutoutUrl").value(nullValue()))
                .andExpect(jsonPath("$.thumbnailUrl", containsString("%2Fthumbnail.jpg")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String id = JsonPath.read(created, "$.id");

        mvc.perform(post("/api/v1/garments/" + id + "/cutout").header("Authorization", demo))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("garment.cutoutUnavailable"));
    }

    @Test
    void otroUsuarioNoPuedeTocarElRecorte() throws Exception {
        when(remover.remove(any())).thenReturn(Optional.of(cutoutPng()));
        String id = upload();

        mvc.perform(post("/api/v1/garments/" + id + "/cutout").header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/garments/" + id + "/cutout").header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/garments/" + id + "/cutout")).andExpect(status().isUnauthorized());
    }

    private String upload() throws Exception {
        String created = mvc.perform(multipart("/api/v1/garments").file(photo()).header("Authorization", demo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(created, "$.id");
    }

    private BufferedImage read(String signedUrl) throws Exception {
        byte[] body = mvc.perform(get(URI.create(signedUrl))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        return ImageIO.read(new ByteArrayInputStream(body));
    }

    /** Foto sintética: prenda azul marino sobre una sábana blanca (la que «sube» el usuario). */
    private static MockMultipartFile photo() throws Exception {
        BufferedImage img = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0xF5F5F3));
        g.fillRect(0, 0, 600, 800);
        g.setColor(new Color(0x1F2A44));
        g.fillRect(150, 160, 300, 480);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return new MockMultipartFile("photo", "camiseta.jpg", "image/jpeg", out.toByteArray());
    }

    /** Lo que devolvería el servicio: la misma prenda recortada, alargada, con fondo transparente. */
    private static byte[] cutoutPng() throws Exception {
        BufferedImage img = new BufferedImage(320, 500, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x1F2A44));
        g.fillRect(10, 10, 300, 480);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
