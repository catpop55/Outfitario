package com.outfitario.integration.mail;

/**
 * Puerto de envío de emails. En desarrollo no hay servidor de correo: la implementación por defecto
 * escribe el mensaje en el log. En producción se sustituye por un proveedor transaccional de la UE.
 */
public interface MailSender {

    void send(String to, String subject, String body);
}
