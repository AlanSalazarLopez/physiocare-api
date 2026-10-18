package com.physiocare.physiocare.dto.expediente;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** B3: fila de la lista GET /api/expedientes (versión liviana del detalle). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteResumenResponse {

    private Long idExpediente;
    private Long idPaciente;
    private String nombrePaciente;
    private LocalDate fechaAtencion;
    private String diagnostico;
}