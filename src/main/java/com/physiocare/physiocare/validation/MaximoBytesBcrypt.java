package com.physiocare.physiocare.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

/**
 * BCrypt solo admite 72 bytes. @Size cuenta caracteres, no bytes
 * (la ñ y las vocales con tilde ocupan 2), por eso hace falta esta regla.
 */
@Documented
@Constraint(validatedBy = MaximoBytesBcrypt.Validador.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface MaximoBytesBcrypt {

    String message() default "La contraseña es demasiado larga (máximo 72 caracteres; la ñ y las tildes cuentan doble)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<MaximoBytesBcrypt, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || valor.getBytes(StandardCharsets.UTF_8).length <= 72;
        }
    }
}
