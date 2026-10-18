package com.physiocare.physiocare.dto.auth;

/**
 * B9: datos de perfil que el login agrega a la respuesta.
 * Solo uno de idPaciente / idFisioterapeuta viene con valor, según el rol;
 * para ADMIN ambos son null y solo se llena el nombre.
 */
public record PerfilUsuario(Long idPaciente, Long idFisioterapeuta, String nombre) {

    public static PerfilUsuario vacio() {
        return new PerfilUsuario(null, null, null);
    }
}