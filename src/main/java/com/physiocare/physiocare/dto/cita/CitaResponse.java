package com.physiocare.physiocare.dto.cita;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CitaResponse {

    private Long idCita;
    private Long idPaciente;
    private String nombrePaciente;
    private Long idFisioterapeuta;
    private String nombreFisioterapeuta;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String estado;
    private String motivo;
    private String motivoCancelacion;

    // Asistencia
    private String estadoAsistencia;
    private LocalDateTime fechaRegistroAsistencia;

    // Cobro manual
    private BigDecimal monto;
    private String metodoPago;
    private String estadoPago;
    private LocalDateTime fechaPago;
    private String referenciaPago;
}