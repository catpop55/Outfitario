package com.outfitario.integration.imaging;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Valida y normaliza las fotos subidas:
 *  - comprueba que el contenido es de verdad una imagen (no se fía de la extensión ni del Content-Type),
 *  - limita tamaño y dimensiones,
 *  - corrige la orientación y RE-CODIFICA a JPEG: la imagen resultante no conserva los metadatos
 *    EXIF (modelo del móvil, fecha, ubicación GPS...),
 *  - genera la miniatura para las rejillas (también la de la prenda sin fondo).
 */
@Component
public class ImageProcessor {

    public static final int MAX_BYTES = 10 * 1024 * 1024;
    public static final int MAX_SIDE = 2048;
    public static final int THUMB_SIDE = 400;
    /** Fondo de las prendas recortadas: gris muy claro, para que también se vean las prendas blancas. */
    public static final Color CUTOUT_BACKGROUND = new Color(0xF3F2F5);
    private static final int MAX_PIXELS = 40_000_000;   // evita «bombas» de descompresión

    public record ProcessedImage(byte[] jpeg, int width, int height) {}

    public ProcessedImage normalize(byte[] upload) {
        return resize(validate(upload), MAX_SIDE, 0.85);
    }

    public ProcessedImage thumbnail(byte[] upload) {
        return resize(validate(upload), THUMB_SIDE, 0.80);
    }

    /** Medidas de una prenda ya recortada (PNG con transparencia que devuelve el servicio de imágenes). */
    public ProcessedImage cutout(byte[] png) {
        BufferedImage img = read(validate(png));
        return new ProcessedImage(png, img.getWidth(), img.getHeight());
    }

    /**
     * Miniatura cuadrada de la prenda sin fondo: la prenda entera, centrada sobre gris claro y con margen, para que en
     * las rejillas se vea completa aunque se recorte a cuadrado.
     */
    public ProcessedImage cutoutThumbnail(byte[] png) {
        BufferedImage src = read(validate(png));
        int inner = Math.round(THUMB_SIDE * 0.88f);
        double scale = Math.min(1.0 * inner / src.getWidth(), 1.0 * inner / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale)), h = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage canvas = new BufferedImage(THUMB_SIDE, THUMB_SIDE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        try {
            g.setColor(CUTOUT_BACKGROUND);
            g.fillRect(0, 0, THUMB_SIDE, THUMB_SIDE);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, (THUMB_SIDE - w) / 2, (THUMB_SIDE - h) / 2, w, h, null);
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Thumbnails.of(canvas).scale(1.0).outputFormat("jpg").outputQuality(0.85).toOutputStream(out);
            return new ProcessedImage(out.toByteArray(), THUMB_SIDE, THUMB_SIDE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage read(byte[] data) {
        try {
            return ImageIO.read(new ByteArrayInputStream(data));
        } catch (IOException e) {
            throw new InvalidImageException("image.unreadable");
        }
    }

    private byte[] validate(byte[] upload) {
        if (upload == null || upload.length == 0 || upload.length > MAX_BYTES) {
            throw new InvalidImageException("image.invalidSize");
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(upload));
            if (img == null) {
                throw new InvalidImageException("image.unsupportedFormat");
            }
            if ((long) img.getWidth() * img.getHeight() > MAX_PIXELS) {
                throw new InvalidImageException("image.tooLarge");
            }
            return upload;
        } catch (IOException e) {
            throw new InvalidImageException("image.unreadable");
        }
    }

    private ProcessedImage resize(byte[] upload, int maxSide, double quality) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BufferedImage result = Thumbnails.of(new ByteArrayInputStream(upload))
                    .size(maxSide, maxSide)          // mantiene la proporción y no amplía imágenes pequeñas
                    .useExifOrientation(true)        // fotos del móvil con la orientación correcta
                    .outputFormat("jpg")
                    .asBufferedImage();
            Thumbnails.of(result).scale(1.0).outputFormat("jpg").outputQuality(quality).toOutputStream(out);
            return new ProcessedImage(out.toByteArray(), result.getWidth(), result.getHeight());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static class InvalidImageException extends RuntimeException {
        public InvalidImageException(String messageKey) {
            super(messageKey);
        }
    }
}
