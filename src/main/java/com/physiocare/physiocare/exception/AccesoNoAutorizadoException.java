package com.physiocare.physiocare.exception;

/**
 * Se lanza cuando:
 *  - AuthService: las credenciales no coinciden, o el usuario está INACTIVO.
 *  - CitaService: un paciente intenta operar sobre una cita que no es suya
 *    (regla de autoservicio).
 */
public class AccesoNoAutorizadoException extends RuntimeException {

    public AccesoNoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}