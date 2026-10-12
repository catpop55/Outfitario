package com.outfitario.integration.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * URLs firmadas para las imágenes privadas. Una etiqueta <img> no puede enviar el JWT,
 * así que la URL lleva una firma HMAC de (clave + caducidad). Sin firma válida o caducada → 403.
 */
@Component
public class SignedUrlService {

    private final byte[] secret;
    private final Clock clock;

    public SignedUrlService(@Value("${outfitario.security.jwt-secret}") String base64Secret, Clock clock) {
        // Clave derivada (no se reutiliza tal cual la del JWT)
        this.secret = hmac(Base64.getDecoder().decode(base64Secret), "outfitario-media-v1".getBytes(StandardCharsets.UTF_8));
        this.clock = clock;
    }

    public String sign(String key, Duration ttl) {
        long exp = Instant.now(clock).plus(ttl).getEpochSecond();
        return "/api/v1/media?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                + "&exp=" + exp + "&sig=" + signature(key, exp);
    }

    public boolean isValid(String key, long exp, String sig) {
        if (sig == null || Instant.now(clock).getEpochSecond() > exp) {
            return false;
        }
        // Comparación en tiempo constante para no filtrar información por el tiempo de respuesta
        return MessageDigest.isEqual(signature(key, exp).getBytes(StandardCharsets.US_ASCII),
                sig.getBytes(StandardCharsets.US_ASCII));
    }

    private String signature(String key, long exp) {
        byte[] mac = hmac(secret, (key + "|" + exp).getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(mac);
    }

    private static byte[] hmac(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
