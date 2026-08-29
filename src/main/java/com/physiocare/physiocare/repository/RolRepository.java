package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {

    // Usado en registro/seed inicial de roles (ADMIN, FISIOTERAPEUTA, PACIENTE)
    Optional<Rol> findByNombreRol(String nombreRol);
}