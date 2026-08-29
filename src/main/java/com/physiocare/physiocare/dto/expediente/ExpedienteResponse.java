package com.physiocare.physiocare.dto.expediente;

import com.physiocare.physiocare.dto.notaevolucion.NotaEvolucionResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteResponse {

    private Long idExpediente;
    private Long idPaciente;
    private String nombrePaciente;
    private String antecedentes;
    private String diagnostico;
    private LocalDateTime fechaApertura;

    // Deuda Técnica MVP: Si el historial crece demasiado, considerar desacoplar a un endpoint
    // paginado GET /api/expedientes/{id}/notas en lugar de embeber toda la lista.
    private List<NotaEvolucionResponse> notasEvolucion;
}