package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.ExpedienteClinico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExpedienteClinicoRepository extends JpaRepository<ExpedienteClinico, Long> {

    // Cada paciente tiene exactamente un expediente (unique = true en la FK);
    // este método es el punto de entrada natural desde el perfil del paciente
    Optional<ExpedienteClinico> findByPacienteIdUsuario(Long idPaciente);

    // Útil antes de crear un expediente nuevo, para respetar la relación 1:1
    boolean existsByPacienteIdUsuario(Long idPaciente);
}