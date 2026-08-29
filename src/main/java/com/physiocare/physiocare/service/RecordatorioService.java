package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.ReglaNegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.model.Recordatorio;
import com.physiocare.physiocare.repository.CitaRepository;
import com.physiocare.physiocare.repository.RecordatorioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecordatorioService {

    private static final String ESTADO_PENDIENTE = "PENDIENTE";

    private final RecordatorioRepository recordatorioRepository;
    private final CitaRepository citaRepository;

    @Transactional
    public Recordatorio crearRecordatorio(Long idCita, String canal) {
        if (!"EMAIL".equals(canal) && !"SMS".equals(canal) && !"WHATSAPP".equals(canal)) {
            throw new ReglaNegocioException("Canal inválido. Valores permitidos: EMAIL, SMS, WHATSAPP");
        }

        Cita cita = citaRepository.findById(idCita)
                .orElseThrow(() -> new ResourceNotFoundException("Cita", idCita.toString()));

        Recordatorio r = new Recordatorio();
        r.setCita(cita);
        r.setCanal(canal);
        r.setFechaEnvio(LocalDateTime.now());
        r.setEstadoEnvio(ESTADO_PENDIENTE);

        return recordatorioRepository.save(r);
    }

    @Transactional(readOnly = true)
    public List<Recordatorio> obtenerPorCita(Long idCita) {
        return recordatorioRepository.findByCitaIdCita(idCita);
    }
}