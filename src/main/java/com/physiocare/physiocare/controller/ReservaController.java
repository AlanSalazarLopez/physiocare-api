package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import com.physiocare.physiocare.service.ReservaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/publico")
public class ReservaController {

    private final ReservaService reservas;

    public ReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    public record Solicitud(
            @NotBlank @Size(max = 100) @Pattern(regexp = "^[A-Za-zÁÉÍÓÚáéíóúÑñÜü ]+$",
                    message = "El nombre solo puede contener letras y espacios") String nombreCompleto,
            @NotNull @Past LocalDate fechaNacimiento,
            @NotBlank @Pattern(regexp = "^\\d{10}$", message = "El teléfono debe tener 10 dígitos") String telefono,
            @Email @Size(max = 100) String email,
            @NotNull Long idFisioterapeuta,
            @NotNull LocalDate fecha,
            @NotNull LocalTime horaInicio,
            @Size(max = 255) String motivo,
            @AssertTrue(message = "Debes aceptar el aviso de privacidad") boolean aceptaAviso) {}

    public record Enlace(@NotBlank String token) {}

    @GetMapping("/fisioterapeutas")
    public List<ReservaService.Fisio> fisioterapeutas() {
        return reservas.fisioterapeutas();
    }

    @GetMapping("/horarios")
    public List<LocalTime> horarios(@RequestParam Long idFisioterapeuta,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return reservas.horarios(idFisioterapeuta, fecha);
    }

    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaService.Reserva reservar(@Valid @RequestBody Solicitud s) {
        PacienteRequest datos = PacienteRequest.builder()
                .nombreCompleto(s.nombreCompleto().trim()).fechaNacimiento(s.fechaNacimiento())
                .telefono(s.telefono()).email(s.email()).medioContacto("WHATSAPP").build();
        return reservas.reservar(datos, s.idFisioterapeuta(), s.fecha(), s.horaInicio(), s.motivo());
    }

    @PostMapping("/reservas/consulta")
    public ReservaService.Reserva consultar(@Valid @RequestBody Enlace enlace) {
        return reservas.consultar(enlace.token());
    }

    @PostMapping("/reservas/cancelar")
    public ReservaService.Reserva cancelar(@Valid @RequestBody Enlace enlace) {
        return reservas.cancelar(enlace.token());
    }
}
