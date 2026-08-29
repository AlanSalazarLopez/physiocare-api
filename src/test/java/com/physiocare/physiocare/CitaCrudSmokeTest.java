package com.physiocare.physiocare;

import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.AuthService;
import com.jayway.jsonpath.JsonPath;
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
class CitaCrudSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    private Authentication comoPaciente;
    private Authentication comoFisio;
    private Long idPaciente;
    private Long idFisioterapeuta;
    private Long idCitaCreada;

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @BeforeEach
    void seedUsuarios() {
        long suffix = System.nanoTime();

        Paciente paciente = authService.registrarPaciente(
                "paciente.smoke." + suffix, "password123", "Juan Pérez",
                LocalDate.of(1995, 3, 10), "4271111111", "juan@correo.com", "EMAIL");
        UsuarioPrincipal pacientePrincipal = new UsuarioPrincipal(paciente.getUsuario());
        comoPaciente = new UsernamePasswordAuthenticationToken(
                pacientePrincipal, null, pacientePrincipal.getAuthorities());
        idPaciente = paciente.getIdUsuario();

        Fisioterapeuta fisio = authService.registrarFisioterapeuta(
                "fisio.smoke." + suffix, "password123", "Dra. Ana López",
                "4272222222", "ana@physiocare.com", "Rehabilitación deportiva");
        UsuarioPrincipal fisioPrincipal = new UsuarioPrincipal(fisio.getUsuario());
        comoFisio = new UsernamePasswordAuthenticationToken(
                fisioPrincipal, null, fisioPrincipal.getAuthorities());
        idFisioterapeuta = fisio.getIdUsuario();
    }

    @Test
    @DisplayName("CREATE - PACIENTE agenda una cita disponible")
    void agendarCita() throws Exception {
        mockMvc.perform(post("/api/citas/agendar")
                        .with(authentication(comoPaciente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyCita("10:00:00", "11:00:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.estadoAsistencia").value("PENDIENTE"))
                .andExpect(jsonPath("$.estadoPago").value("PENDIENTE"));
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO - rechaza doble-booking en el mismo horario del mismo fisio")
    void rechazaDobleBooking() throws Exception {
        agendarCitaYGuardarId();

        // Mismo fisio, misma fecha, horario traslapado
        mockMvc.perform(post("/api/citas/agendar")
                        .with(authentication(comoPaciente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyCita("10:30:00", "11:30:00")))
                .andExpect(status().isConflict()); // ajusta si tu @ExceptionHandler usa otro status
    }

    @Test
    @DisplayName("READ - lista las citas del paciente autenticado")
    void listarPorPaciente() throws Exception {
        agendarCitaYGuardarId();

        mockMvc.perform(get("/api/citas/paciente/{idPaciente}", idPaciente)
                        .with(authentication(comoPaciente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idCita").value(idCitaCreada));
    }

    @Test
    @DisplayName("UPDATE - PACIENTE reprograma su propia cita")
    void reprogramarCita() throws Exception {
        agendarCitaYGuardarId();

        String body = """
            {
              "idPaciente": %d,
              "idFisioterapeuta": %d,
              "fecha": "%s",
              "horaInicio": "14:00:00",
              "horaFin": "15:00:00",
              "motivo": "Reprogramada"
            }
            """.formatted(idPaciente, idFisioterapeuta, MANANA);

        mockMvc.perform(put("/api/citas/{id}/reprogramar", idCitaCreada)
                        .with(authentication(comoPaciente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horaInicio").value("14:00:00"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("DELETE (equivalente) - PACIENTE cancela su propia cita")
    void cancelarCita() throws Exception {
        agendarCitaYGuardarId();

        mockMvc.perform(patch("/api/citas/{id}/cancelar", idCitaCreada)
                        .with(authentication(comoPaciente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
    }

    @Test
    @DisplayName("SEGURIDAD - FISIOTERAPEUTA asignado puede registrar asistencia de su propia cita")
    void registrarAsistenciaComoFisioAsignado() throws Exception {
        agendarCitaYGuardarId();

        mockMvc.perform(patch("/api/citas/{id}/asistencia", idCitaCreada)
                .with(authentication(comoFisio))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "estadoAsistencia": "ASISTIO",
                      "monto": 350,
                      "metodoPago": "EFECTIVO"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.estadoAsistencia").value("ASISTIO"));
    }

    @Test
    @DisplayName("SEGURIDAD - registrar pago rechaza monto negativo")
    void registrarPagoMontoInvalido() throws Exception {
        agendarCitaYGuardarId();

        mockMvc.perform(patch("/api/citas/{id}/pago", idCitaCreada)
                        .with(authentication(comoFisio))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"monto\": -100, \"metodoPago\": \"EFECTIVO\"}"))
                .andExpect(status().isBadRequest());
    }

    private String bodyCita(String horaInicio, String horaFin) {
        return """
            {
              "idPaciente": %d,
              "idFisioterapeuta": %d,
              "fecha": "%s",
              "horaInicio": "%s",
              "horaFin": "%s",
              "motivo": "Consulta general"
            }
            """.formatted(idPaciente, idFisioterapeuta, MANANA, horaInicio, horaFin);
    }

    private void agendarCitaYGuardarId() throws Exception {
        String response = mockMvc.perform(post("/api/citas/agendar")
                        .with(authentication(comoPaciente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyCita("10:00:00", "11:00:00")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        idCitaCreada = Long.valueOf(JsonPath.read(response, "$.idCita").toString());
    }
}