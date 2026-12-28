package com.physiocare.physiocare.dto.admin;

import com.physiocare.physiocare.validation.MaximoBytesBcrypt;
import com.physiocare.physiocare.validation.ReglasContrasena;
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
public class AdminRequest {

    // --- Credenciales para la entidad Usuario (@MapsId) ---
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 4, max = 20, message = "El nombre de usuario debe tener entre 4 y 20 caracteres")
    private String nombreUsuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @MaximoBytesBcrypt
    @Pattern(regexp = ReglasContrasena.REGEX, message = ReglasContrasena.MENSAJE)
    private String contrasena;

    // --- Dato de Perfil Admin (según Mapeo de Entidades) ---
    @NotBlank(message = "El nombre del administrador es obligatorio")
    private String nombreAdmin;
}