package com.physiocare.physiocare.dto.expediente;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Detalle de un expediente. Las notas de evolución (SOAP) NO van embebidas:
 * tienen su propio endpoint paginado en /api/notas-evolucion/expediente/{id}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteResponse {

    private Long idExpediente;
    private Long idPaciente;
    private String nombrePaciente;
    private LocalDate fechaAtencion;
    private String antecedentesPatologicos;
    private String antecedentesNoPatologicos;
    private String motivoConsulta;
    private String diagnostico;
    private String pronostico;
}