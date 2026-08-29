package com.physiocare.physiocare.repository;

import com.physiocare.physiocare.model.Admin;
import org.springframework.data.jpa.repository.JpaRepository;

// Admin comparte PK con Usuario (@MapsId), así que JpaRepository<Admin, Long>
// ya cubre las búsquedas por idUsuario. No requiere queries extra en esta fase.
public interface AdminRepository extends JpaRepository<Admin, Long> {
}