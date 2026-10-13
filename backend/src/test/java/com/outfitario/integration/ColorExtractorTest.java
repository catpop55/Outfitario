package com.outfitario.integration;

import com.outfitario.integration.imaging.ColorExtractor;
import com.outfitario.integration.imaging.ColorExtractor.ColorShare;
import com.outfitario.recommendation.ColorMath;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** La detección de colores ignora el fondo y encuentra los colores reales de la prenda. */
class ColorExtractorTest {

    private final ColorExtractor extractor = new ColorExtractor();

    @Test
    void ignoraElFondoBlancoYEncuentraElColorDeLaPrenda() throws Exception {
        byte[] photo = image(400, 500, new java.awt.Color(0xF4F4F2), g -> {
            g.setColor(new java.awt.Color(0x1F2A44));   // «camiseta» azul marino sobre una sábana blanca
            g.fillRect(100, 110, 200, 280);
        });

        List<ColorShare> colors = extractor.dominantColors(photo);

        assertThat(colors.get(0).share()).isGreaterThan(0.9);
        assertThat(deltaE(colors.get(0).hex(), "#1F2A44")).isLessThan(3);
    }

    @Test
    void detectaDosColoresConSuProporcion() throws Exception {
        byte[] photo = image(400, 400, java.awt.Color.WHITE, g -> {
            g.setColor(new java.awt.Color(0x7B1E30));   // granate (60 %)
            g.fillRect(80, 80, 144, 240);
            g.setColor(new java.awt.Color(0x1F2A44));   // marino (40 %)
            g.fillRect(224, 80, 96, 240);
        });

        List<ColorShare> colors = extractor.dominantColors(photo);

        assertThat(deltaE(colors.get(0).hex(), "#7B1E30")).isLessThan(3);
        assertThat(deltaE(colors.get(1).hex(), "#1F2A44")).isLessThan(3);
        assertThat(colors.get(0).share()).isBetween(0.5, 0.7);
    }

    @Test
    void unaPrendaDelMismoColorQueElFondoTambienSeDetecta() throws Exception {
        byte[] photo = image(300, 300, new java.awt.Color(0x8C8C8C), g -> { });

        List<ColorShare> colors = extractor.dominantColors(photo);

        assertThat(deltaE(colors.get(0).hex(), "#8C8C8C")).isLessThan(3);
    }

    private static double deltaE(String hex1, String hex2) {
        return ColorMath.deltaE2000(ColorMath.lab(hex1), ColorMath.lab(hex2));
    }

    private static byte[] image(int w, int h, java.awt.Color background,
                                java.util.function.Consumer<Graphics2D> draw) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, w, h);
        draw.accept(g);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);   // PNG sin pérdidas: los colores del test son exactos
        return out.toByteArray();
    }
}
