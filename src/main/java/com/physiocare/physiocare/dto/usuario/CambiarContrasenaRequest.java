package com.physiocare.physiocare.dto.usuario;

import com.physiocare.physiocare.validation.MaximoBytesBcrypt;
import com.physiocare.physiocare.validation.ReglasContrasena;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CambiarContrasenaRequest {

    @NotBlank(message = "La contraseña actual es obligatoria")
    private String contrasenaActual;

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @MaximoBytesBcrypt
    @Pattern(regexp = ReglasContrasena.REGEX, message = ReglasContrasena.MENSAJE)
    private String nuevaContrasena;
}
