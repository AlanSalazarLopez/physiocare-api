package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.cita.CancelarCitaRequest;
import com.physiocare.physiocare.dto.cita.CitaRequest;
import com.physiocare.physiocare.dto.cita.CitaResponse;
import com.physiocare.physiocare.dto.cita.PagoAsistenciaUpdateRequest;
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

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<CitaResponse>> listarTodas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) String estado) {
        return ResponseEntity.ok(citaService.listarTodas(fecha, estado));
    }

    @PostMapping("/agendar")
    @PreAuthorize("hasAnyRole('PACIENTE', 'ADMIN')")
    public ResponseEntity<CitaResponse> agendarCita(@Valid @RequestBody CitaRequest request) {
        CitaResponse citaGuardada = citaService.agendarCita(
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
    public ResponseEntity<CitaResponse> reprogramarCita(
            @PathVariable Long id,
            @Valid @RequestBody CitaRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        CitaResponse citaReprogramada = citaService.reprogramarCita(
                id,
                request.getFecha(),
                request.getHoraInicio(),
                request.getHoraFin(),
                principal.getUsuario()
        );
        return ResponseEntity.ok(citaReprogramada);
    }

    // El cuerpo {motivo} es opcional: sin cuerpo la cita se cancela igual.
    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('PACIENTE', 'ADMIN')")
    public ResponseEntity<CitaResponse> cancelarCita(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid CancelarCitaRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        String motivo = (request != null) ? request.getMotivo() : null;
        return ResponseEntity.ok(citaService.cancelarCita(id, motivo, principal.getUsuario()));
    }

    @PatchMapping("/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<CitaResponse> confirmarCita(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.confirmarCita(id, principal.getUsuario()));
    }

    @PatchMapping("/{id}/asistencia")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @citaSecurity.esFisioterapeutaDeCita(#id, principal.username))")
    public ResponseEntity<CitaResponse> registrarAsistencia(
            @PathVariable Long id,
            @Valid @RequestBody PagoAsistenciaUpdateRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.registrarAsistencia(
                id, request.getEstadoAsistencia(), principal.getUsuario()));
    }

    @PatchMapping("/{id}/pago")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @citaSecurity.esFisioterapeutaDeCita(#id, principal.username))")
    public ResponseEntity<CitaResponse> registrarPago(
            @PathVariable Long id,
            @Valid @RequestBody PagoAsistenciaUpdateRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(citaService.registrarPago(
                id, request.getMonto(), request.getMetodoPago(),
                request.getReferenciaPago(), principal.getUsuario()));
    }

    @GetMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA') or #idPaciente == principal.usuario.idUsuario")
    public ResponseEntity<List<CitaResponse>> listarPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(citaService.listarPorPaciente(idPaciente));
    }

    @GetMapping("/fisioterapeuta/{idFisioterapeuta}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<List<CitaResponse>> listarPorFisioterapeuta(@PathVariable Long idFisioterapeuta) {
        return ResponseEntity.ok(citaService.listarPorFisioterapeuta(idFisioterapeuta));
    }

    @GetMapping("/fisioterapeuta/{idFisioterapeuta}/fecha")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<List<CitaResponse>> listarPorFisioterapeutaYFecha(
            @PathVariable Long idFisioterapeuta,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(citaService.listarPorFisioterapeutaYFecha(idFisioterapeuta, fecha));
    }

    @GetMapping("/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<CitaResponse>> listarPorEstado(@RequestParam String estado) {
        return ResponseEntity.ok(citaService.listarPorEstado(estado));
    }
}