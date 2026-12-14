package com.outfitario.common;

/**
 * Un servicio externo del que depende la acción (p. ej. el servicio de imágenes) no responde.
 * El mensaje es una clave i18n que el frontend traduce. Responde 503.
 */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String messageKey) {
        super(messageKey);
    }

    public ServiceUnavailableException(String messageKey, Throwable cause) {
        super(messageKey, cause);
    }
}
