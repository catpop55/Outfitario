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
    /** Sombra bajo la prenda recortada (como en una foto de producto): desplazamiento, difuminado y opacidad. */
    static final int SHADOW_OFFSET = 6;
    static final int SHADOW_BLUR = 7;
    static final float SHADOW_OPACITY = 0.20f;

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
     * las rejillas se vea completa aunque se recorte a cuadrado. Lleva una sombra suave debajo para que parezca una foto
     * de producto y no un recorte pegado (y para que las prendas blancas se separen del fondo).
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
            BufferedImage garment = new BufferedImage(THUMB_SIDE, THUMB_SIDE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gg = garment.createGraphics();
            try {
                gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                gg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                gg.drawImage(src, (THUMB_SIDE - w) / 2, (THUMB_SIDE - h) / 2, w, h, null);
            } finally {
                gg.dispose();
            }
            g.drawImage(shadowOf(garment), 0, SHADOW_OFFSET, null);
            g.drawImage(garment, 0, 0, null);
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

    /** La silueta de la prenda en negro semitransparente y difuminada (tres pasadas de media ≈ desenfoque gaussiano). */
    static BufferedImage shadowOf(BufferedImage garment) {
        int w = garment.getWidth(), h = garment.getHeight();
        float[] a = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                a[y * w + x] = (garment.getRGB(x, y) >>> 24) / 255f;
            }
        }
        for (int pass = 0; pass < 3; pass++) {
            a = boxBlur(a, w, h, SHADOW_BLUR, true);
            a = boxBlur(a, w, h, SHADOW_BLUR, false);
        }
        BufferedImage shadow = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < a.length; i++) {
            int alpha = Math.round(Math.min(1f, a[i]) * SHADOW_OPACITY * 255);
            shadow.setRGB(i % w, i / w, alpha << 24);
        }
        return shadow;
    }

    /** Media móvil de radio r en horizontal o en vertical (los bordes cuentan como transparentes). */
    private static float[] boxBlur(float[] src, int w, int h, int r, boolean horizontal) {
        float[] dst = new float[src.length];
        int len = horizontal ? w : h, lines = horizontal ? h : w;
        float norm = 1f / (2 * r + 1);
        for (int line = 0; line < lines; line++) {
            float sum = 0;
            for (int i = -r; i <= r; i++) sum += at(src, w, line, i, len, horizontal);
            for (int i = 0; i < len; i++) {
                int idx = horizontal ? line * w + i : i * w + line;
                dst[idx] = sum * norm;
                sum += at(src, w, line, i + r + 1, len, horizontal) - at(src, w, line, i - r, len, horizontal);
            }
        }
        return dst;
    }

    private static float at(float[] src, int w, int line, int i, int len, boolean horizontal) {
        if (i < 0 || i >= len) return 0;
        return horizontal ? src[line * w + i] : src[i * w + line];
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
