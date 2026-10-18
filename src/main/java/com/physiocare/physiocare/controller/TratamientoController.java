package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.tratamiento.TratamientoRequest;
import com.physiocare.physiocare.dto.tratamiento.TratamientoResponse;
import com.physiocare.physiocare.service.TratamientoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tratamientos")
@RequiredArgsConstructor
public class TratamientoController {

    private final TratamientoService tratamientoService;

    @PostMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<TratamientoResponse> crearTratamiento(
            @PathVariable Long idPaciente,
            @Valid @RequestBody TratamientoRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tratamientoService.crearTratamiento(idPaciente, request));
    }

    @PutMapping("/{idTratamiento}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<TratamientoResponse> actualizarTratamiento(
            @PathVariable Long idTratamiento,
            @Valid @RequestBody TratamientoRequest request) {

        return ResponseEntity.ok(tratamientoService.actualizarTratamiento(idTratamiento, request));
    }

    @GetMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA') or #idPaciente == principal.idUsuario")
    public ResponseEntity<List<TratamientoResponse>> obtenerPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(tratamientoService.obtenerPorPaciente(idPaciente));
    }

    @GetMapping("/paciente/{idPaciente}/activos")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA') or #idPaciente == principal.idUsuario")
    public ResponseEntity<List<TratamientoResponse>> obtenerActivosPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(tratamientoService.obtenerActivosPorPaciente(idPaciente));
    }
}