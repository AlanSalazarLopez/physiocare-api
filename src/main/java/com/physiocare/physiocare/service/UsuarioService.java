package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.usuario.UsuarioResponse;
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
    public List<UsuarioResponse> obtenerTodos() {
        return usuarioRepository.findAll().stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long idUsuario) {
        return aRespuesta(buscarPorId(idUsuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorNombreUsuario(String nombreUsuario) {
        Usuario usuario = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", nombreUsuario));
        return aRespuesta(usuario);
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long idUsuario, String nuevoEstado) {
        if (!ESTADO_ACTIVO.equals(nuevoEstado) && !ESTADO_INACTIVO.equals(nuevoEstado)) {
            throw new NegocioException("Estado inválido. Debe ser ACTIVO o INACTIVO.");
        }
        Usuario usuario = buscarPorId(idUsuario);
        usuario.setEstado(nuevoEstado);
        return aRespuesta(usuarioRepository.save(usuario));
    }

    @Transactional
    public void cambiarContrasena(Long idUsuario, String contrasenaActual, String nuevaContrasena) {
        Usuario usuario = buscarPorId(idUsuario);

        if (!passwordEncoder.matches(contrasenaActual, usuario.getContrasena())) {
            throw new NegocioException("La contraseña actual es incorrecta.");
        }

        usuario.setContrasena(passwordEncoder.encode(nuevaContrasena));
        usuarioRepository.save(usuario);
    }

    // Uso interno: devuelve la entidad. Nunca debe exponerse fuera del servicio.
    private Usuario buscarPorId(Long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", idUsuario.toString()));
    }

    // Aplana la entidad a lo que el cliente necesita: sin contraseña y con el rol como texto.
    private UsuarioResponse aRespuesta(Usuario usuario) {
        return UsuarioResponse.builder()
                .idUsuario(usuario.getIdUsuario())
                .nombreUsuario(usuario.getNombreUsuario())
                .estado(usuario.getEstado())
                .rol(usuario.getRol().getNombreRol())
                .build();
    }
}