package com.outfitario.common;

/**
 * Se incumple una regla de negocio (p. ej. confirmar una prenda sin tipo concreto).
 * El mensaje es una clave i18n que el frontend traduce. Responde 422.
 */
public class DomainException extends IllegalStateException {
    public DomainException(String messageKey) {
        super(messageKey);
    }
}
