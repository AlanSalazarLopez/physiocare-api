package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Método clave para el login (RF-03): el servicio de seguridad busca por
    // nombreUsuario y luego valida contrasena (BCrypt) y estado (ACTIVO/INACTIVO)
    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    // Útil en el registro (RF-01) para validar que el nombre de usuario no exista ya
    boolean existsByNombreUsuario(String nombreUsuario);
}