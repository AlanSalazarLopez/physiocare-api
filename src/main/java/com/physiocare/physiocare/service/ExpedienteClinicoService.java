package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.expediente.ExpedienteResponse;
import com.physiocare.physiocare.dto.expediente.ExpedienteResumenResponse;
import com.physiocare.physiocare.dto.expediente.ExpedienteUpdateRequest;
import com.physiocare.physiocare.exception.NegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.ExpedienteClinico;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.repository.ExpedienteClinicoRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpedienteClinicoService {

    private final ExpedienteClinicoRepository expedienteRepository;
    private final PacienteRepository pacienteRepository;

    // ------------------------------------------------------------------
    // CREAR EXPEDIENTE
    // ------------------------------------------------------------------

    /**
     * RF-04:
     * Un paciente únicamente puede tener un expediente clínico.
     * La firma se mantiene porque AuthService y PacienteService la llaman
     * con (id, null, null) al registrar pacientes.
     */
    @Transactional
    public ExpedienteResponse crearExpediente(Long idPaciente,
                                              String antecedentesPatologicos,
                                              String diagnostico) {

        if (expedienteRepository.existsByPacienteIdUsuario(idPaciente)) {
            throw new NegocioException(
                    "El paciente ya cuenta con un expediente clínico.");
        }

        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Paciente",
                                idPaciente.toString()));

        ExpedienteClinico expediente = new ExpedienteClinico();

        expediente.setPaciente(paciente);
        expediente.setAntecedentesPatologicos(antecedentesPatologicos);
        expediente.setDiagnostico(diagnostico);

        return aResponse(expedienteRepository.save(expediente));
    }

    // ------------------------------------------------------------------
    // CONSULTAS
    // ------------------------------------------------------------------

    /**
     * Uso interno de otros servicios (devuelve la entidad). No exponer por API.
     */
    @Transactional(readOnly = true)
    public ExpedienteClinico obtenerPorId(Long idExpediente) {

        return buscarPorId(idExpediente);
    }

    @Transactional(readOnly = true)
    public ExpedienteResponse obtenerPorPaciente(Long idPaciente) {

        ExpedienteClinico expediente = expedienteRepository.findByPacienteIdUsuario(idPaciente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expediente clínico del paciente",
                                idPaciente.toString()));

        return aResponse(expediente);
    }

    /** B3: lista de todos los expedientes con el nombre del paciente. */
    @Transactional(readOnly = true)
    public List<ExpedienteResumenResponse> listar() {

        return expedienteRepository.findAllConPaciente().stream()
                .map(this::aResumen)
                .toList();
    }

    // ------------------------------------------------------------------
    // ACTUALIZAR
    // ------------------------------------------------------------------

    /** B2: edición clínica completa (la obligatoriedad la valida el DTO). */
    @Transactional
    public ExpedienteResponse actualizarExpediente(Long idExpediente,
                                                   ExpedienteUpdateRequest request) {

        ExpedienteClinico expediente = buscarPorId(idExpediente);

        expediente.setFechaAtencion(request.getFechaAtencion());
        expediente.setAntecedentesPatologicos(request.getAntecedentesPatologicos());
        expediente.setAntecedentesNoPatologicos(request.getAntecedentesNoPatologicos());
        expediente.setMotivoConsulta(request.getMotivoConsulta());
        expediente.setDiagnostico(request.getDiagnostico());
        expediente.setPronostico(request.getPronostico());

        return aResponse(expedienteRepository.save(expediente));
    }

    // ------------------------------------------------------------------
    // ELIMINAR
    // ------------------------------------------------------------------

    @Transactional
    public void eliminarExpediente(Long idExpediente) {

        expedienteRepository.delete(buscarPorId(idExpediente));
    }

    // ------------------------------------------------------------------
    // Helpers privados
    // ------------------------------------------------------------------

    private ExpedienteClinico buscarPorId(Long idExpediente) {
        return expedienteRepository.findById(idExpediente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expediente clínico",
                                idExpediente.toString()));
    }

    private ExpedienteResponse aResponse(ExpedienteClinico e) {
        return ExpedienteResponse.builder()
                .idExpediente(e.getIdExpediente())
                .idPaciente(e.getPaciente().getIdUsuario())
                .nombrePaciente(e.getPaciente().getNombreCompleto())
                .fechaAtencion(e.getFechaAtencion())
                .antecedentesPatologicos(e.getAntecedentesPatologicos())
                .antecedentesNoPatologicos(e.getAntecedentesNoPatologicos())
                .motivoConsulta(e.getMotivoConsulta())
                .diagnostico(e.getDiagnostico())
                .pronostico(e.getPronostico())
                .build();
    }

    private ExpedienteResumenResponse aResumen(ExpedienteClinico e) {
        return ExpedienteResumenResponse.builder()
                .idExpediente(e.getIdExpediente())
                .idPaciente(e.getPaciente().getIdUsuario())
                .nombrePaciente(e.getPaciente().getNombreCompleto())
                .fechaAtencion(e.getFechaAtencion())
                .diagnostico(e.getDiagnostico())
                .build();
    }
}