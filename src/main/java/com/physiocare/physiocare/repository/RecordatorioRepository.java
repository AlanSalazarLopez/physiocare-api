package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Recordatorio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecordatorioRepository extends JpaRepository<Recordatorio, Long> {

    // Todos los recordatorios ligados a una cita
    List<Recordatorio> findByCitaIdCita(Long idCita);

    // Para el job/servicio que reintenta envíos fallidos o marca pendientes
    List<Recordatorio> findByEstadoEnvio(String estadoEnvio);

    // Filtrado por canal de envío (EMAIL, SMS, WHATSAPP)
    List<Recordatorio> findByCanal(String canal);
}