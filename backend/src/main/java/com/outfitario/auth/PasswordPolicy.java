package com.outfitario.auth;

import com.outfitario.common.DomainException;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Política de contraseñas (recomendaciones NIST SP 800-63B, apartado 9.4 de la documentación):
 *  - entre 12 y 128 caracteres, se admite cualquier carácter y frases; sin reglas de composición forzadas;
 *  - se rechazan las más comunes y filtradas (lista local: no se envían a ningún servicio externo);
 *  - se rechazan las que repiten un solo carácter, son una serie trivial o contienen el email o el nombre.
 */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 128;

    /** Contraseñas de 12 o más caracteres muy frecuentes en filtraciones públicas. */
    private static final Set<String> COMMON = Set.of(
            "123456789012", "1234567890123", "12345678901234", "123456789123", "012345678901",
            "111111111111", "000000000000", "123123123123", "121212121212", "987654321098",
            "qwertyuiopas", "qwerty123456", "qwertyqwerty", "1q2w3e4r5t6y", "1qaz2wsx3edc",
            "asdfghjklñ12", "asdfghjkl123", "zxcvbnm12345", "abcdefghijkl", "abc123abc123",
            "password1234", "password12345", "passwordpassword", "password123!", "iloveyou1234",
            "contraseña123", "contraseña1234", "contrasena123", "contrasena1234", "micontraseña",
            "administrador", "administrator", "superadmin123", "bienvenido123", "bienvenida123",
            "barcelona1234", "realmadrid123", "valencia12345", "teamo1234567", "tequiero1234",
            "outfitario123", "outfitario2026", "letmein12345", "welcome12345", "trustno1trustno1",
            "dragon123456", "monkey123456", "football1234", "baseball1234", "sunshine1234");

    public void check(String password, String email, String displayName) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new DomainException("auth.weakPassword");
        }
        String p = password.toLowerCase(Locale.ROOT);
        if (COMMON.contains(p) || p.chars().distinct().count() <= 2 || isSequence(p)) {
            throw new DomainException("auth.weakPassword");
        }
        String localPart = email == null ? "" : email.toLowerCase(Locale.ROOT).split("@")[0];
        if (localPart.length() >= 4 && p.contains(localPart)) {
            throw new DomainException("auth.passwordContainsPersonalData");
        }
        String name = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT).replace(" ", "");
        if (name.length() >= 4 && p.replace(" ", "").contains(name)) {
            throw new DomainException("auth.passwordContainsPersonalData");
        }
    }

    /** «abcdefghijkl», «123456789012», «987654321098»: cada carácter es el anterior ±1. */
    private static boolean isSequence(String p) {
        int up = 0, down = 0;
        for (int i = 1; i < p.length(); i++) {
            int diff = p.charAt(i) - p.charAt(i - 1);
            if (diff == 1 || diff == -9) up++;
            if (diff == -1 || diff == 9) down++;
        }
        return up >= p.length() - 2 || down >= p.length() - 2;
    }
}
