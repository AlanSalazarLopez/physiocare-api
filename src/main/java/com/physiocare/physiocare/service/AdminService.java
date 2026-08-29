package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.repository.AdminRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminRepository adminRepository;

    @Transactional(readOnly = true)
    public List<Admin> obtenerTodos() {
        return adminRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Admin obtenerPorId(Long idAdmin) {
        return adminRepository.findById(idAdmin)
                .orElseThrow(() -> new ResourceNotFoundException("Administrador", idAdmin.toString()));
    }

    @Transactional
    public Admin actualizarPerfil(Long idAdmin, String nombreAdmin) {
        Admin admin = obtenerPorId(idAdmin);
        admin.setNombreAdmin(nombreAdmin);
        return adminRepository.save(admin);
    }
}