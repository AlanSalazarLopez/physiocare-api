package com.physiocare.physiocare.dto.expediente;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteRequest {

    @NotNull(message = "El ID del paciente es obligatorio")
    private Long idPaciente;

    private String antecedentes;

    // Opcional para permitir la creación del expediente al registrar al paciente sin forzar diagnóstico inicial
    private String diagnostico;
}