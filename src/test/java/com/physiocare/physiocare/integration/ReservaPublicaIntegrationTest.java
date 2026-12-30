package com.physiocare.physiocare.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Reserva pública sin cuenta")
class ReservaPublicaIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("Reserva, rechaza el horario ocupado y cancela con el enlace")
    void flujoCompleto() throws Exception {
        long n = System.nanoTime() % 100_000_000L;
        var admin = authService.registrarAdmin("ra" + n, "password123", "Admin Prueba");
        String fisio = mockMvc.perform(post("/api/fisioterapeutas")
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"rf%d","contrasena":"Segura123!","nombreCompleto":"Fisio Prueba","especialidad":"General","correo":"fisio@prueba.com"}
                                """.formatted(n)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number idFisio = JsonPath.read(fisio, "$.idFisioterapeuta");
        LocalDate lunes = LocalDate.now().plusWeeks(1).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        String cuerpo = """
                {"nombreCompleto":"Invitado Prueba","fechaNacimiento":"1990-05-10","telefono":"42%08d",
                 "idFisioterapeuta":%d,"fecha":"%s","horaInicio":"10:00","aceptaAviso":true}
                """.formatted(n, idFisio.longValue(), lunes);

        String reserva = mockMvc.perform(post("/api/publico/reservas")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(post("/api/publico/reservas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isUnprocessableEntity());

        String token = JsonPath.read(reserva, "$.token");
        mockMvc.perform(post("/api/publico/reservas/cancelar")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mockMvc.perform(post("/api/publico/reservas/consulta")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"1.falso\"}"))
                .andExpect(status().isUnprocessableEntity());
    }
}
