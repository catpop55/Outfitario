package com.outfitario.auth;

import com.outfitario.common.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @ParameterizedTest
    @ValueSource(strings = {"corta123", "password1234", "PASSWORD1234", "123456789012", "abcdefghijkl",
            "aaaaaaaaaaaa", "abababababab", "987654321098"})
    void rechazaContraseñasCortasComunesOTriviales(String password) {
        assertThatThrownBy(() -> policy.check(password, "ana@ejemplo.es", "Ana"))
                .isInstanceOf(DomainException.class)
                .hasMessage("auth.weakPassword");
    }

    @Test
    void rechazaContraseñasQueContienenElEmailOElNombre() {
        assertThatThrownBy(() -> policy.check("marialopez2026!", "marialopez@ejemplo.es", "María"))
                .hasMessage("auth.passwordContainsPersonalData");
        assertThatThrownBy(() -> policy.check("soy Carlos Pérez!!", "cp@ejemplo.es", "Carlos Pérez"))
                .hasMessage("auth.passwordContainsPersonalData");
    }

    @Test
    void aceptaFrasesLargasSinReglasDeComposicion() {
        assertThatCode(() -> policy.check("me gusta el café con leche", "ana@ejemplo.es", "Ana")).doesNotThrowAnyException();
        assertThatCode(() -> policy.check("Tr3s-Tristes-Tigres", "ana@ejemplo.es", "Ana")).doesNotThrowAnyException();
    }
}
