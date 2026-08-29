package com.physiocare.physiocare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Se lanza cuando se busca una entidad por ID (o por otra clave) y no existe.
 * Ej: ExpedienteClinicoService busca un expediente por idPaciente y no lo encuentra.
 */
@ResponseStatus(HttpStatus.NOT_FOUND) // Devuelve HTTP 404
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String mensaje) {
        super(mensaje);
    }

    public ResourceNotFoundException(String entidad, Object identificador) {
        super(entidad + " no encontrado con identificador: " + identificador);
    }
}