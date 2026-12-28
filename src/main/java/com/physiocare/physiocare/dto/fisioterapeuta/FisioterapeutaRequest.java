package com.physiocare.physiocare.dto.fisioterapeuta;

import com.physiocare.physiocare.validation.MaximoBytesBcrypt;
import com.physiocare.physiocare.validation.ReglasContrasena;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FisioterapeutaRequest {

    // --- Credenciales para la entidad Usuario (@MapsId) ---
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 4, max = 20, message = "El nombre de usuario debe tener entre 4 y 20 caracteres")
    private String nombreUsuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @MaximoBytesBcrypt
    @Pattern(regexp = ReglasContrasena.REGEX, message = ReglasContrasena.MENSAJE)
    private String contrasena;

    // --- Datos de Perfil Fisioterapeuta (según Mapeo de Entidades) ---
    @NotBlank(message = "El nombre completo es obligatorio")
    private String nombreCompleto;

    @Pattern(regexp = "^$|^\\d{10}$", message = "El teléfono debe contener exactamente 10 dígitos")
    private String telefono;

    @Email(message = "Debe proporcionar un correo electrónico válido")
    @NotBlank(message = "El correo es obligatorio")
    private String correo;

    @NotBlank(message = "La especialidad es obligatoria")
    private String especialidad;
}