package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.model.ExpedienteClinico;
import com.physiocare.physiocare.service.ExpedienteClinicoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/expedientes")
@RequiredArgsConstructor
public class ExpedienteClinicoController {

    private final ExpedienteClinicoService expedienteClinicoService;

    @GetMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @expedienteSecurity.esFisioterapeutaAsignadoAPaciente(#idPaciente, principal.username))")
    public ResponseEntity<ExpedienteClinico> obtenerPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(expedienteClinicoService.obtenerPorPaciente(idPaciente));
    }
}