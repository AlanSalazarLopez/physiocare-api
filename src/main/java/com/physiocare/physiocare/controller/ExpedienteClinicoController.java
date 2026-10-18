package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.expediente.ExpedienteRequest;
import com.physiocare.physiocare.dto.expediente.ExpedienteResponse;
import com.physiocare.physiocare.dto.expediente.ExpedienteResumenResponse;
import com.physiocare.physiocare.dto.expediente.ExpedienteUpdateRequest;
import com.physiocare.physiocare.service.ExpedienteClinicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/expedientes")
@RequiredArgsConstructor
public class ExpedienteClinicoController {

     private final ExpedienteClinicoService expedienteClinicoService;

     @PostMapping
     @PreAuthorize("hasRole('ADMIN')")
     public ResponseEntity<ExpedienteResponse> crearExpediente(@Valid @RequestBody ExpedienteRequest request) {
         ExpedienteResponse expediente = expedienteClinicoService.crearExpediente(
                 request.getIdPaciente(),
                 request.getAntecedentes(),
                 request.getDiagnostico()
         );
         return ResponseEntity.status(HttpStatus.CREATED).body(expediente);
     }

     // B3
     @GetMapping
     @PreAuthorize("hasRole('ADMIN')")
     public ResponseEntity<List<ExpedienteResumenResponse>> listarExpedientes() {
         return ResponseEntity.ok(expedienteClinicoService.listar());
     }

     @GetMapping("/paciente/{idPaciente}")
     @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @expedienteSecurity.esFisioterapeutaAsignadoAPaciente(#idPaciente, principal.username))")
     public ResponseEntity<ExpedienteResponse> obtenerPorPaciente(@PathVariable Long idPaciente) {
         return ResponseEntity.ok(expedienteClinicoService.obtenerPorPaciente(idPaciente));
     }

     // B2
     @PutMapping("/{idExpediente}")
     @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @expedienteSecurity.esFisioterapeutaAsignado(#idExpediente, principal.username))")
     public ResponseEntity<ExpedienteResponse> actualizarExpediente(@PathVariable Long idExpediente,
                                                                    @Valid @RequestBody ExpedienteUpdateRequest request) {
         return ResponseEntity.ok(expedienteClinicoService.actualizarExpediente(idExpediente, request));
     }
}