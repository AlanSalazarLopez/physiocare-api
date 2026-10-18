package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.paciente.PacienteCreadoResponse;
import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import com.physiocare.physiocare.dto.paciente.PacienteResponse;
import com.physiocare.physiocare.service.PacienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pacientes")
@RequiredArgsConstructor
public class PacienteController {

    private final PacienteService pacienteService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<PacienteCreadoResponse> crearPaciente(@Valid @RequestBody PacienteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pacienteService.crearPacienteAutogenerado(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<List<PacienteResponse>> listarPacientes() {
        return ResponseEntity.ok(pacienteService.obtenerTodos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @pacienteSecurity.esFisioterapeutaAsignado(#id, principal.username)) or (hasRole('PACIENTE') and @pacienteSecurity.esElMismoPaciente(#id, principal.username))")
    public ResponseEntity<PacienteResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(pacienteService.obtenerPorIdResponse(id));
    }

    // B1: editar datos del paciente (no toca usuario ni contraseña)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PacienteResponse> actualizarPaciente(@PathVariable Long id,
                                                               @Valid @RequestBody PacienteRequest request) {
        return ResponseEntity.ok(pacienteService.actualizarPerfil(id, request));
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desactivarPaciente(@PathVariable Long id) {
        pacienteService.desactivarPaciente(id);
        return ResponseEntity.noContent().build();
    }
}