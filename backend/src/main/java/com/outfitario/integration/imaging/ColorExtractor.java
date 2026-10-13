package com.outfitario.integration.imaging;

import com.outfitario.recommendation.ColorMath;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Detecta los colores dominantes de una prenda en local (gratis, sin IA y sin enviar la foto a nadie):
 *  1. Toma muestras del marco de la foto para estimar el color del fondo (cama, suelo, pared...).
 *  2. Toma muestras de la zona central, donde suele estar la prenda, y descarta las que se parecen al fondo.
 *  3. Agrupa el resto con k-means en el espacio CIELAB (k = 4): cada grupo es un color de la prenda.
 * Devuelve los grupos ordenados por superficie, con su color medio en hex y su proporción (0-1).
 */
@Component
public class ColorExtractor {

    public record ColorShare(String hex, double share) {}

    private record Sample(int r, int g, int b, double[] lab) {}

    private static final int K = 4;
    private static final int MAX_ITERATIONS = 15;
    private static final double BACKGROUND_DELTA_E = 12;   // ΔE76: por debajo, el píxel «es fondo»
    private static final int SAMPLES = 6000;

    public List<ColorShare> dominantColors(byte[] image) {
        BufferedImage img;
        try {
            img = ImageIO.read(new ByteArrayInputStream(image));
        } catch (IOException e) {
            throw new ImageProcessor.InvalidImageException("image.unreadable");
        }
        if (img == null) {
            throw new ImageProcessor.InvalidImageException("image.unsupportedFormat");
        }
        int w = img.getWidth(), h = img.getHeight();
        List<Sample> frame = sample(img, 0, 0, w, h, SAMPLES, true);
        List<Sample> center = sample(img, (int) (w * 0.15), (int) (h * 0.15), (int) (w * 0.85), (int) (h * 0.85),
                SAMPLES, false);

        double[] background = median(frame);
        List<Sample> garment = center.stream().filter(s -> distance(s.lab(), background) >= BACKGROUND_DELTA_E).toList();
        if (garment.size() < center.size() * 0.15) {
            garment = center;   // la prenda es del color del fondo o la foto no tiene un fondo claro
        }
        return kMeans(garment);
    }

    /** Muestreo en rejilla; con frameOnly solo se toman los píxeles del marco exterior (6 % de cada lado). */
    private static List<Sample> sample(BufferedImage img, int x0, int y0, int x1, int y1, int target, boolean frameOnly) {
        int fw = Math.max(1, (int) (img.getWidth() * 0.06)), fh = Math.max(1, (int) (img.getHeight() * 0.06));
        long area = (long) (x1 - x0) * (y1 - y0);
        int step = Math.max(1, (int) Math.sqrt(area / (double) target));
        List<Sample> out = new ArrayList<>();
        for (int y = y0; y < y1; y += step) {
            for (int x = x0; x < x1; x += step) {
                if (frameOnly && x >= fw && x < img.getWidth() - fw && y >= fh && y < img.getHeight() - fh) {
                    continue;
                }
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
                ColorMath.Lab lab = ColorMath.lab(r, g, b);
                out.add(new Sample(r, g, b, new double[]{lab.l(), lab.a(), lab.b()}));
            }
        }
        return out;
    }

    private static double[] median(List<Sample> samples) {
        double[] m = new double[3];
        for (int c = 0; c < 3; c++) {
            final int channel = c;
            double[] values = samples.stream().mapToDouble(s -> s.lab()[channel]).sorted().toArray();
            m[c] = values[values.length / 2];
        }
        return m;
    }

    private static double distance(double[] p, double[] q) {
        double dl = p[0] - q[0], da = p[1] - q[1], db = p[2] - q[2];
        return Math.sqrt(dl * dl + da * da + db * db);
    }

    /** k-means con inicialización k-means++ y semilla fija: la misma foto da siempre el mismo resultado. */
    private static List<ColorShare> kMeans(List<Sample> samples) {
        Random random = new Random(42);
        List<double[]> centroids = new ArrayList<>();
        centroids.add(samples.get(random.nextInt(samples.size())).lab().clone());
        while (centroids.size() < Math.min(K, samples.size())) {
            double[] d2 = new double[samples.size()];
            double total = 0;
            for (int i = 0; i < samples.size(); i++) {
                double best = Double.MAX_VALUE;
                for (double[] c : centroids) {
                    best = Math.min(best, Math.pow(distance(samples.get(i).lab(), c), 2));
                }
                d2[i] = best;
                total += best;
            }
            if (total == 0) {
                break;   // todos los píxeles son iguales: un solo color
            }
            double pick = random.nextDouble() * total;
            int idx = 0;
            while (idx < d2.length - 1 && (pick -= d2[idx]) > 0) {
                idx++;
            }
            centroids.add(samples.get(idx).lab().clone());
        }

        int k = centroids.size();
        int[] assignment = new int[samples.size()];
        for (int it = 0; it < MAX_ITERATIONS; it++) {
            boolean changed = it == 0;
            for (int i = 0; i < samples.size(); i++) {
                int nearest = nearest(samples.get(i).lab(), centroids);
                if (assignment[i] != nearest) {
                    assignment[i] = nearest;
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
            double[][] sum = new double[k][3];
            int[] count = new int[k];
            for (int i = 0; i < samples.size(); i++) {
                double[] lab = samples.get(i).lab();
                for (int c = 0; c < 3; c++) sum[assignment[i]][c] += lab[c];
                count[assignment[i]]++;
            }
            for (int c = 0; c < k; c++) {
                if (count[c] > 0) {
                    centroids.set(c, new double[]{sum[c][0] / count[c], sum[c][1] / count[c], sum[c][2] / count[c]});
                }
            }
        }

        // Color de cada grupo = media RGB de sus píxeles (más fiel que convertir el centroide Lab de vuelta)
        long[][] rgb = new long[k][3];
        int[] count = new int[k];
        for (int i = 0; i < samples.size(); i++) {
            Sample s = samples.get(i);
            rgb[assignment[i]][0] += s.r();
            rgb[assignment[i]][1] += s.g();
            rgb[assignment[i]][2] += s.b();
            count[assignment[i]]++;
        }
        List<ColorShare> result = new ArrayList<>();
        for (int c = 0; c < k; c++) {
            if (count[c] == 0) continue;
            String hex = String.format("#%02X%02X%02X", rgb[c][0] / count[c], rgb[c][1] / count[c], rgb[c][2] / count[c]);
            result.add(new ColorShare(hex, count[c] / (double) samples.size()));
        }
        result.sort(Comparator.comparingDouble(ColorShare::share).reversed());
        return result;
    }

    private static int nearest(double[] lab, List<double[]> centroids) {
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int c = 0; c < centroids.size(); c++) {
            double d = distance(lab, centroids.get(c));
            if (d < bestDistance) {
                bestDistance = d;
                best = c;
            }
        }
        return best;
    }
}
