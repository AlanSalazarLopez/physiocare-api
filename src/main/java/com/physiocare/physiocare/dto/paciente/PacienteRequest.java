package com.physiocare.physiocare.dto.paciente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PacienteRequest {

    @NotBlank(message = "El nombre completo del paciente es obligatorio")
    private String nombreCompleto;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    private LocalDate fechaNacimiento;

    @Pattern(regexp = "^$|^\\d{10}$", message = "El teléfono debe contener exactamente 10 dígitos")
    private String telefono;

    @Email(message = "Debe proporcionar un correo electrónico válido")
    private String email;

    private String medioContacto;
    private String direccion;
    private String contactoEmergencia;
}