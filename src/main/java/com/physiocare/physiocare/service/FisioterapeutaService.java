package com.physiocare.physiocare.service;

import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FisioterapeutaService {

    private final FisioterapeutaRepository fisioterapeutaRepository;

    @Transactional(readOnly = true)
    public List<Fisioterapeuta> obtenerTodos() {
        return fisioterapeutaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Fisioterapeuta obtenerPorId(Long idFisioterapeuta) {
        return fisioterapeutaRepository.findById(idFisioterapeuta)
                .orElseThrow(() -> new ResourceNotFoundException("Fisioterapeuta", idFisioterapeuta.toString()));
    }

    @Transactional(readOnly = true)
    public List<Fisioterapeuta> buscarPorEspecialidad(String especialidad) {
        return fisioterapeutaRepository.findByEspecialidadIgnoreCase(especialidad);
    }

    @Transactional
    public Fisioterapeuta actualizarPerfil(Long idFisioterapeuta, String nombreCompleto, String telefono, String correo, String especialidad) {
        Fisioterapeuta fisioterapeuta = obtenerPorId(idFisioterapeuta);
        fisioterapeuta.setNombreCompleto(nombreCompleto);
        fisioterapeuta.setTelefono(telefono);
        fisioterapeuta.setCorreo(correo);
        fisioterapeuta.setEspecialidad(especialidad);
        return fisioterapeutaRepository.save(fisioterapeuta);
    }
}