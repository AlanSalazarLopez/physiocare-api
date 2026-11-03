package com.physiocare.physiocare.validation;

/**
 * Regla única de contraseña fuerte (viene del prototipo JavaFX):
 * 8 o más caracteres con mayúscula, minúscula, número y un carácter especial.
 *
 * Vive en un solo lugar para que los DTOs de registro, fisioterapeuta, admin y
 * cambio de contraseña no se desincronicen. Los DTOs la usan así:
 * {@code @Pattern(regexp = ReglasContrasena.REGEX, message = ReglasContrasena.MENSAJE)}
 *
 * Nota: "carácter especial" es cualquier carácter que no sea letra ASCII ni dígito
 * (la ñ y las vocales con tilde cuentan como especiales).
 */
public final class ReglasContrasena {

    public static final String REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$";

    public static final String MENSAJE =
            "La contraseña debe tener al menos 8 caracteres, con mayúscula, minúscula, número y un carácter especial";

    private ReglasContrasena() {
    }
}