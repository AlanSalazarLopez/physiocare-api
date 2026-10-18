package com.physiocare.physiocare.integration;

import com.jayway.jsonpath.JsonPath;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * B2 (PUT /api/expedientes/{id}) y B3 (GET /api/expedientes).
 */
@DisplayName("Expediente - edición clínica (B2) y listado (B3)")
class ExpedienteEdicionIntegrationTest extends BaseIntegrationTest {

    private Authentication comoAdmin;
    private Authentication comoPaciente;
    private Authentication comoFisioAsignado;
    private Authentication comoFisioAjeno;
    private Long idPaciente;
    private Long idExpediente;

    @BeforeEach
    void seed() throws Exception {
        Admin admin = authService.registrarAdmin(
                "admin." + sufijoUnico(), "password123", "Admin Test");
        comoAdmin = autenticarComo(admin);

        Paciente paciente = authService.registrarPaciente(
                "paciente." + sufijoUnico(), "password123", "María Gómez",
                LocalDate.of(1992, 5, 20), "4275555551", "maria@correo.com", "EMAIL");
        comoPaciente = autenticarComo(paciente);
        idPaciente = paciente.getIdUsuario();

        Fisioterapeuta fisio = authService.registrarFisioterapeuta(
                "fisio." + sufijoUnico(), "password123", "Dra. Ana López",
                "4275555552", "ana@physiocare.com", "Rehabilitación deportiva");
        comoFisioAsignado = autenticarComo(fisio);

        Fisioterapeuta ajeno = authService.registrarFisioterapeuta(
                "fisio." + sufijoUnico(), "password123", "Dr. Ajeno",
                "4275555553", "ajeno@physiocare.com", "General");
        comoFisioAjeno = autenticarComo(ajeno);

        // "Asignado" = existe una cita entre ese fisio y ese paciente
        String bodyCita = """
            {
              "idPaciente": %d,
              "idFisioterapeuta": %d,
              "fecha": "%s",
              "horaInicio": "10:00:00",
              "horaFin": "11:00:00",
              "motivo": "Consulta inicial"
            }
            """.formatted(idPaciente, fisio.getIdUsuario(), LocalDate.now().plusDays(1));

        mockMvc.perform(post("/api/citas/agendar")
                        .with(authentication(comoPaciente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyCita))
                .andExpect(status().isCreated());

        String respuesta = mockMvc.perform(get("/api/expedientes/paciente/{id}", idPaciente)
                        .with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        idExpediente = Long.valueOf(JsonPath.read(respuesta, "$.idExpediente").toString());
    }

    // ------------------------------------------------------------------
    // B2 - PUT
    // ------------------------------------------------------------------

    @Test
    @DisplayName("CONTRATO - el PUT devuelve ExpedienteResponse con exactamente 9 campos")
    void putDevuelveContratoExacto() throws Exception {
        mockMvc.perform(put("/api/expedientes/{id}", idExpediente)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyClinico(LocalDate.now())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.*", hasSize(9)))
                .andExpect(jsonPath("$.idExpediente").value(idExpediente.intValue()))
                .andExpect(jsonPath("$.idPaciente").value(idPaciente.intValue()))
                .andExpect(jsonPath("$.nombrePaciente").value("María Gómez"))
                .andExpect(jsonPath("$.diagnostico").value("Lumbalgia mecánica"));
    }

    @Test
    @DisplayName("EXPERIENCIA - el FISIOTERAPEUTA con cita edita y el cambio queda guardado")
    void fisioAsignadoEditaYSePersiste() throws Exception {
        mockMvc.perform(put("/api/expedientes/{id}", idExpediente)
                        .with(authentication(comoFisioAsignado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyClinico(LocalDate.now())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expedientes/paciente/{id}", idPaciente)
                        .with(authentication(comoFisioAsignado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivoConsulta").value("Dolor lumbar al levantarse"))
                .andExpect(jsonPath("$.pronostico").value("Favorable"));
    }

    @Test
    @DisplayName("RBAC - un FISIOTERAPEUTA sin cita con el paciente no puede editar (403)")
    void fisioAjenoNoEdita() throws Exception {
        mockMvc.perform(put("/api/expedientes/{id}", idExpediente)
                        .with(authentication(comoFisioAjeno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyClinico(LocalDate.now())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RBAC - un PACIENTE no puede editar su expediente (403)")
    void pacienteNoEdita() throws Exception {
        mockMvc.perform(put("/api/expedientes/{id}", idExpediente)
                        .with(authentication(comoPaciente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyClinico(LocalDate.now())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("VALIDACIÓN - la fecha de atención futura se rechaza (400)")
    void rechazaFechaFutura() throws Exception {
        mockMvc.perform(put("/api/expedientes/{id}", idExpediente)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyClinico(LocalDate.now().plusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.fechaAtencion").exists());
    }

    @Test
    @DisplayName("VALIDACIÓN - un campo clínico vacío se rechaza (400)")
    void rechazaCampoVacio() throws Exception {
        String body = """
            {
              "fechaAtencion": "%s",
              "antecedentesPatologicos": "Hipertensión",
              "antecedentesNoPatologicos": "Sedentarismo",
              "motivoConsulta": "Dolor lumbar al levantarse",
              "diagnostico": "",
              "pronostico": "Favorable"
            }
            """.formatted(LocalDate.now());

        mockMvc.perform(put("/api/expedientes/{id}", idExpediente)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.diagnostico").exists());
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO - editar un expediente inexistente da 404")
    void expedienteInexistente() throws Exception {
        mockMvc.perform(put("/api/expedientes/{id}", 999999999L)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyClinico(LocalDate.now())))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------
    // B3 - GET lista
    // ------------------------------------------------------------------

    @Test
    @DisplayName("CONTRATO - ADMIN lista expedientes con 5 campos y el nombre del paciente")
    void adminListaExpedientes() throws Exception {
        mockMvc.perform(get("/api/expedientes").with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].*", hasSize(5)))
                .andExpect(jsonPath("$[*].idExpediente", hasItem(idExpediente.intValue())))
                .andExpect(jsonPath("$[*].nombrePaciente", hasItem("María Gómez")));
    }

    @Test
    @DisplayName("RBAC - un FISIOTERAPEUTA no puede listar todos los expedientes (403)")
    void fisioNoListaExpedientes() throws Exception {
        mockMvc.perform(get("/api/expedientes").with(authentication(comoFisioAsignado)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RBAC - un PACIENTE no puede listar expedientes (403)")
    void pacienteNoListaExpedientes() throws Exception {
        mockMvc.perform(get("/api/expedientes").with(authentication(comoPaciente)))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private String bodyClinico(LocalDate fechaAtencion) {
        return """
            {
              "fechaAtencion": "%s",
              "antecedentesPatologicos": "Hipertensión controlada",
              "antecedentesNoPatologicos": "Sedentarismo, sin tabaquismo",
              "motivoConsulta": "Dolor lumbar al levantarse",
              "diagnostico": "Lumbalgia mecánica",
              "pronostico": "Favorable"
            }
            """.formatted(fechaAtencion);
    }
}