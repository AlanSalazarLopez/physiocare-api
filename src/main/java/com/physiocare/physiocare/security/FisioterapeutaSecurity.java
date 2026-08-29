package com.physiocare.physiocare.security;

import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("fisioterapeutaSecurity")
@RequiredArgsConstructor
public class FisioterapeutaSecurity {

    private final FisioterapeutaRepository fisioterapeutaRepository;

    /**
     * ASUNCIÓN: Fisioterapeuta tiene getUsuario() (viene del @MapsId), igual
     * que Paciente y Admin.
     */
    public boolean esElMismoFisioterapeuta(Long idFisioterapeuta, String nombreUsuarioAutenticado) {
        return fisioterapeutaRepository.findById(idFisioterapeuta)
                .map(Fisioterapeuta::getUsuario)
                .map(usuario -> usuario.getNombreUsuario().equals(nombreUsuarioAutenticado))
                .orElse(false);
    }
}