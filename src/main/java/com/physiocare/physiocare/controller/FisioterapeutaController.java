package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.fisioterapeuta.FisioterapeutaRequest;
import com.physiocare.physiocare.dto.fisioterapeuta.FisioterapeutaResponse;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.service.AuthService;
import com.physiocare.physiocare.service.FisioterapeutaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/fisioterapeutas")
@RequiredArgsConstructor
public class FisioterapeutaController {

    private final AuthService authService;
    private final FisioterapeutaService fisioterapeutaService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FisioterapeutaResponse> crearFisioterapeuta(@Valid @RequestBody FisioterapeutaRequest request) {
        Fisioterapeuta fisioterapeuta = authService.registrarFisioterapeuta(
                request.getNombreUsuario(),
                request.getContrasena(),
                request.getNombreCompleto(),
                request.getTelefono(),
                request.getCorreo(),
                request.getEspecialidad()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(fisioterapeuta));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA', 'PACIENTE')")
    public ResponseEntity<List<FisioterapeutaResponse>> listarFisioterapeutas() {
        List<FisioterapeutaResponse> response = fisioterapeutaService.obtenerTodos()
                .stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FISIOTERAPEUTA')")
    public ResponseEntity<FisioterapeutaResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(toResponse(fisioterapeutaService.obtenerPorId(id)));
    }

    private FisioterapeutaResponse toResponse(Fisioterapeuta fisioterapeuta) {
        return FisioterapeutaResponse.builder()
                .idFisioterapeuta(fisioterapeuta.getIdUsuario())
                .nombreCompleto(fisioterapeuta.getNombreCompleto())
                .telefono(fisioterapeuta.getTelefono())
                .correo(fisioterapeuta.getCorreo())
                .especialidad(fisioterapeuta.getEspecialidad())
                .build();
    }
}