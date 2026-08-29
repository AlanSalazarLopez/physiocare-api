package com.physiocare.physiocare.dto.paciente;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PacienteCreadoResponse {

    private Long idPaciente;
    private String nombreCompleto;
    private LocalDate fechaNacimiento;
    private String telefono;
    private String email;
    private String medioContacto;
    private String direccion;
    private String contactoEmergencia;
    private Boolean activo;
    private String nombreUsuarioGenerado;
    private String contrasenaTemporal;
}