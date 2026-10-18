package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.cita.CitaResponse;
import com.physiocare.physiocare.exception.AccesoNoAutorizadoException;
import com.physiocare.physiocare.exception.CitaNoDisponibleException;
import com.physiocare.physiocare.exception.NegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.repository.CitaRepository;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CitaService {

    private static final String ESTADO_PENDIENTE = "PENDIENTE";
    private static final String ESTADO_CONFIRMADA = "CONFIRMADA";
    private static final String ESTADO_COMPLETADA = "COMPLETADA";
    private static final String ESTADO_CANCELADA = "CANCELADA";

    private static final Set<String> ESTADOS_VALIDOS =
            Set.of(ESTADO_PENDIENTE, ESTADO_CONFIRMADA, ESTADO_COMPLETADA, ESTADO_CANCELADA);

    private static final String ASISTENCIA_PENDIENTE = "PENDIENTE";
    private static final String ASISTENCIA_ASISTIO = "ASISTIO";
    private static final String ASISTENCIA_NO_ASISTIO = "NO_ASISTIO";

    private static final String PAGO_PENDIENTE = "PENDIENTE";
    private static final String PAGO_PAGADO = "PAGADO";

    private static final String ROL_ADMIN = "ADMIN";
    private static final String ROL_FISIOTERAPEUTA = "FISIOTERAPEUTA";

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final FisioterapeutaRepository fisioterapeutaRepository;

    @Transactional
    public CitaResponse agendarCita(Long idPaciente, Long idFisioterapeuta, LocalDate fecha,
                                    LocalTime horaInicio, LocalTime horaFin, String motivo) {
        validarRangoHorario(horaInicio, horaFin);
        
        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente", idPaciente));
        
        Fisioterapeuta fisioterapeuta = fisioterapeutaRepository.findById(idFisioterapeuta)
                .orElseThrow(() -> new ResourceNotFoundException("Fisioterapeuta", idFisioterapeuta));

        verificarDisponibilidad(idFisioterapeuta, fecha, horaInicio, horaFin);

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setFisioterapeuta(fisioterapeuta);
        cita.setFecha(fecha);
        cita.setHoraInicio(horaInicio);
        cita.setHoraFin(horaFin);
        cita.setMotivo(motivo);
        cita.setEstado(ESTADO_PENDIENTE);
        cita.setEstadoAsistencia(ASISTENCIA_PENDIENTE);
        cita.setEstadoPago(PAGO_PENDIENTE);

        return aRespuesta(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse reprogramarCita(Long idCita, LocalDate nuevaFecha, LocalTime nuevaHoraInicio,
                                        LocalTime nuevaHoraFin, Usuario usuarioAutenticado) {
        validarRangoHorario(nuevaHoraInicio, nuevaHoraFin);
        
        Cita cita = obtenerCitaOLanzar(idCita);
        validarPropietarioDeCitaOAdmin(cita, usuarioAutenticado);

        if (ESTADO_CANCELADA.equals(cita.getEstado()) || ESTADO_COMPLETADA.equals(cita.getEstado())) {
            throw new NegocioException("No se puede reprogramar una cita en estado " + cita.getEstado() + ".");
        }

        List<Cita> traslapes = citaRepository.findSolapamientosExcluyendoCita(
                cita.getFisioterapeuta().getIdUsuario(), nuevaFecha, nuevaHoraInicio, nuevaHoraFin, idCita);

        if (!traslapes.isEmpty()) {
            throw new CitaNoDisponibleException(cita.getFisioterapeuta().getIdUsuario(), nuevaFecha, nuevaHoraInicio, nuevaHoraFin);
        }

        cita.setFecha(nuevaFecha);
        cita.setHoraInicio(nuevaHoraInicio);
        cita.setHoraFin(nuevaHoraFin);
        cita.setEstado(ESTADO_PENDIENTE);

        return aRespuesta(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse cancelarCita(Long idCita, String motivo, Usuario usuarioAutenticado) {
        Cita cita = obtenerCitaOLanzar(idCita);
        validarPropietarioDeCitaOAdmin(cita, usuarioAutenticado);

        if (ESTADO_COMPLETADA.equals(cita.getEstado())) {
            throw new NegocioException("No se puede cancelar una cita ya completada.");
        }

        cita.setEstado(ESTADO_CANCELADA);
        cita.setMotivoCancelacion(normalizarTexto(motivo));
        return aRespuesta(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse confirmarCita(Long idCita, Usuario usuarioAutenticado) {
        validarRolEsAdminOFisioterapeuta(usuarioAutenticado);
        Cita cita = obtenerCitaOLanzar(idCita);

        if (!ESTADO_PENDIENTE.equals(cita.getEstado())) {
            throw new NegocioException("Solo se puede confirmar una cita en estado PENDIENTE.");
        }

        cita.setEstado(ESTADO_CONFIRMADA);
        return aRespuesta(citaRepository.save(cita));
    }

    private void verificarDisponibilidad(Long idFisioterapeuta, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        List<Cita> traslapes = citaRepository.findSolapamientos(idFisioterapeuta, fecha, horaInicio, horaFin);
        if (!traslapes.isEmpty()) {
            throw new CitaNoDisponibleException(idFisioterapeuta, fecha, horaInicio, horaFin);
        }
    }

    private void validarRangoHorario(LocalTime horaInicio, LocalTime horaFin) {
        if (horaInicio == null || horaFin == null || !horaInicio.isBefore(horaFin)) {
            throw new NegocioException("La hora de inicio debe ser anterior a la hora de fin.");
        }
    }

    private void validarPropietarioDeCitaOAdmin(Cita cita, Usuario usuarioAutenticado) {
        boolean esAdmin = ROL_ADMIN.equals(usuarioAutenticado.getRol().getNombreRol());
        boolean esDueno = cita.getPaciente().getIdUsuario().equals(usuarioAutenticado.getIdUsuario());

        if (!esAdmin && !esDueno) {
            throw new AccesoNoAutorizadoException("Solo puedes gestionar tus propias citas.");
        }
    }

    private void validarRolEsAdminOFisioterapeuta(Usuario usuarioAutenticado) {
        String rol = usuarioAutenticado.getRol().getNombreRol();
        if (!ROL_ADMIN.equals(rol) && !ROL_FISIOTERAPEUTA.equals(rol)) {
            throw new AccesoNoAutorizadoException("Solo un administrador o fisioterapeuta puede realizar esta acción.");
        }
    }

    @Transactional
    public CitaResponse registrarAsistencia(Long idCita, String estadoAsistencia, Usuario usuarioAutenticado) {
        validarRolEsAdminOFisioterapeuta(usuarioAutenticado);

        if (!ASISTENCIA_ASISTIO.equals(estadoAsistencia) && !ASISTENCIA_NO_ASISTIO.equals(estadoAsistencia)) {
            throw new NegocioException("estadoAsistencia debe ser ASISTIO o NO_ASISTIO.");
        }

        Cita cita = obtenerCitaOLanzar(idCita);
        cita.setEstadoAsistencia(estadoAsistencia);
        cita.setFechaRegistroAsistencia(LocalDateTime.now());
        return aRespuesta(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse registrarPago(Long idCita, BigDecimal monto, String metodoPago, String referenciaPago, Usuario usuarioAutenticado) {
        validarRolEsAdminOFisioterapeuta(usuarioAutenticado);

        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new NegocioException("El monto registrado debe ser un valor positivo.");
        }

        Cita cita = obtenerCitaOLanzar(idCita);

        if (!PAGO_PENDIENTE.equals(cita.getEstadoPago())) {
            throw new NegocioException("Esta cita ya tiene un pago registrado (estado: " + cita.getEstadoPago() + ").");
        }

        cita.setMonto(monto);
        cita.setMetodoPago(metodoPago);
        cita.setReferenciaPago(referenciaPago);
        cita.setEstadoPago(PAGO_PAGADO);
        cita.setFechaPago(LocalDateTime.now());
        return aRespuesta(citaRepository.save(cita));
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarPorPaciente(Long idPaciente) {
        return aRespuestas(citaRepository.findByPacienteIdUsuario(idPaciente));
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarPorFisioterapeuta(Long idFisioterapeuta) {
        return aRespuestas(citaRepository.findByFisioterapeutaIdUsuario(idFisioterapeuta));
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarPorFisioterapeutaYFecha(Long idFisioterapeuta, LocalDate fecha) {
        return aRespuestas(citaRepository.findByFisioterapeutaIdUsuarioAndFecha(idFisioterapeuta, fecha));
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarPorEstado(String estado) {
        return aRespuestas(citaRepository.findByEstado(estado));
    }

    /**
     * B5: listado general para ADMIN. Ambos filtros son opcionales y combinables.
     * Un estado vacío se trata como "sin filtro"; un estado desconocido es un error de negocio (422).
     */
    @Transactional(readOnly = true)
    public List<CitaResponse> listarTodas(LocalDate fecha, String estado) {
        String estadoFiltro = normalizarEstadoFiltro(estado);

        List<Cita> citas;
        if (fecha != null && estadoFiltro != null) {
            citas = citaRepository.findByFechaAndEstadoOrderByHoraInicioAsc(fecha, estadoFiltro);
        } else if (fecha != null) {
            citas = citaRepository.findByFechaOrderByHoraInicioAsc(fecha);
        } else if (estadoFiltro != null) {
            citas = citaRepository.findByEstadoOrderByFechaAscHoraInicioAsc(estadoFiltro);
        } else {
            citas = citaRepository.findAllByOrderByFechaAscHoraInicioAsc();
        }
        return aRespuestas(citas);
    }

    private Cita obtenerCitaOLanzar(Long idCita) {
        return citaRepository.findById(idCita)
                .orElseThrow(() -> new ResourceNotFoundException("Cita", idCita));
    }

    // Recorta espacios; un texto vacío o en blanco se guarda como null.
    private String normalizarTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private String normalizarEstadoFiltro(String estado) {
        String limpio = normalizarTexto(estado);
        if (limpio == null) {
            return null;
        }
        String mayusculas = limpio.toUpperCase(Locale.ROOT);
        if (!ESTADOS_VALIDOS.contains(mayusculas)) {
            throw new NegocioException("Estado inválido. Debe ser PENDIENTE, CONFIRMADA, COMPLETADA o CANCELADA.");
        }
        return mayusculas;
    }

    private List<CitaResponse> aRespuestas(List<Cita> citas) {
        return citas.stream().map(this::aRespuesta).toList();
    }

    // Aplana la entidad: nombres e ids del paciente y del fisioterapeuta, sin exponer sus entidades.
    private CitaResponse aRespuesta(Cita cita) {
        return CitaResponse.builder()
                .idCita(cita.getIdCita())
                .idPaciente(cita.getPaciente().getIdUsuario())
                .nombrePaciente(cita.getPaciente().getNombreCompleto())
                .idFisioterapeuta(cita.getFisioterapeuta().getIdUsuario())
                .nombreFisioterapeuta(cita.getFisioterapeuta().getNombreCompleto())
                .fecha(cita.getFecha())
                .horaInicio(cita.getHoraInicio())
                .horaFin(cita.getHoraFin())
                .estado(cita.getEstado())
                .motivo(cita.getMotivo())
                .motivoCancelacion(cita.getMotivoCancelacion())
                .estadoAsistencia(cita.getEstadoAsistencia())
                .fechaRegistroAsistencia(cita.getFechaRegistroAsistencia())
                .monto(cita.getMonto())
                .metodoPago(cita.getMetodoPago())
                .estadoPago(cita.getEstadoPago())
                .fechaPago(cita.getFechaPago())
                .referenciaPago(cita.getReferenciaPago())
                .build();
    }
}