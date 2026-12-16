package com.outfitario.integration;

import com.outfitario.integration.imaging.ImageProcessor;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/** Miniatura de una prenda sin fondo: centrada sobre gris claro y con una sombra suave debajo. */
class ImageProcessorTest {

    private final ImageProcessor processor = new ImageProcessor();

    /** Una «camisa» blanca opaca de 200×300 en un PNG transparente. */
    private static byte[] whiteGarmentPng() throws IOException {
        BufferedImage img = new BufferedImage(200, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 200, 300);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static int luminance(BufferedImage img, int x, int y) {
        Color c = new Color(img.getRGB(x, y));
        return (c.getRed() + c.getGreen() + c.getBlue()) / 3;
    }

    @Test
    void laPrendaLlevaUnaSombraSuaveDebajoYLasEsquinasQuedanDelGrisDeFondo() throws IOException {
        var thumb = processor.cutoutThumbnail(whiteGarmentPng());
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(thumb.jpeg()));
        int background = luminance(img, 2, 2);
        int garment = luminance(img, 200, 200);

        // La prenda ocupa el 88 % del alto (352 px) y queda centrada: de y=24 a y=376
        int justBelow = luminance(img, 200, 381);
        int farBelow = luminance(img, 200, 398);

        assertThat(thumb.width()).isEqualTo(400);
        assertThat(background).isBetween(235, 252);               // el gris del armario (#F3F2F5)
        assertThat(garment).isGreaterThan(background);             // la prenda blanca se ve más clara que el fondo
        assertThat(justBelow).isLessThan(background - 8);         // sombra justo debajo de la prenda
        assertThat(farBelow).isGreaterThan(justBelow);             // que se va difuminando
        assertThat(luminance(img, 397, 397)).isBetween(background - 3, background + 3);   // sin sombra en las esquinas
    }
}
