package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Fisioterapeuta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FisioterapeutaRepository extends JpaRepository<Fisioterapeuta, Long> {

    // Útil para el agendamiento (RF-02): filtrar terapeutas por especialidad
    List<Fisioterapeuta> findByEspecialidadIgnoreCase(String especialidad);

    // Búsqueda para el admin en el panel de gestión de personal
    List<Fisioterapeuta> findByNombreCompletoContainingIgnoreCase(String nombre);
}