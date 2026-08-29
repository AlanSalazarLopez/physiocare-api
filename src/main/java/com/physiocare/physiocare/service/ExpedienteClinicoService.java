package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.NegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.ExpedienteClinico;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.repository.ExpedienteClinicoRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
     */
    @Transactional
    public ExpedienteClinico crearExpediente(Long idPaciente,
                                             String antecedentesPatologicos,
                                             String diagnosticoInicial) {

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
        expediente.setDiagnosticoInicial(diagnosticoInicial);

        return expedienteRepository.save(expediente);
    }

    // ------------------------------------------------------------------
    // CONSULTAS
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public ExpedienteClinico obtenerPorId(Long idExpediente) {

        return expedienteRepository.findById(idExpediente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expediente clínico",
                                idExpediente.toString()));
    }

    @Transactional(readOnly = true)
    public ExpedienteClinico obtenerPorPaciente(Long idPaciente) {

        return expedienteRepository.findByPacienteIdUsuario(idPaciente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expediente clínico del paciente",
                                idPaciente.toString()));
    }

    // ------------------------------------------------------------------
    // ACTUALIZAR
    // ------------------------------------------------------------------

    @Transactional
    public ExpedienteClinico actualizarExpediente(Long idExpediente,
                                                  String antecedentesPatologicos,
                                                  String diagnosticoInicial) {

        ExpedienteClinico expediente = expedienteRepository.findById(idExpediente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expediente clínico",
                                idExpediente.toString()));

        expediente.setAntecedentesPatologicos(antecedentesPatologicos);
        expediente.setDiagnosticoInicial(diagnosticoInicial);

        return expedienteRepository.save(expediente);
    }

    // ------------------------------------------------------------------
    // ELIMINAR
    // ------------------------------------------------------------------

    @Transactional
    public void eliminarExpediente(Long idExpediente) {

        ExpedienteClinico expediente = expedienteRepository.findById(idExpediente)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expediente clínico",
                                idExpediente.toString()));

        expedienteRepository.delete(expediente);
    }
}