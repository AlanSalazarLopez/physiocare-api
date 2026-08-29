package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.tratamiento.TratamientoRequest;
import jakarta.validation.Valid;
import com.physiocare.physiocare.model.Tratamiento;
import com.physiocare.physiocare.service.TratamientoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tratamientos")
@RequiredArgsConstructor
public class TratamientoController {

    private final TratamientoService tratamientoService;

    @PostMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<Tratamiento> crearTratamiento(
            @PathVariable Long idPaciente,
            @Valid @RequestBody TratamientoRequest request) {

        Tratamiento tratamiento = tratamientoService.crearTratamiento(
                idPaciente,
                request.getNombreTratamiento(),
                request.getDescripcion(),
                request.getFechaInicio(),
                request.getFechaFin());

        return ResponseEntity.status(HttpStatus.CREATED).body(tratamiento);
    }

    @GetMapping("/paciente/{idPaciente}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA') or #idPaciente == principal.idUsuario")
    public ResponseEntity<List<Tratamiento>> obtenerPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(tratamientoService.obtenerPorPaciente(idPaciente));
    }

    @GetMapping("/paciente/{idPaciente}/activos")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA') or #idPaciente == principal.idUsuario")
    public ResponseEntity<List<Tratamiento>> obtenerActivosPorPaciente(@PathVariable Long idPaciente) {
        return ResponseEntity.ok(tratamientoService.obtenerActivosPorPaciente(idPaciente));
    }
}