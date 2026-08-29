package com.physiocare.physiocare.dto.fisioterapeuta;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FisioterapeutaResponse {

    private Long idFisioterapeuta;
    private String nombreCompleto;
    private String telefono;
    private String correo;
    private String especialidad;
}