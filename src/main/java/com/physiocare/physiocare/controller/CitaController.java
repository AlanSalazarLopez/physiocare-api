package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.cita.CitaRequest;
import com.physiocare.physiocare.dto.cita.PagoAsistenciaUpdateRequest;
import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.CitaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
@RequiredArgsConstructor
public class CitaController {

    private final CitaService citaService;

    @PostMapping("/agendar")
    @PreAuthorize("hasAnyRole('PACIENTE', 'ADMIN')")
    public ResponseEntity<Cita> agendarCita(@Valid @RequestBody CitaRequest request) {
        Cita citaGuardada = citaService.agendarCita(
                request.getIdPaciente(),
                request.getIdFisioterapeuta(),
                request.getFecha(),
                request.getHoraInicio(),
                request.getHoraFin(),
                request.getMotivo()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(citaGuardada);
    }

    @PutMapping("/{id}/reprogramar")
    @PreAuthorize("hasAnyRole('PACIENTE', 'ADMIN')")
    public ResponseEntity<Cita> reprogramarCita(
            @PathVariable Long id,
            @Valid @RequestBody CitaRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        Cita citaReprogramada = citaService.reprogramarCita(
                id,
                request.getFecha(),
                request.getHoraInicio(),
                request.getHoraFin(),
                principal.getUsuario()
        );
        return ResponseEntity.ok(citaReprogramada);
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('PACIENTE', 'ADMIN')")
    public ResponseEntity<Cita> cancelarCita(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.cancelarCita(id, principal.getUsuario()));
    }

    @PatchMapping("/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<Cita> confirmarCita(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.confirmarCita(id, principal.getUsuario()));
    }

    @PatchMapping("/{id}/asistencia")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @citaSecurity.esFisioterapeutaDeCita(#id, principal.username))")
    public ResponseEntity<Cita> registrarAsistencia(
            @PathVariable Long id,
            @Valid @RequestBody PagoAsistenciaUpdateRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.registrarAsistencia(
                id, request.getEstadoAsistencia(), principal.getUsuario()));
    }

    @PatchMapping("/{id}/pago")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @citaSecurity.esFisioterapeutaDeCita(#id, principal.username))")
    public ResponseEntity<Cita> registrarPago(
            @PathVariable Long id,
            @Valid @RequestBody PagoAsistenciaUpdateRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.registrarPago(
                id, request.getMonto(), request.getMetodoPago(),
                request.getReferenciaPago(), principal.getUsuario()));
    }

    @GetMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA') or #idPaciente == principal.usuario.idUsuario")
    public ResponseEntity<List<Cita>> listarPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(citaService.listarPorPaciente(idPaciente));
    }

    @GetMapping("/fisioterapeuta/{idFisioterapeuta}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<List<Cita>> listarPorFisioterapeuta(@PathVariable Long idFisioterapeuta) {
        return ResponseEntity.ok(citaService.listarPorFisioterapeuta(idFisioterapeuta));
    }

    @GetMapping("/fisioterapeuta/{idFisioterapeuta}/fecha")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<List<Cita>> listarPorFisioterapeutaYFecha(
            @PathVariable Long idFisioterapeuta,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(citaService.listarPorFisioterapeutaYFecha(idFisioterapeuta, fecha));
    }

    @GetMapping("/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Cita>> listarPorEstado(@RequestParam String estado) {
        return ResponseEntity.ok(citaService.listarPorEstado(estado));
    }
}