package com.outfitario.integration;

import com.outfitario.integration.imaging.ImageProcessor;
import com.outfitario.integration.storage.LocalStorageService;
import com.outfitario.integration.storage.SignedUrlService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pruebas de las piezas que protegen las imágenes privadas. */
class MediaSecurityTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[48]);

    @Test
    void elAlmacenamientoRechazaPathTraversal(@TempDir Path dir) {
        LocalStorageService storage = new LocalStorageService(dir.toString());
        for (String malicious : new String[]{"../secreto.txt", "a/../../b", "/etc/passwd", "C:/Windows/win.ini", ""}) {
            assertThatThrownBy(() -> storage.put(malicious, new byte[]{1}, "image/jpeg"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        storage.put("users/u1/garments/g1/original.jpg", new byte[]{1, 2, 3}, "image/jpeg");
        assertThat(storage.get("users/u1/garments/g1/original.jpg")).containsExactly(1, 2, 3);
        storage.deletePrefix("users/u1");
        assertThat(dir.resolve("users/u1")).doesNotExist();
    }

    @Test
    void lasUrlFirmadasCaducanYNoSePuedenManipular() {
        Clock t0 = Clock.fixed(Instant.parse("2026-11-01T10:00:00Z"), ZoneOffset.UTC);
        SignedUrlService urls = new SignedUrlService(SECRET, t0);
        String url = urls.sign("users/u1/a.jpg", Duration.ofMinutes(10));
        long exp = Long.parseLong(url.replaceAll(".*exp=([0-9]+).*", "$1"));
        String sig = url.replaceAll(".*sig=", "");

        assertThat(urls.isValid("users/u1/a.jpg", exp, sig)).isTrue();
        assertThat(urls.isValid("users/u2/a.jpg", exp, sig)).isFalse();          // otra imagen
        assertThat(urls.isValid("users/u1/a.jpg", exp + 3600, sig)).isFalse();   // alarga la caducidad

        SignedUrlService later = new SignedUrlService(SECRET, Clock.offset(t0, Duration.ofMinutes(11)));
        assertThat(later.isValid("users/u1/a.jpg", exp, sig)).isFalse();         // caducada
    }

    @Test
    void lasFotosSeRedimensionanYPierdenLosMetadatosExif() throws Exception {
        byte[] jpegWithExif = insertExif(jpeg(3000, 2000));
        assertThat(new String(jpegWithExif, StandardCharsets.ISO_8859_1)).contains("Exif");

        ImageProcessor.ProcessedImage out = new ImageProcessor().normalize(jpegWithExif);

        assertThat(out.width()).isEqualTo(2048);
        assertThat(out.height()).isEqualTo(1365);
        assertThat(new String(out.jpeg(), StandardCharsets.ISO_8859_1)).doesNotContain("Exif");
        assertThat(new ImageProcessor().thumbnail(jpegWithExif).width()).isEqualTo(400);
    }

    @Test
    void unFicheroQueNoEsUnaImagenSeRechaza() {
        byte[] fake = "<?php echo 'hola'; ?>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> new ImageProcessor().normalize(fake))
                .isInstanceOf(ImageProcessor.InvalidImageException.class);
    }

    private static byte[] jpeg(int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }

    /** Inserta un segmento APP1 "Exif" mínimo justo después del marcador SOI del JPEG. */
    private static byte[] insertExif(byte[] jpeg) {
        byte[] tiff = {'I', 'I', 42, 0, 8, 0, 0, 0, 0, 0};                 // cabecera TIFF + IFD vacío
        byte[] payload = new byte[6 + tiff.length];
        System.arraycopy("Exif\0\0".getBytes(StandardCharsets.ISO_8859_1), 0, payload, 0, 6);
        System.arraycopy(tiff, 0, payload, 6, tiff.length);
        int len = payload.length + 2;
        byte[] out = new byte[jpeg.length + 4 + payload.length];
        out[0] = jpeg[0];
        out[1] = jpeg[1];                                                    // FF D8 (SOI)
        out[2] = (byte) 0xFF;
        out[3] = (byte) 0xE1;                                                // APP1
        out[4] = (byte) (len >> 8);
        out[5] = (byte) len;
        System.arraycopy(payload, 0, out, 6, payload.length);
        System.arraycopy(jpeg, 2, out, 6 + payload.length, jpeg.length - 2);
        return out;
    }
}
