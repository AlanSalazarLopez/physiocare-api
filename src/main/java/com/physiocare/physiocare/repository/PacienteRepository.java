package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {
    List<Paciente> findByNombreCompletoContainingIgnoreCase(String nombre);
    Optional<Paciente> findByTelefono(String telefono);
}