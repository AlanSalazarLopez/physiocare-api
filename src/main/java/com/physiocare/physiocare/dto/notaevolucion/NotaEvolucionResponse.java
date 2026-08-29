package com.physiocare.physiocare.dto.notaevolucion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotaEvolucionResponse {

    private Long idNota;
    private Long idExpediente;
    private Long idFisioterapeuta;
    private String nombreFisioterapeuta;
    private String subjetivo;
    private String objetivo;
    private String planTratamiento;
    private LocalDate fecha;
}