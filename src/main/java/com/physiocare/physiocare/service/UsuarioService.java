package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.NegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String ESTADO_ACTIVO = "ACTIVO";
    private static final String ESTADO_INACTIVO = "INACTIVO";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorId(Long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", idUsuario.toString()));
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorNombreUsuario(String nombreUsuario) {
        return usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", nombreUsuario));
    }

    @Transactional
    public Usuario cambiarEstado(Long idUsuario, String nuevoEstado) {
        if (!ESTADO_ACTIVO.equals(nuevoEstado) && !ESTADO_INACTIVO.equals(nuevoEstado)) {
            throw new NegocioException("Estado inválido. Debe ser ACTIVO o INACTIVO.");
        }
        Usuario usuario = obtenerPorId(idUsuario);
        usuario.setEstado(nuevoEstado);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void cambiarContrasena(Long idUsuario, String contrasenaActual, String nuevaContrasena) {
        Usuario usuario = obtenerPorId(idUsuario);

        if (!passwordEncoder.matches(contrasenaActual, usuario.getContrasena())) {
            throw new NegocioException("La contraseña actual es incorrecta.");
        }

        usuario.setContrasena(passwordEncoder.encode(nuevaContrasena));
        usuarioRepository.save(usuario);
    }
}