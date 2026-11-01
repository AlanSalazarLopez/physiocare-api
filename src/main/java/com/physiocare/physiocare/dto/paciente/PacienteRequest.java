package com.physiocare.physiocare.dto.paciente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Cuerpo para crear (POST) y editar (PUT) un paciente.
 * Las reglas vienen del JavaFX: nombre solo letras, teléfono de 10 dígitos
 * y fecha de nacimiento no futura. Los @Size evitan que un texto largo
 * llegue a la base y termine en un error 500.
 * B10: medioContacto solo admite LLAMADA, WHATSAPP, MENSAJE o EMAIL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PacienteRequest {

    @NotBlank(message = "El nombre completo del paciente es obligatorio")
    @Size(max = 100, message = "El nombre completo no puede exceder 100 caracteres")
    @Pattern(regexp = "^[A-Za-zÁÉÍÓÚáéíóúÑñÜü ]+$",
             message = "El nombre solo puede contener letras y espacios")
    private String nombreCompleto;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @PastOrPresent(message = "La fecha de nacimiento no puede ser futura")
    private LocalDate fechaNacimiento;

    @Pattern(regexp = "^$|^\\d{10}$", message = "El teléfono debe contener exactamente 10 dígitos")
    private String telefono;

    @Email(message = "Debe proporcionar un correo electrónico válido")
    @Size(max = 100, message = "El correo no puede exceder 100 caracteres")
    private String email;

    @Pattern(regexp = "^$|^(LLAMADA|WHATSAPP|MENSAJE|EMAIL)$",
             message = "El medio de contacto debe ser LLAMADA, WHATSAPP, MENSAJE o EMAIL")
    private String medioContacto;

    @Size(max = 255, message = "La dirección no puede exceder 255 caracteres")
    private String direccion;

    @Size(max = 150, message = "El contacto de emergencia no puede exceder 150 caracteres")
    private String contactoEmergencia;
}