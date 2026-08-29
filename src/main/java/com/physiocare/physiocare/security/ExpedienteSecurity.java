package com.physiocare.physiocare.security;

import com.physiocare.physiocare.repository.CitaRepository;
import com.physiocare.physiocare.repository.ExpedienteClinicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("expedienteSecurity")
@RequiredArgsConstructor
public class ExpedienteSecurity {

    private final CitaRepository citaRepository;
    private final ExpedienteClinicoRepository expedienteClinicoRepository;

    /**
     * Valida acceso cuando ya se tiene el idPaciente directamente
     * (ej. endpoint /expedientes/paciente/{idPaciente}).
     */
    public boolean esFisioterapeutaAsignadoAPaciente(Long idPaciente, String nombreUsuarioAutenticado) {
        return citaRepository.existsByPacienteIdUsuarioAndFisioterapeutaUsuarioNombreUsuario(
                idPaciente, nombreUsuarioAutenticado);
    }

    /**
     * Valida acceso cuando solo se tiene el idExpediente (ej. NotaEvolucionController):
     * resuelve el expediente a su paciente y reutiliza la validación anterior.
     */
    public boolean esFisioterapeutaAsignado(Long idExpediente, String nombreUsuarioAutenticado) {
        return expedienteClinicoRepository.findById(idExpediente)
                .map(expediente -> esFisioterapeutaAsignadoAPaciente(
                        expediente.getPaciente().getIdUsuario(), nombreUsuarioAutenticado))
                .orElse(false);
    }
}