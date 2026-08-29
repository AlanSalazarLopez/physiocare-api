package com.physiocare.physiocare.service;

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

@Service
@RequiredArgsConstructor
public class CitaService {

    private static final String ESTADO_PENDIENTE = "PENDIENTE";
    private static final String ESTADO_CONFIRMADA = "CONFIRMADA";
    private static final String ESTADO_COMPLETADA = "COMPLETADA";
    private static final String ESTADO_CANCELADA = "CANCELADA";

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
    public Cita agendarCita(Long idPaciente, Long idFisioterapeuta, LocalDate fecha,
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

        return citaRepository.save(cita);
    }

    @Transactional
    public Cita reprogramarCita(Long idCita, LocalDate nuevaFecha, LocalTime nuevaHoraInicio,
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

        return citaRepository.save(cita);
    }

    @Transactional
    public Cita cancelarCita(Long idCita, Usuario usuarioAutenticado) {
        Cita cita = obtenerCitaOLanzar(idCita);
        validarPropietarioDeCitaOAdmin(cita, usuarioAutenticado);

        if (ESTADO_COMPLETADA.equals(cita.getEstado())) {
            throw new NegocioException("No se puede cancelar una cita ya completada.");
        }

        cita.setEstado(ESTADO_CANCELADA);
        return citaRepository.save(cita);
    }

    @Transactional
    public Cita confirmarCita(Long idCita, Usuario usuarioAutenticado) {
        validarRolEsAdminOFisioterapeuta(usuarioAutenticado);
        Cita cita = obtenerCitaOLanzar(idCita);

        if (!ESTADO_PENDIENTE.equals(cita.getEstado())) {
            throw new NegocioException("Solo se puede confirmar una cita en estado PENDIENTE.");
        }

        cita.setEstado(ESTADO_CONFIRMADA);
        return citaRepository.save(cita);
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
    public Cita registrarAsistencia(Long idCita, String estadoAsistencia, Usuario usuarioAutenticado) {
        validarRolEsAdminOFisioterapeuta(usuarioAutenticado);

        if (!ASISTENCIA_ASISTIO.equals(estadoAsistencia) && !ASISTENCIA_NO_ASISTIO.equals(estadoAsistencia)) {
            throw new NegocioException("estadoAsistencia debe ser ASISTIO o NO_ASISTIO.");
        }

        Cita cita = obtenerCitaOLanzar(idCita);
        cita.setEstadoAsistencia(estadoAsistencia);
        cita.setFechaRegistroAsistencia(LocalDateTime.now());
        return citaRepository.save(cita);
    }

    @Transactional
    public Cita registrarPago(Long idCita, BigDecimal monto, String metodoPago, String referenciaPago, Usuario usuarioAutenticado) {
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
        return citaRepository.save(cita);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPorPaciente(Long idPaciente) {
        return citaRepository.findByPacienteIdUsuario(idPaciente);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPorFisioterapeuta(Long idFisioterapeuta) {
        return citaRepository.findByFisioterapeutaIdUsuario(idFisioterapeuta);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPorFisioterapeutaYFecha(Long idFisioterapeuta, LocalDate fecha) {
        return citaRepository.findByFisioterapeutaIdUsuarioAndFecha(idFisioterapeuta, fecha);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPorEstado(String estado) {
        return citaRepository.findByEstado(estado);
    }

    private Cita obtenerCitaOLanzar(Long idCita) {
        return citaRepository.findById(idCita)
                .orElseThrow(() -> new ResourceNotFoundException("Cita", idCita));
    }
}