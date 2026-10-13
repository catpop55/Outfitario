package com.outfitario.recommendation;

/**
 * Utilidades de color para el motor de outfits:
 *  - HSL: el tono (hue, 0-360°) sirve para clasificar armonías (análogo, complementario...).
 *  - CIELAB + CIEDE2000: distancia de color «como la percibe el ojo», para detectar prendas parecidas.
 */
public final class ColorMath {

    private ColorMath() {}

    public record Hsl(double hue, double saturation, double lightness) {}

    public record Lab(double l, double a, double b) {}

    public static int[] rgb(String hex) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        if (!h.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Color hexadecimal no válido: " + hex);
        }
        int v = Integer.parseInt(h, 16);
        return new int[]{(v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF};
    }

    public static Hsl hsl(String hex) {
        int[] c = rgb(hex);
        double r = c[0] / 255.0, g = c[1] / 255.0, b = c[2] / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double l = (max + min) / 2, d = max - min;
        if (d == 0) {
            return new Hsl(0, 0, l);
        }
        double s = d / (1 - Math.abs(2 * l - 1));
        double h;
        if (max == r) h = 60 * (((g - b) / d) % 6);
        else if (max == g) h = 60 * ((b - r) / d + 2);
        else h = 60 * ((r - g) / d + 4);
        return new Hsl(h < 0 ? h + 360 : h, s, l);
    }

    /** sRGB (D65) → CIELAB. */
    public static Lab lab(String hex) {
        int[] c = rgb(hex);
        return lab(c[0], c[1], c[2]);
    }

    /** sRGB (0-255 por canal) → CIELAB. */
    public static Lab lab(int red, int green, int blue) {
        double r = linear(red), g = linear(green), b = linear(blue);
        double x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047;
        double y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b);
        double z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) / 1.08883;
        double fx = f(x), fy = f(y), fz = f(z);
        return new Lab(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz));
    }

    /** Diferencia de tono en grados sobre la rueda (0-180). */
    public static double hueDistance(double h1, double h2) {
        double d = Math.abs(h1 - h2) % 360;
        return d > 180 ? 360 - d : d;
    }

    /** Distancia CIEDE2000 (Sharma, Wu y Dalal, 2005). Menos de ~2: casi indistinguibles; más de 10: claramente distintos. */
    public static double deltaE2000(Lab c1, Lab c2) {
        double c1ab = Math.hypot(c1.a(), c1.b()), c2ab = Math.hypot(c2.a(), c2.b());
        double cMean = (c1ab + c2ab) / 2;
        double g = 0.5 * (1 - Math.sqrt(Math.pow(cMean, 7) / (Math.pow(cMean, 7) + Math.pow(25, 7))));
        double a1p = (1 + g) * c1.a(), a2p = (1 + g) * c2.a();
        double c1p = Math.hypot(a1p, c1.b()), c2p = Math.hypot(a2p, c2.b());
        double h1p = hueAngle(c1.b(), a1p), h2p = hueAngle(c2.b(), a2p);

        double dLp = c2.l() - c1.l();
        double dCp = c2p - c1p;
        double dhp;
        if (c1p * c2p == 0) dhp = 0;
        else if (Math.abs(h2p - h1p) <= 180) dhp = h2p - h1p;
        else if (h2p - h1p > 180) dhp = h2p - h1p - 360;
        else dhp = h2p - h1p + 360;
        double dHp = 2 * Math.sqrt(c1p * c2p) * Math.sin(Math.toRadians(dhp / 2));

        double lMean = (c1.l() + c2.l()) / 2, cpMean = (c1p + c2p) / 2;
        double hpMean;
        if (c1p * c2p == 0) hpMean = h1p + h2p;
        else if (Math.abs(h1p - h2p) <= 180) hpMean = (h1p + h2p) / 2;
        else if (h1p + h2p < 360) hpMean = (h1p + h2p + 360) / 2;
        else hpMean = (h1p + h2p - 360) / 2;

        double t = 1 - 0.17 * Math.cos(Math.toRadians(hpMean - 30)) + 0.24 * Math.cos(Math.toRadians(2 * hpMean))
                + 0.32 * Math.cos(Math.toRadians(3 * hpMean + 6)) - 0.20 * Math.cos(Math.toRadians(4 * hpMean - 63));
        double dTheta = 30 * Math.exp(-Math.pow((hpMean - 275) / 25, 2));
        double rc = 2 * Math.sqrt(Math.pow(cpMean, 7) / (Math.pow(cpMean, 7) + Math.pow(25, 7)));
        double sl = 1 + (0.015 * Math.pow(lMean - 50, 2)) / Math.sqrt(20 + Math.pow(lMean - 50, 2));
        double sc = 1 + 0.045 * cpMean, sh = 1 + 0.015 * cpMean * t;
        double rt = -Math.sin(Math.toRadians(2 * dTheta)) * rc;

        return Math.sqrt(Math.pow(dLp / sl, 2) + Math.pow(dCp / sc, 2) + Math.pow(dHp / sh, 2)
                + rt * (dCp / sc) * (dHp / sh));
    }

    private static double hueAngle(double b, double ap) {
        if (b == 0 && ap == 0) return 0;
        double h = Math.toDegrees(Math.atan2(b, ap));
        return h < 0 ? h + 360 : h;
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double f(double t) {
        return t > 216.0 / 24389 ? Math.cbrt(t) : (24389.0 / 27 * t + 16) / 116;
    }
}
