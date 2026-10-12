package com.outfitario.common;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.Map;

/**
 * Errores en formato estándar RFC 9457 (application/problem+json).
 * Los errores de validación de Spring MVC los resuelve la clase padre con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /** 400 con la lista de campos erróneos para que el formulario los marque. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "validation", "error.validation");
        pd.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of("field", fe.getField(), "code", String.valueOf(fe.getCode())))
                .toList());
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "not-found", ex.getMessage());
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    ProblemDetail badCredentials() {
        // Mismo mensaje para email inexistente, contraseña errónea o cuenta sin verificar
        return problem(HttpStatus.UNAUTHORIZED, "invalid-credentials", "auth.invalidCredentials");
    }

    @ExceptionHandler(LockedException.class)
    ProblemDetail locked() {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "account-locked", "auth.temporarilyLocked");
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflict(IllegalStateException ex) {
        return problem(HttpStatus.CONFLICT, "conflict", "error.invalidState");
    }

    private static ProblemDetail problem(HttpStatus status, String type, String messageKey) {
        ProblemDetail pd = ProblemDetail.forStatus(status);
        pd.setType(URI.create("urn:outfitario:problem:" + type));
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("messageKey", messageKey);   // el frontend lo traduce con i18n
        return pd;
    }
}
