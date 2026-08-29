package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Tratamiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TratamientoRepository extends JpaRepository<Tratamiento, Long> {

    // Historial de tratamientos de un paciente
    List<Tratamiento> findByPacienteIdUsuario(Long idPaciente);

    // Filtrado global por estado (ACTIVO, FINALIZADO, SUSPENDIDO)
    List<Tratamiento> findByEstado(String estado);

    // Combinación típica: tratamientos activos de un paciente específico
    List<Tratamiento> findByPacienteIdUsuarioAndEstado(Long idPaciente, String estado);
}