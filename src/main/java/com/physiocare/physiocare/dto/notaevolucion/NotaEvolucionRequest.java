package com.physiocare.physiocare.dto.notaevolucion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotaEvolucionRequest {

    @NotNull(message = "El ID del expediente es obligatorio")
    private Long idExpediente;

    @NotBlank(message = "El campo Subjetivo es obligatorio")
    private String subjetivo;

    @NotBlank(message = "El campo Objetivo es obligatorio")
    private String objetivo;

    @NotBlank(message = "El Plan de tratamiento es obligatorio")
    private String planTratamiento;
}