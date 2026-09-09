package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.ReglaNegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.ExpedienteClinico;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.NotaEvolucion;
import com.physiocare.physiocare.repository.ExpedienteClinicoRepository;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import com.physiocare.physiocare.repository.NotaEvolucionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class NotaEvolucionService {

     private final NotaEvolucionRepository notaRepository;
     private final ExpedienteClinicoRepository expedienteRepository;
     private final FisioterapeutaRepository fisioterapeutaRepository;

     /**
      * RF-04: Crear una nota de evolución SOAP vinculada a un expediente y fisioterapeuta.
      */
     @Transactional
     public NotaEvolucion crearNota(Long idExpediente,
                                   Long idFisioterapeuta,
                                   String subjetivo,
                                   String objetivo,
                                   String planTratamiento) {
              
          if (subjetivo == null || subjetivo.isBlank()) {
              throw new ReglaNegocioException("Subjetivo obligatorio");
          }
          if (objetivo == null || objetivo.isBlank()) {
              throw new ReglaNegocioException("Objetivo obligatorio");
          }
          if (planTratamiento == null || planTratamiento.isBlank()) {
              throw new ReglaNegocioException("Plan obligatorio");
          }

          ExpedienteClinico expediente = expedienteRepository.findById(idExpediente)
                  .orElseThrow(() -> new ResourceNotFoundException("Expediente", idExpediente.toString()));

          Fisioterapeuta fisio = fisioterapeutaRepository.findById(idFisioterapeuta)
                  .orElseThrow(() -> new ResourceNotFoundException("Fisioterapeuta", idFisioterapeuta.toString()));

          NotaEvolucion nota = new NotaEvolucion();
          nota.setExpediente(expediente);
          nota.setFisioterapeuta(fisio);
          nota.setFecha(LocalDate.now());
          nota.setSubjetivo(subjetivo);
          nota.setObjetivo(objetivo);
          nota.setPlanTratamiento(planTratamiento);

          return notaRepository.save(nota);
     }

     /**
      * Obtener el historial de notas paginado, ordenado por fecha descendente.
      */
     @Transactional(readOnly = true)
     public Page<NotaEvolucion> obtenerNotasPorExpediente(Long idExpediente, Pageable pageable) {
         if (!expedienteRepository.existsById(idExpediente)) {
             throw new ResourceNotFoundException("Expediente", idExpediente.toString());
         }
         return notaRepository.findByExpedienteIdExpedienteOrderByFechaDesc(idExpediente, pageable);
     }
}