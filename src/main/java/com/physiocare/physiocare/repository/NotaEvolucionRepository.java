package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.NotaEvolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotaEvolucionRepository extends JpaRepository<NotaEvolucion, Long> {

    // Historial clínico completo de un expediente, más reciente primero (RF-04)
    List<NotaEvolucion> findByExpedienteIdExpedienteOrderByFechaDesc(Long idExpediente);

    // Notas registradas por un fisioterapeuta específico
    List<NotaEvolucion> findByFisioterapeutaIdUsuario(Long idFisioterapeuta);
}