package com.physiocare.physiocare.dto.cita;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CitaRequest {

    @NotNull(message = "El ID del paciente es obligatorio")
    private Long idPaciente;

    @NotNull(message = "El ID del fisioterapeuta es obligatorio")
    private Long idFisioterapeuta;

    @NotNull(message = "La fecha es obligatoria")
    private LocalDate fecha;

    @NotNull(message = "La hora de inicio es obligatoria")
    private LocalTime horaInicio;

    @NotNull(message = "La hora de fin es obligatoria")
    private LocalTime horaFin;

    private String motivo;

    // Validamos en el DTO antes de ir al Service
    @AssertTrue(message = "La hora de inicio debe ser anterior a la hora de fin")
    public boolean isRangoHorarioValido() {
        if (horaInicio == null || horaFin == null) {
            return true; // Se encarga el @NotNull
        }
        return horaInicio.isBefore(horaFin);
    }
}