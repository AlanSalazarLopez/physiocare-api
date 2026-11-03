package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.usuario.CambiarContrasenaRequest;
import com.physiocare.physiocare.dto.usuario.UsuarioResponse;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.Pattern;

import java.util.List;
import org.springframework.validation.annotation.Validated;

@Validated
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UsuarioResponse>> obtenerTodos() {
        return ResponseEntity.ok(usuarioService.obtenerTodos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == principal.idUsuario")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @GetMapping("/username/{nombreUsuario}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> obtenerPorNombreUsuario(@PathVariable String nombreUsuario) {
        return ResponseEntity.ok(usuarioService.obtenerPorNombreUsuario(nombreUsuario));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestParam @Pattern(regexp = "ACTIVO|INACTIVO", message = "El estado debe ser ACTIVO o INACTIVO") String nuevoEstado) {
        return ResponseEntity.ok(usuarioService.cambiarEstado(id, nuevoEstado));
    }


    @PatchMapping("/cambiar-contrasena")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> cambiarContrasena(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody CambiarContrasenaRequest request) {

        usuarioService.cambiarContrasena(
                principal.getIdUsuario(),
                request.getContrasenaActual(),
                request.getNuevaContrasena());
        return ResponseEntity.noContent().build();
    }
}