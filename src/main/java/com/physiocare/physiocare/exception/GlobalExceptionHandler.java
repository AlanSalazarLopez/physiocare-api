package com.physiocare.physiocare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 1. RECURSO NO ENCONTRADO (404 NOT FOUND)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseException> handleResourceNotFound(ResourceNotFoundException ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.NOT_FOUND.value())
                .error(HttpStatus.NOT_FOUND.getReasonPhrase())
                .mensaje(ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    // 2. USUARIO YA EXISTE / CONFLICTO DE REGISTRO (400 BAD REQUEST)
    @ExceptionHandler(UsuarioYaExisteException.class)
    public ResponseEntity<ErrorResponseException> handleUsuarioYaExiste(UsuarioYaExisteException ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .mensaje(ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // 3. CITA NO DISPONIBLE / TRASLAPE DE HORARIO (409 CONFLICT)
    @ExceptionHandler(CitaNoDisponibleException.class)
    public ResponseEntity<ErrorResponseException> handleCitaNoDisponible(CitaNoDisponibleException ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.CONFLICT.value())
                .error(HttpStatus.CONFLICT.getReasonPhrase())
                .mensaje(ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    // 4. ERRORES DE REGLAS DE NEGOCIO (422 UNPROCESSABLE ENTITY)
    @ExceptionHandler({NegocioException.class, ReglaNegocioException.class})
    public ResponseEntity<ErrorResponseException> handleNegocioException(RuntimeException ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                .error("Unprocessable Entity")
                .mensaje(ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    // 5. ACCESO NO AUTORIZADO (401 UNAUTHORIZED)
    @ExceptionHandler(AccesoNoAutorizadoException.class)
    public ResponseEntity<ErrorResponseException> handleAccesoNoAutorizado(AccesoNoAutorizadoException ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.UNAUTHORIZED.value())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .mensaje(ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    // 6. ERRORES DE BEAN VALIDATION (@Valid en DTOs -> 400 BAD REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseException> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errores.put(fieldName, errorMessage);
        });

        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .mensaje("Error de validación en los datos de entrada")
                .errores(errores)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // 7. CUALQUIER OTRA EXCEPCIÓN NO CONTROLADA (500 INTERNAL SERVER ERROR)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseException> handleGlobalException(Exception ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .mensaje("Ocurrió un error interno en el servidor: " + ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
    // 8. ERRORES DE DENEGACIÓN DE ACCESO EN MÉTODOS (@PreAuthorize -> 403 FORBIDDEN)
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ErrorResponseException> handleAccessDeniedException(org.springframework.security.access.AccessDeniedException ex) {
        ErrorResponseException response = ErrorResponseException.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.FORBIDDEN.value())
                .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                .mensaje("Acceso denegado: No tienes los permisos requeridos para esta acción")
                .build();
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }
}