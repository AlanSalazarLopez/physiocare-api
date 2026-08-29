package com.physiocare.physiocare;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=${DB_URL}",
    "spring.datasource.username=${DB_USERNAME}",
    "spring.datasource.password=${DB_PASSWORD}"
})
@Transactional
class TratamientoCrudSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    private Authentication comoAdmin;
    private Long idPaciente;

    @BeforeEach
    void seed() {
        long suffix = System.nanoTime();

        Admin admin = authService.registrarAdmin(
                "admin.trat." + suffix, "password123", "Admin Trat");
        UsuarioPrincipal adminPrincipal = new UsuarioPrincipal(admin.getUsuario());
        comoAdmin = new UsernamePasswordAuthenticationToken(
                adminPrincipal, null, adminPrincipal.getAuthorities());

        Paciente paciente = authService.registrarPaciente(
                "paciente.trat." + suffix, "password123", "Carlos Díaz",
                LocalDate.of(1988, 1, 1), "4273333333", "carlos@correo.com", "EMAIL");
        idPaciente = paciente.getIdUsuario();
    }

    @Test
    @DisplayName("CREATE - ADMIN registra un tratamiento para un paciente")
    void crearTratamiento() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{idPaciente}", idPaciente)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "nombreTratamiento": "Fisioterapia lumbar",
                              "descripcion": "Sesiones de rehabilitación de espalda baja",
                              "fechaInicio": "%s"
                            }
                            """.formatted(LocalDate.now())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreTratamiento").value("Fisioterapia lumbar"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
    }

    @Test
    @DisplayName("CREATE - rechaza fechaFin anterior a fechaInicio (regla de negocio)")
    void crearTratamientoFechasInvalidas() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{idPaciente}", idPaciente)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "nombreTratamiento": "Tratamiento inválido",
                              "fechaInicio": "2026-06-01",
                              "fechaFin": "2026-05-01"
                            }
                            """))
                .andExpect(status().isUnprocessableEntity()); // ajusta si tu @ExceptionHandler usa otro status
    }

    @Test
    @DisplayName("READ - lista tratamientos activos de un paciente")
    void listarActivosPorPaciente() throws Exception {
        crearTratamientoDePrueba();

        mockMvc.perform(get("/api/tratamientos/paciente/{idPaciente}/activos", idPaciente)
                        .with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"));
    }

    private void crearTratamientoDePrueba() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{idPaciente}", idPaciente)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "nombreTratamiento": "Fisioterapia lumbar",
                              "fechaInicio": "%s"
                            }
                            """.formatted(LocalDate.now())))
                .andExpect(status().isCreated());
    }
}