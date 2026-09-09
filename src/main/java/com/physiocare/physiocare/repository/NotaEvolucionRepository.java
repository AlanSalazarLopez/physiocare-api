package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.NotaEvolucion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotaEvolucionRepository extends JpaRepository<NotaEvolucion, Long> {

     // Historial clínico completo de un expediente, más reciente primero (RF-04)
     List<NotaEvolucion> findByExpedienteIdExpedienteOrderByFechaDesc(Long idExpediente);

     // Versión paginada del historial clínico, más reciente primero
     Page<NotaEvolucion> findByExpedienteIdExpedienteOrderByFechaDesc(Long idExpediente, Pageable pageable);

     // Notas registradas por un fisioterapeuta específico
     List<NotaEvolucion> findByFisioterapeutaIdUsuario(Long idFisioterapeuta);
}