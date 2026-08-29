package com.physiocare.physiocare.dto.cita;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagoAsistenciaUpdateRequest {

    // --- Asistencia ---
    @NotBlank(message = "El estado de asistencia es obligatorio")
    @Pattern(
        regexp = "ASISTIO|NO_ASISTIO",
        message = "El estado de asistencia solo permite los valores: ASISTIO o NO_ASISTIO"
    )
    private String estadoAsistencia;

    // --- Cobro manual ---
    @NotNull(message = "El monto es obligatorio")
    @Positive(message = "El monto debe ser un valor positivo")
    private BigDecimal monto;

    @NotBlank(message = "El método de pago es obligatorio")
    @Pattern(
        regexp = "EFECTIVO|TARJETA|TRANSFERENCIA",
        message = "El método de pago solo permite: EFECTIVO, TARJETA o TRANSFERENCIA"
    )
    private String metodoPago;

    private String referenciaPago;
}