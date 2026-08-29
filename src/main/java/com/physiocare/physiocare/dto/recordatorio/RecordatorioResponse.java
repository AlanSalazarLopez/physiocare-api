package com.physiocare.physiocare.dto.recordatorio;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordatorioResponse {

    private Long idRecordatorio;
    private Long idCita;
    private LocalDateTime fechaEnvio;
    private String canal;
    private String estadoEnvio; // PENDIENTE, ENVIADO, FALLIDO
    private String mensaje;
}