package com.physiocare.physiocare.dto.tratamiento;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TratamientoRequest {

    @NotBlank(message = "El nombre del tratamiento es obligatorio")
    private String nombreTratamiento;

    private String descripcion;

    private LocalDate fechaInicio;

    private LocalDate fechaFin;
}