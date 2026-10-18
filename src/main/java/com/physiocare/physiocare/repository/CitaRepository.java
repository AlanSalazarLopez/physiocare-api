package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Cita;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    // Nota: los métodos de listado llevan @EntityGraph porque las respuestas (CitaResponse)
    // leen el nombre del paciente y del fisioterapeuta; sin esto se dispararía una consulta
    // adicional por cada fila (N+1).

    // Agenda de un paciente (portal de autoservicio)
    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByPacienteIdUsuario(Long idPaciente);

    // Agenda completa de un fisioterapeuta
    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByFisioterapeutaIdUsuario(Long idFisioterapeuta);

    // Agenda de un fisioterapeuta en un día específico (vista de calendario)
    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByFisioterapeutaIdUsuarioAndFecha(Long idFisioterapeuta, LocalDate fecha);

    // Filtrado por estado de la cita (PENDIENTE, CONFIRMADA, COMPLETADA, CANCELADA)
    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByEstado(String estado);

    // Filtrado para el módulo financiero: citas con pago pendiente/pagado
    List<Cita> findByEstadoPago(String estadoPago);

    // --- Listado general para ADMIN (B5): una consulta por combinación de filtros ---

    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findAllByOrderByFechaAscHoraInicioAsc();

    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByFechaOrderByHoraInicioAsc(LocalDate fecha);

    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByEstadoOrderByFechaAscHoraInicioAsc(String estado);

    @EntityGraph(attributePaths = {"paciente", "fisioterapeuta"})
    List<Cita> findByFechaAndEstadoOrderByHoraInicioAsc(LocalDate fecha, String estado);

    /**
     * Valida si existe al menos una cita asociada entre el paciente y el fisioterapeuta.
     * Utilizado por ExpedienteSecurity para validar la asignación del profesional.
     */
    boolean existsByPacienteIdUsuarioAndFisioterapeutaUsuarioNombreUsuario(
            Long idUsuarioPaciente, String nombreUsuarioFisio);

    /**
     * Valida traslapes de horario al AGENDAR una cita nueva (RF-02).
     * Dos rangos se traslapan si: inicioNuevo < finExistente AND finNuevo > inicioExistente.
     * Se ignoran las citas CANCELADAS porque liberan el horario.
     *
     * @param idFisioterapeuta id del fisioterapeuta a validar
     * @param fecha            fecha de la cita propuesta
     * @param horaInicio       hora de inicio propuesta
     * @param horaFin          hora de fin propuesta
     * @return lista de citas que chocan con el horario propuesto; si no está vacía,
     *         el horario NO está disponible
     */
    @Query("SELECT c FROM Cita c " +
           "WHERE c.fisioterapeuta.idUsuario = :idFisioterapeuta " +
           "AND c.fecha = :fecha " +
           "AND c.estado <> 'CANCELADA' " +
           "AND c.horaInicio < :horaFin " +
           "AND c.horaFin > :horaInicio")
    List<Cita> findSolapamientos(@Param("idFisioterapeuta") Long idFisioterapeuta,
                                  @Param("fecha") LocalDate fecha,
                                  @Param("horaInicio") LocalTime horaInicio,
                                  @Param("horaFin") LocalTime horaFin);

    /**
     * Misma validación de traslapes, pero excluyendo la propia cita.
     * Necesaria cuando se REAGENDA/EDITA una cita existente: sin este método,
     * findSolapamientos siempre encontraría la cita contra sí misma.
     *
     * @param idFisioterapeuta id del fisioterapeuta a validar
     * @param fecha            fecha de la cita propuesta
     * @param horaInicio       hora de inicio propuesta
     * @param horaFin          hora de fin propuesta
     * @param idCita           id de la cita que se está editando (se excluye de la comparación)
     * @return lista de citas que chocan con el horario propuesto; si no está vacía,
     *         el horario NO está disponible
     */
    @Query("SELECT c FROM Cita c " +
           "WHERE c.fisioterapeuta.idUsuario = :idFisioterapeuta " +
           "AND c.fecha = :fecha " +
           "AND c.estado <> 'CANCELADA' " +
           "AND c.idCita <> :idCita " +
           "AND c.horaInicio < :horaFin " +
           "AND c.horaFin > :horaInicio")
    List<Cita> findSolapamientosExcluyendoCita(@Param("idFisioterapeuta") Long idFisioterapeuta,
                                                @Param("fecha") LocalDate fecha,
                                                @Param("horaInicio") LocalTime horaInicio,
                                                @Param("horaFin") LocalTime horaFin,
                                                @Param("idCita") Long idCita);
}