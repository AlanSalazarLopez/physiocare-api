package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.cita.CitaResponse;
import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import com.physiocare.physiocare.exception.NegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.repository.CitaRepository;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;

/** Reservas sin cuenta. El enlace privado es el id de la cita firmado con HMAC. */
@Service
public class ReservaService {

    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    private static final int APERTURA = 9;
    private static final int CIERRE = 18;
    private static final int MAXIMO_POR_TELEFONO = 3;

    private final CitaRepository citas;
    private final PacienteRepository pacientes;
    private final FisioterapeutaRepository fisios;
    private final CitaService citaService;
    private final PacienteService pacienteService;
    private final byte[] secreto;

    public ReservaService(CitaRepository citas, PacienteRepository pacientes, FisioterapeutaRepository fisios,
                          CitaService citaService, PacienteService pacienteService,
                          @Value("${jwt.secret}") String secreto) {
        this.citas = citas;
        this.pacientes = pacientes;
        this.fisios = fisios;
        this.citaService = citaService;
        this.pacienteService = pacienteService;
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
    }

    public record Fisio(Long id, String nombre, String especialidad) {}
    public record Reserva(String token, LocalDate fecha, LocalTime horaInicio, String fisioterapeuta, String estado) {}

    @Transactional(readOnly = true)
    public List<Fisio> fisioterapeutas() {
        return fisios.findAll().stream()
                .filter(f -> "ACTIVO".equals(f.getUsuario().getEstado()))
                .map(f -> new Fisio(f.getIdUsuario(), f.getNombreCompleto(), f.getEspecialidad()))
                .toList();
    }

    /** Horas libres de un día: lunes a viernes, citas de 1 hora. */
    @Transactional(readOnly = true)
    public List<LocalTime> horarios(Long idFisio, LocalDate fecha) {
        LocalDateTime ahora = LocalDateTime.now(ZONA);
        if (fecha.getDayOfWeek().getValue() > 5 || fecha.isBefore(ahora.toLocalDate())
                || fecha.isAfter(ahora.toLocalDate().plusDays(60))) {
            return List.of();
        }
        List<Cita> ocupadas = citas.findByFisioterapeutaIdUsuarioAndFecha(idFisio, fecha).stream()
                .filter(c -> !"CANCELADA".equals(c.getEstado()))
                .toList();
        List<LocalTime> libres = new ArrayList<>();
        for (int h = APERTURA; h < CIERRE; h++) {
            LocalTime inicio = LocalTime.of(h, 0);
            LocalTime fin = inicio.plusHours(1);
            boolean choca = ocupadas.stream()
                    .anyMatch(c -> c.getHoraInicio().isBefore(fin) && c.getHoraFin().isAfter(inicio));
            if (!choca && fecha.atTime(inicio).isAfter(ahora)) {
                libres.add(inicio);
            }
        }
        return libres;
    }

    @Transactional
    public Reserva reservar(PacienteRequest datos, Long idFisio, LocalDate fecha, LocalTime hora, String motivo) {
        if (fisioterapeutas().stream().noneMatch(f -> f.id().equals(idFisio))
                || !horarios(idFisio, fecha).contains(hora)) {
            throw new NegocioException("Ese horario ya no está disponible. Elige otro.");
        }
        LocalDate hoy = LocalDate.now(ZONA);
        long pendientes = pacientes.findByTelefonoAndFechaNacimiento(datos.getTelefono(), datos.getFechaNacimiento())
                .stream()
                .flatMap(p -> citas.findByPacienteIdUsuario(p.getIdUsuario()).stream())
                .filter(c -> !c.getFecha().isBefore(hoy) && !"CANCELADA".equals(c.getEstado()))
                .count();
        if (pendientes >= MAXIMO_POR_TELEFONO) {
            throw new NegocioException("Ya tienes varias citas próximas. Comunícate con la clínica.");
        }
        // Se reutiliza el paciente solo si coinciden teléfono, nacimiento y nombre.
        Long idPaciente = pacientes.findByTelefonoAndFechaNacimiento(datos.getTelefono(), datos.getFechaNacimiento())
                .stream()
                .filter(p -> p.getNombreCompleto().equalsIgnoreCase(datos.getNombreCompleto().trim()))
                .map(p -> p.getIdUsuario())
                .findFirst()
                .orElseGet(() -> pacienteService.crearPacienteAutogenerado(datos).getIdPaciente());

        CitaResponse cita = citaService.agendarCita(idPaciente, idFisio, fecha, hora, hora.plusHours(1), motivo);
        return respuesta(citas.findById(cita.getIdCita()).orElseThrow());
    }

    @Transactional(readOnly = true)
    public Reserva consultar(String token) {
        return respuesta(porToken(token));
    }

    @Transactional
    public Reserva cancelar(String token) {
        Cita cita = porToken(token);
        if ("COMPLETADA".equals(cita.getEstado())) {
            throw new NegocioException("Esta cita ya se realizó.");
        }
        cita.setEstado("CANCELADA");
        cita.setMotivoCancelacion("Cancelada desde el enlace de reserva");
        return respuesta(cita);
    }

    @Transactional(readOnly = true)
    public String tokenDe(Long idCita) {
        if (!citas.existsById(idCita)) {
            throw new ResourceNotFoundException("Cita", idCita);
        }
        return firmar(idCita);
    }

    private Cita porToken(String token) {
        String[] partes = token == null ? new String[0] : token.split("\\.", 2);
        if (partes.length == 2 && partes[0].matches("\\d{1,18}")) {
            Long id = Long.valueOf(partes[0]);
            if (MessageDigest.isEqual(firmar(id).getBytes(), token.getBytes())) {
                Cita cita = citas.findById(id).orElseThrow(() -> new ResourceNotFoundException("Cita", id));
                if (!cita.getFecha().isBefore(LocalDate.now(ZONA))) {
                    return cita;
                }
            }
        }
        throw new NegocioException("El enlace no es válido o ya venció.");
    }

    private String firmar(Long id) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            byte[] firma = mac.doFinal(("reserva:" + id).getBytes(StandardCharsets.UTF_8));
            return id + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(firma);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private Reserva respuesta(Cita c) {
        return new Reserva(firmar(c.getIdCita()), c.getFecha(), c.getHoraInicio(),
                c.getFisioterapeuta().getNombreCompleto(), c.getEstado());
    }
}
