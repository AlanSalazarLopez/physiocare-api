package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.recordatorio.RecordatorioRequest;
import com.physiocare.physiocare.model.Recordatorio;
import com.physiocare.physiocare.service.RecordatorioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recordatorios")
@RequiredArgsConstructor
public class RecordatorioController {

    private final RecordatorioService recordatorioService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<Recordatorio> crearRecordatorio(@Valid @RequestBody RecordatorioRequest request) {
        Recordatorio recordatorio = recordatorioService.crearRecordatorio(
                request.getIdCita(),
                request.getCanal()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(recordatorio);
    }

    @GetMapping("/cita/{idCita}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA', 'PACIENTE')")
    public ResponseEntity<List<Recordatorio>> obtenerPorCita(@PathVariable Long idCita) {
        return ResponseEntity.ok(recordatorioService.obtenerPorCita(idCita));
    }
}