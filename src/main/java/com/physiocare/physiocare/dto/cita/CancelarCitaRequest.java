package com.physiocare.physiocare.dto.cita;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Cuerpo OPCIONAL de PATCH /api/citas/{id}/cancelar.
 * Si el cliente no manda cuerpo, la cita se cancela igual (sin motivo).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CancelarCitaRequest {

    @Size(max = 255, message = "El motivo de cancelación no puede exceder 255 caracteres")
    private String motivo;
}