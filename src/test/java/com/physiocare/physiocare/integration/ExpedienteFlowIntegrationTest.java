package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.dto.expediente.ExpedienteRequest;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Flujo completo de Expediente Clínico y Notas de Evolución (SOAP): RBAC de
 * acceso a expediente (admin, fisio asignado, fisio no asignado), endpoint
 * manual de creación restringido a ADMIN, validación SOAP obligatoria,
 * RBAC de creación de notas (solo el fisio autenticado firma sus propias
 * notas), y paginación del historial.
 *
 * Reemplaza a ServiciosClinicosSmokeTest.java / ServicioClinicoSmokeTest.java.
 */
@DisplayName("Expediente y Notas de Evolución - flujo completo")
class ExpedienteFlowIntegrationTest extends BaseIntegrationTest {

     private Authentication comoAdmin;
     private Authentication comoPaciente;
     private Authentication comoFisioAsignado;
     private Long idPaciente;
     private Long idExpediente;

     @BeforeEach
     void seedUsuariosYCita() throws Exception {
         Admin admin = authService.registrarAdmin(
                 "admin." + sufijoUnico(), "password123", "Admin Test");
         comoAdmin = autenticarComo(admin);

         Paciente paciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Juan Pérez",
                 LocalDate.of(1995, 3, 10), "4271111111", "juan@correo.com", "EMAIL");
         comoPaciente = autenticarComo(paciente);
         idPaciente = paciente.getIdUsuario();

