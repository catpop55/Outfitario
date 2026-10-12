package com.outfitario.integration.imaging;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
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
 *  - genera la miniatura para las rejillas.
 */
@Component
public class ImageProcessor {

    public static final int MAX_BYTES = 10 * 1024 * 1024;
    public static final int MAX_SIDE = 2048;
    public static final int THUMB_SIDE = 400;
    private static final int MAX_PIXELS = 40_000_000;   // evita «bombas» de descompresión

    public record ProcessedImage(byte[] jpeg, int width, int height) {}

    public ProcessedImage normalize(byte[] upload) {
        return resize(validate(upload), MAX_SIDE, 0.85);
    }

    public ProcessedImage thumbnail(byte[] upload) {
        return resize(validate(upload), THUMB_SIDE, 0.80);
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
