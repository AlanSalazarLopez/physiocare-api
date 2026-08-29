package com.physiocare.physiocare.security;

import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.repository.CitaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("citaSecurity")
@RequiredArgsConstructor
public class CitaSecurity {

    private final CitaRepository citaRepository;

    /**
     * ASUNCIÓN A CONFIRMAR: que la entidad Cita expone getFisioterapeuta()
     * (relación directa hacia Fisioterapeuta, no solo un Long idFisioterapeuta),
     * y que Fisioterapeuta expone getUsuario(). Si tu entidad Cita solo guarda
     * el ID plano (Long idFisioterapeuta) en vez de la relación @ManyToOne,
     * dime y lo cambio a un JOIN/@Query en CitaRepository en vez de navegar
     * el objeto.
     */
    public boolean esFisioterapeutaDeCita(Long idCita, String nombreUsuarioAutenticado) {
        return citaRepository.findById(idCita)
                .map(Cita::getFisioterapeuta)
                .map(fisio -> fisio.getUsuario().getNombreUsuario().equals(nombreUsuarioAutenticado))
                .orElse(false);
    }

    public boolean esPacienteDeCita(Long idCita, String nombreUsuarioAutenticado) {
        return citaRepository.findById(idCita)
                .map(Cita::getPaciente)
                .map(paciente -> paciente.getUsuario().getNombreUsuario().equals(nombreUsuarioAutenticado))
                .orElse(false);
    }
}