         Fisioterapeuta fisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dra. Ana López",
                 "4272222222", "ana@physiocare.com", "Rehabilitación deportiva");
         comoFisioAsignado = autenticarComo(fisio);

         // "Asignación" real = existe una cita entre este fisio y este paciente
         // (esFisioterapeutaAsignadoAPaciente valida vía CitaRepository).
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

         // El expediente ya existe automáticamente por el registro del paciente (punto 4).
         String responseExpediente = mockMvc.perform(get("/api/expedientes/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andReturn().getResponse().getContentAsString();

         idExpediente = Long.valueOf(JsonPath.read(responseExpediente, "$.idExpediente").toString());
     }

     // ------------------------------------------------------------------
     // REGLA DE NEGOCIO - creación automática (ya cubierta en Paciente,
     // aquí solo confirmamos que el expediente del seed existe y es único)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("REGLA DE NEGOCIO - el POST manual rechaza crear un segundo expediente para el mismo paciente")
     void rechazaExpedienteDuplicado() throws Exception {
         String body = """
             {
               "idPaciente": %d,
               "antecedentes": "Ninguno",
               "diagnostico": "N/A"
             }
             """.formatted(idPaciente);

         mockMvc.perform(post("/api/expedientes")
                         .with(authentication(comoAdmin))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isUnprocessableEntity());
     }

     // ------------------------------------------------------------------
     // RBAC - endpoint POST manual (solo ADMIN)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - un FISIOTERAPEUTA no puede usar el endpoint manual de creación de expediente (403)")
     void fisioNoPuedeCrearExpedienteManual() throws Exception {
         Paciente pacienteSinExpediente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Paciente Nuevo",
                 LocalDate.of(1990, 1, 1), "4270000000", "nuevo@correo.com", "EMAIL");

         String body = """
             {
               "idPaciente": %d,
               "antecedentes": "Ninguno",
               "diagnostico": "N/A"
             }
             """.formatted(pacienteSinExpediente.getIdUsuario());

         mockMvc.perform(post("/api/expedientes")
                         .with(authentication(comoFisioAsignado))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isForbidden());
     }

     // ------------------------------------------------------------------
     // RBAC - acceso de lectura al expediente
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - ADMIN puede consultar cualquier expediente")
     void adminConsultaExpediente() throws Exception {
         mockMvc.perform(get("/api/expedientes/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk());
     }

     @Test
     @DisplayName("RBAC - el FISIOTERAPEUTA asignado (con cita) puede consultar el expediente")
     void fisioAsignadoConsultaExpediente() throws Exception {
         mockMvc.perform(get("/api/expedientes/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoFisioAsignado)))
                 .andExpect(status().isOk());
     }

     @Test
     @DisplayName("RBAC - un FISIOTERAPEUTA NO asignado (sin cita con el paciente) no puede consultar el expediente (403)")
     void fisioNoAsignadoNoConsultaExpediente() throws Exception {
         Fisioterapeuta otroFisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dr. Ajeno",
                 "4273333333", "ajeno@physiocare.com", "General");
         Authentication comoOtroFisio = autenticarComo(otroFisio);

         mockMvc.perform(get("/api/expedientes/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoOtroFisio)))
                 .andExpect(status().isForbidden());
     }

     // ------------------------------------------------------------------
     // REGLA DE NEGOCIO - validación SOAP
     // ------------------------------------------------------------------

     @Test
     @DisplayName("REGLA DE NEGOCIO - rechaza nota SOAP sin subjetivo, objetivo o plan (400 a nivel DTO)")
     void rechazaNotaSoapIncompleta() throws Exception {
         String body = """
             {
               "idExpediente": %d,
               "subjetivo": "",
               "objetivo": "Rango de movimiento limitado",
               "planTratamiento": "Continuar terapia"
             }
             """.formatted(idExpediente);

         mockMvc.perform(post("/api/notas-evolucion")
                         .with(authentication(comoFisioAsignado))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isBadRequest());
     }

     @Test
     @DisplayName("EXPERIENCIA - FISIOTERAPEUTA asignado crea una nota SOAP completa")
     void fisioAsignadoCreaNotaSoap() throws Exception {
         mockMvc.perform(post("/api/notas-evolucion")
                         .with(authentication(comoFisioAsignado))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyNotaSoap()))
                 .andExpect(status().isCreated())
                 .andExpect(jsonPath("$.subjetivo").exists())
                 .andExpect(jsonPath("$.nombreFisioterapeuta").exists());
     }

     @Test
     @DisplayName("RBAC - un PACIENTE no puede crear notas de evolución (403)")
     void pacienteNoPuedeCrearNota() throws Exception {
         mockMvc.perform(post("/api/notas-evolucion")
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyNotaSoap()))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - una nota SOAP queda firmada por el fisio autenticado, no por otro (no se puede suplantar)")
     void notaQuedaFirmadaPorElFisioAutenticado() throws Exception {
         String response = mockMvc.perform(post("/api/notas-evolucion")
                         .with(authentication(comoFisioAsignado))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyNotaSoap()))
                 .andExpect(status().isCreated())
                 .andReturn().getResponse().getContentAsString();

         String nombreFisioEnNota = JsonPath.read(response, "$.nombreFisioterapeuta").toString();
         assertNombreEsperado(nombreFisioEnNota);
     }

     // ------------------------------------------------------------------
     // RBAC + PAGINACIÓN - lectura del historial de notas
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - un FISIOTERAPEUTA NO asignado no puede ver el historial de notas (403)")
     void fisioNoAsignadoNoVeHistorialNotas() throws Exception {
         Fisioterapeuta otroFisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dr. Ajeno",
                 "4274444444", "ajeno2@physiocare.com", "General");
         Authentication comoOtroFisio = autenticarComo(otroFisio);

         mockMvc.perform(get("/api/notas-evolucion/expediente/{idExpediente}", idExpediente)
                         .with(authentication(comoOtroFisio)))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("PAGINACIÓN - el historial de notas viene envuelto en un Page con metadata")
     void historialNotasVienePaginado() throws Exception {
         crearNotaSoap();
         crearNotaSoap();
         crearNotaSoap();

         mockMvc.perform(get("/api/notas-evolucion/expediente/{idExpediente}", idExpediente)
                         .with(authentication(comoFisioAsignado))
                         .param("page", "0")
                         .param("size", "2"))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.content").isArray())
                 .andExpect(jsonPath("$.content.length()").value(2))
                 .andExpect(jsonPath("$.totalElements").value(3))
                 .andExpect(jsonPath("$.totalPages").value(2));
     }

     @Test
     @DisplayName("PAGINACIÓN - la segunda página trae el elemento restante")
     void segundaPaginaDeNotas() throws Exception {
         crearNotaSoap();
         crearNotaSoap();
         crearNotaSoap();

         mockMvc.perform(get("/api/notas-evolucion/expediente/{idExpediente}", idExpediente)
                         .with(authentication(comoFisioAsignado))
                         .param("page", "1")
                         .param("size", "2"))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.content.length()").value(1))
                 .andExpect(jsonPath("$.last").value(true));
     }

     // ------------------------------------------------------------------
     // Helpers
     // ------------------------------------------------------------------

     private String bodyNotaSoap() {
         return """
             {
               "idExpediente": %d,
               "subjetivo": "Paciente reporta dolor leve en rodilla",
               "objetivo": "Rango de movimiento limitado a 80 grados",
               "planTratamiento": "Continuar terapia de fortalecimiento"
             }
             """.formatted(idExpediente);
     }

     private void crearNotaSoap() throws Exception {
         mockMvc.perform(post("/api/notas-evolucion")
                         .with(authentication(comoFisioAsignado))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyNotaSoap()))
                 .andExpect(status().isCreated());
     }

     private void assertNombreEsperado(String nombreEnNota) {
         org.junit.jupiter.api.Assertions.assertEquals("Dra. Ana López", nombreEnNota);
     }
}