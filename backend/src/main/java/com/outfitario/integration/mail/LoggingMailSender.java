package com.outfitario.integration.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** «Envía» los emails escribiéndolos en el log (solo para desarrollo). El email del destinatario se enmascara. */
@Slf4j
@Component
public class LoggingMailSender implements MailSender {

    @Override
    public void send(String to, String subject, String body) {
        log.info("[EMAIL a {}] {}\n{}", mask(to), subject, body);
    }

    static String mask(String email) {
        int at = email.indexOf('@');
        return at <= 1 ? "***" + email.substring(Math.max(at, 0)) : email.charAt(0) + "***" + email.substring(at);
    }
}
