package com.physiocare.physiocare.dto.recordatorio;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordatorioRequest {

    @NotNull(message = "El ID de la cita es obligatorio")
    private Long idCita;

    @NotNull(message = "La fecha y hora del envío es obligatoria")
    @FutureOrPresent(message = "La fecha de envío del recordatorio debe ser presente o futura")
    private LocalDateTime fechaEnvio;

    @NotBlank(message = "El canal de envío es obligatorio")
    @Pattern(regexp = "^(WHATSAPP|EMAIL|SMS)$", message = "El canal debe ser WHATSAPP, EMAIL o SMS")
    private String canal;

    @NotBlank(message = "El mensaje no puede estar vacío")
    private String mensaje;
}