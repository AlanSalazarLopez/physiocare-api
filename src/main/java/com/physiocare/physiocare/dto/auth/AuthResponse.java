package com.physiocare.physiocare.dto.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL) // Ignora campos nulos al serializar a JSON
public class AuthResponse {

    private Long idUsuario;
    private String nombreUsuario;
    private String rol;

    // B9: id de perfil según el rol (solo uno viene con valor; ADMIN no trae ninguno).
    // Como el perfil comparte PK con Usuario (@MapsId), el valor coincide con idUsuario.
    private Long idPaciente;
    private Long idFisioterapeuta;

    // B9: nombre para mostrar en el frontend (nombreCompleto, o nombreAdmin si es ADMIN)
    private String nombre;

    private String token;
    // Si no hay token, el JSON no lo incluye
    private String tipoToken; // "Bearer", se oculta si token es null
    private String mensaje;
}