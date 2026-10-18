package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.auth.AuthResponse;
import com.physiocare.physiocare.dto.auth.LoginRequest;
import com.physiocare.physiocare.dto.auth.PerfilUsuario;
import com.physiocare.physiocare.dto.auth.RegisterRequest;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.security.JwtService;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        Usuario usuario = authService.autenticar(request.getNombreUsuario(), request.getContrasena());
        UsuarioPrincipal principal = new UsuarioPrincipal(usuario);
        String token = jwtService.generateToken(principal);

        AuthResponse response = construirRespuesta(usuario, token).build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/registro")
    public ResponseEntity<AuthResponse> registrarPaciente(@Valid @RequestBody RegisterRequest request) {
        Paciente paciente = authService.registrarPaciente(
                request.getNombreUsuario(),
                request.getContrasena(),
                request.getNombreCompleto(),
                request.getFechaNacimiento(),
                request.getTelefono(),
                request.getEmail(),
                request.getMedioContacto()
        );

        Usuario usuario = paciente.getUsuario();
        UsuarioPrincipal principal = new UsuarioPrincipal(usuario);
        String token = jwtService.generateToken(principal);

        AuthResponse response = construirRespuesta(usuario, token)
                .mensaje("Registro exitoso")
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * B9: base común de la respuesta de login y registro, con rol, ids de perfil y nombre
     * para que el frontend redirija por rol sin decodificar el JWT.
     */
    private AuthResponse.AuthResponseBuilder construirRespuesta(Usuario usuario, String token) {
        PerfilUsuario perfil = authService.obtenerPerfil(usuario);

        return AuthResponse.builder()
                .idUsuario(usuario.getIdUsuario())
                .nombreUsuario(usuario.getNombreUsuario())
                .rol(usuario.getRol().getNombreRol())
                .idPaciente(perfil.idPaciente())
                .idFisioterapeuta(perfil.idFisioterapeuta())
                .nombre(perfil.nombre())
                .token(token)
                .tipoToken("Bearer");
    }
}