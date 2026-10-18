package com.physiocare.physiocare.dto.expediente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * B2: cuerpo del PUT /api/expedientes/{id}.
 * El expediente se crea vacío al registrar al paciente; aquí se exige que la
 * edición clínica venga completa.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteUpdateRequest {

    @NotNull(message = "La fecha de atención es obligatoria")
    @PastOrPresent(message = "La fecha de atención no puede ser futura")
    private LocalDate fechaAtencion;

    @NotBlank(message = "Los antecedentes patológicos son obligatorios")
    @Size(max = 5000, message = "Los antecedentes patológicos no pueden exceder 5000 caracteres")
    private String antecedentesPatologicos;

    @NotBlank(message = "Los antecedentes no patológicos son obligatorios")
    @Size(max = 5000, message = "Los antecedentes no patológicos no pueden exceder 5000 caracteres")
    private String antecedentesNoPatologicos;

    @NotBlank(message = "El motivo de consulta es obligatorio")
    @Size(max = 5000, message = "El motivo de consulta no puede exceder 5000 caracteres")
    private String motivoConsulta;

    @NotBlank(message = "El diagnóstico es obligatorio")
    @Size(max = 5000, message = "El diagnóstico no puede exceder 5000 caracteres")
    private String diagnostico;

    @NotBlank(message = "El pronóstico es obligatorio")
    @Size(max = 5000, message = "El pronóstico no puede exceder 5000 caracteres")
    private String pronostico;
}