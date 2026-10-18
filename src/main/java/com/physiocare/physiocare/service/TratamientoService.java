package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.tratamiento.TratamientoRequest;
import com.physiocare.physiocare.dto.tratamiento.TratamientoResponse;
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
    public TratamientoResponse crearTratamiento(Long idPaciente, TratamientoRequest request) {

        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente", idPaciente.toString()));

        validarFechas(request.getFechaInicio(), request.getFechaFin());

        Tratamiento t = new Tratamiento();
        t.setPaciente(paciente);
        t.setNombreTratamiento(request.getNombreTratamiento());
        t.setDescripcion(request.getDescripcion());
        t.setFechaInicio(request.getFechaInicio());
        t.setFechaFin(request.getFechaFin());
        t.setEstado(request.getEstado() != null ? request.getEstado() : ESTADO_ACTIVO);

        return aRespuesta(tratamientoRepository.save(t));
    }

    @Transactional
    public TratamientoResponse actualizarTratamiento(Long idTratamiento, TratamientoRequest request) {

        Tratamiento t = tratamientoRepository.findById(idTratamiento)
                .orElseThrow(() -> new ResourceNotFoundException("Tratamiento", idTratamiento.toString()));

        validarFechas(request.getFechaInicio(), request.getFechaFin());

        t.setNombreTratamiento(request.getNombreTratamiento());
        t.setDescripcion(request.getDescripcion());
        t.setFechaInicio(request.getFechaInicio());
        t.setFechaFin(request.getFechaFin());
        if (request.getEstado() != null) {
            t.setEstado(request.getEstado());
        }

        return aRespuesta(tratamientoRepository.save(t));
    }

    @Transactional(readOnly = true)
    public List<TratamientoResponse> obtenerActivosPorPaciente(Long idPaciente) {
        return tratamientoRepository.findByPacienteIdUsuarioAndEstado(idPaciente, ESTADO_ACTIVO)
                .stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TratamientoResponse> obtenerPorPaciente(Long idPaciente) {
        return tratamientoRepository.findByPacienteIdUsuario(idPaciente)
                .stream()
                .map(this::aRespuesta)
                .toList();
    }

    private void validarFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaFin != null && fechaInicio != null && fechaFin.isBefore(fechaInicio)) {
            throw new ReglaNegocioException("La fecha fin no puede ser menor a la fecha de inicio");
        }
    }

    // La entidad nunca sale del servicio: se convierte a DTO dentro de la transacción.
    private TratamientoResponse aRespuesta(Tratamiento t) {
        return TratamientoResponse.builder()
                .idTratamiento(t.getIdTratamiento())
                .idPaciente(t.getPaciente().getIdUsuario())
                .nombreTratamiento(t.getNombreTratamiento())
                .descripcion(t.getDescripcion())
                .fechaInicio(t.getFechaInicio())
                .fechaFin(t.getFechaFin())
                .estado(t.getEstado())
                .build();
    }
}