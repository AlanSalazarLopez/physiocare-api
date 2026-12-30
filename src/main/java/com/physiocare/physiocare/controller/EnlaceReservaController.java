package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.service.ReservaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Entrega a recepción el enlace privado de una cita para mandarlo por WhatsApp. */
@RestController
public class EnlaceReservaController {

    private final ReservaService reservas;

    public EnlaceReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    @GetMapping("/api/enlaces-reserva/{idCita}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> enlace(@PathVariable Long idCita) {
        return Map.of("token", reservas.tokenDe(idCita));
    }
}
