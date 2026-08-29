package com.physiocare.physiocare.security;

import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.repository.CitaRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("pacienteSecurity")
@RequiredArgsConstructor
public class PacienteSecurity {

    private final PacienteRepository pacienteRepository;
    private final CitaRepository citaRepository;

    /**
     * ¿El paciente con idPaciente es el mismo que el usuario autenticado?
     */
    public boolean esElMismoPaciente(Long idPaciente, String nombreUsuarioAutenticado) {
        return pacienteRepository.findById(idPaciente)
                .map(Paciente::getUsuario)
                .map(usuario -> usuario.getNombreUsuario().equals(nombreUsuarioAutenticado))
                .orElse(false);
    }

    /**
     * ¿El fisioterapeuta autenticado tiene asignado a este paciente (ha agendado al menos una cita con él)?
     */
    public boolean esFisioterapeutaAsignado(Long idPaciente, String nombreUsuarioAutenticado) {
        return citaRepository.existsByPacienteIdUsuarioAndFisioterapeutaUsuarioNombreUsuario(
                idPaciente, nombreUsuarioAutenticado);
    }
}