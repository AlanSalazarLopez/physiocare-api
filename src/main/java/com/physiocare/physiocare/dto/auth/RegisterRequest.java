package com.physiocare.physiocare.dto.auth;

import com.physiocare.physiocare.validation.MaximoBytesBcrypt;
import com.physiocare.physiocare.validation.ReglasContrasena;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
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
public class RegisterRequest {

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 4, max = 20, message = "El nombre de usuario debe tener entre 4 y 20 caracteres")
    private String nombreUsuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @MaximoBytesBcrypt
    @Pattern(regexp = ReglasContrasena.REGEX, message = ReglasContrasena.MENSAJE)
    private String contrasena;

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 100, message = "El nombre completo no puede exceder 100 caracteres")
    @Pattern(regexp = "^[A-Za-zÁÉÍÓÚáéíóúÑñÜü ]+$",
             message = "El nombre solo puede contener letras y espacios")
    private String nombreCompleto;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Debe ser un correo electrónico válido")
    @Size(max = 100, message = "El correo no puede exceder 100 caracteres")
    private String email;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
    private LocalDate fechaNacimiento;

    @Pattern(regexp = "^$|^\\d{10}$", message = "El teléfono debe contener exactamente 10 dígitos")
    private String telefono;

    @Pattern(regexp = "^$|^(LLAMADA|WHATSAPP|MENSAJE|EMAIL)$",
             message = "El medio de contacto debe ser LLAMADA, WHATSAPP, MENSAJE o EMAIL")
    private String medioContacto;
}