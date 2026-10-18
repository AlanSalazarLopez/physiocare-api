package com.physiocare.physiocare.dto.tratamiento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    @Size(max = 120, message = "El nombre del tratamiento no puede pasar de 120 caracteres")
    private String nombreTratamiento;

    private String descripcion;

    private LocalDate fechaInicio;

    private LocalDate fechaFin;

    // Opcional. Al crear, si no viene queda ACTIVO. Al editar, si no viene se conserva el actual.
    @Pattern(regexp = "ACTIVO|FINALIZADO|SUSPENDIDO",
            message = "El estado debe ser ACTIVO, FINALIZADO o SUSPENDIDO")
    private String estado;
}