package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.ReglaNegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Tratamiento;
import com.physiocare.physiocare.repository.PacienteRepository;
import com.physiocare.physiocare.repository.TratamientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TratamientoService {

    private static final String ESTADO_ACTIVO = "ACTIVO";

    private final TratamientoRepository tratamientoRepository;
    private final PacienteRepository pacienteRepository;

    @Transactional
    public Tratamiento crearTratamiento(Long idPaciente,
                                        String nombreTratamiento,
                                        String descripcion,
                                        LocalDate fechaInicio,
                                        LocalDate fechaFin) {

        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente", idPaciente.toString()));

        if (fechaFin != null && fechaInicio != null && fechaFin.isBefore(fechaInicio)) {
            throw new ReglaNegocioException("La fecha fin no puede ser menor a la fecha de inicio");
        }

        Tratamiento t = new Tratamiento();
        t.setPaciente(paciente);
        t.setNombreTratamiento(nombreTratamiento);
        t.setDescripcion(descripcion);
        t.setFechaInicio(fechaInicio);
        t.setFechaFin(fechaFin);
        t.setEstado(ESTADO_ACTIVO);

        return tratamientoRepository.save(t);
    }

    @Transactional(readOnly = true)
    public List<Tratamiento> obtenerActivosPorPaciente(Long idPaciente) {
        return tratamientoRepository.findByPacienteIdUsuarioAndEstado(idPaciente, ESTADO_ACTIVO);
    }

    @Transactional(readOnly = true)
    public List<Tratamiento> obtenerPorPaciente(Long idPaciente) {
        return tratamientoRepository.findByPacienteIdUsuario(idPaciente);
    }
}