package com.physiocare.physiocare.exception;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Se lanza en CitaService.agendarCita() / reprogramarCita() cuando
 * findSolapamientos (o findSolapamientosExcluyendoCita) devuelve una
 * lista no vacía: el fisioterapeuta ya tiene una cita en ese rango.
 */
public class CitaNoDisponibleException extends RuntimeException {

    public CitaNoDisponibleException(Long idFisioterapeuta, LocalDate fecha,
                                      LocalTime horaInicio, LocalTime horaFin) {
        super(String.format(
                "El fisioterapeuta %d ya tiene una cita el %s entre %s y %s.",
                idFisioterapeuta, fecha, horaInicio, horaFin));
    }
}