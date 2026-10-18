package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.ExpedienteClinico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ExpedienteClinicoRepository extends JpaRepository<ExpedienteClinico, Long> {

    // Cada paciente tiene exactamente un expediente (unique = true en la FK);
    // este método es el punto de entrada natural desde el perfil del paciente
    Optional<ExpedienteClinico> findByPacienteIdUsuario(Long idPaciente);

    // Útil antes de crear un expediente nuevo, para respetar la relación 1:1
    boolean existsByPacienteIdUsuario(Long idPaciente);

    // B3: JOIN FETCH evita una consulta extra por cada paciente (problema N+1)
    // al armar la lista con el nombre del paciente.
    @Query("SELECT e FROM ExpedienteClinico e JOIN FETCH e.paciente ORDER BY e.idExpediente")
    List<ExpedienteClinico> findAllConPaciente();
}