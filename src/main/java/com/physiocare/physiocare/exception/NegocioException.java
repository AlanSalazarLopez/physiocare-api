package com.physiocare.physiocare.exception;

/**
 * Excepción "cajón de sastre" para reglas de negocio que no encajan en
 * las anteriores. Ejemplos:
 *  - ExpedienteClinicoService: el paciente ya tiene un expediente (1:1 estricto).
 *  - CitaService: se intenta marcar estadoPago = PAGADO con monto <= 0.
 *  - NotaEvolucionService: falta subjetivo/objetivo/planTratamiento.
 */
public class NegocioException extends RuntimeException {

    public NegocioException(String mensaje) {
        super(mensaje);
    }
}