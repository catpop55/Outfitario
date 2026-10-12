package com.outfitario.common;

/** Recurso inexistente o ajeno. El mensaje es una clave i18n, no un texto para el usuario. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String messageKey) {
        super(messageKey);
    }
}
