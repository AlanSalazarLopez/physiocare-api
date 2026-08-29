package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.admin.AdminRequest;
import com.physiocare.physiocare.dto.admin.AdminResponse;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.service.AdminService;
import com.physiocare.physiocare.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AuthService authService;
    private final AdminService adminService;

    @PostMapping
    public ResponseEntity<AdminResponse> crearAdmin(@Valid @RequestBody AdminRequest request) {
        Admin admin = authService.registrarAdmin(
                request.getNombreUsuario(),
                request.getContrasena(),
                request.getNombreAdmin()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(admin));
    }

    @GetMapping
    public ResponseEntity<List<AdminResponse>> listarAdmins() {
        List<AdminResponse> response = adminService.obtenerTodos()
                .stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(toResponse(adminService.obtenerPorId(id)));
    }

    private AdminResponse toResponse(Admin admin) {
        return AdminResponse.builder()
                .idAdmin(admin.getIdUsuario())
                .nombreAdmin(admin.getNombreAdmin())
                .build();
    }
}