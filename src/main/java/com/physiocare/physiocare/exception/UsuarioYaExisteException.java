package com.physiocare.physiocare.exception;

/**
 * Se lanza en AuthService cuando se intenta registrar un nombreUsuario
 * que ya existe en la tabla usuario (violación de unicidad a nivel de negocio,
 * antes de que la BD la rechace por constraint).
 */
public class UsuarioYaExisteException extends RuntimeException {

    public UsuarioYaExisteException(String nombreUsuario) {
        super("El nombre de usuario '" + nombreUsuario + "' ya está en uso.");
    }
}