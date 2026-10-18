package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.repository.CitaRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Flujo completo de Cita: prevención de traslapes (agendar y reprogramar),
 * transiciones de estado válidas/inválidas, RBAC de autoservicio (paciente
 * dueño vs ajeno), RBAC de fisio asignado (asistencia/pago) vs no asignado,
 * y validaciones de PagoAsistenciaUpdateRequest.
 *
 * Reemplaza a CitaCrudSmokeTest.java.
 */
@DisplayName("Cita - flujo completo")
class CitaFlowIntegrationTest extends BaseIntegrationTest {

     @Autowired
     private CitaRepository citaRepository;

     private static final LocalDate MANANA = LocalDate.now().plusDays(1);

     private Authentication comoPaciente;
     private Authentication comoFisio;
     private Authentication comoAdmin;
     private Long idPaciente;
     private Long idFisioterapeuta;

     @BeforeEach
     void seedUsuarios() {
         Paciente paciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Juan Pérez",
                 LocalDate.of(1995, 3, 10), "4271111111", "juan@correo.com", "EMAIL");
         comoPaciente = autenticarComo(paciente);
         idPaciente = paciente.getIdUsuario();

         Fisioterapeuta fisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dra. Ana López",
                 "4272222222", "ana@physiocare.com", "Rehabilitación deportiva");
         comoFisio = autenticarComo(fisio);
         idFisioterapeuta = fisio.getIdUsuario();

         Admin admin = authService.registrarAdmin(
                 "admin." + sufijoUnico(), "password123", "Admin Test");
         comoAdmin = autenticarComo(admin);
     }

     // ------------------------------------------------------------------
     // AGENDAR - éxito y RBAC
     // ------------------------------------------------------------------

     @Test
     @DisplayName("EXPERIENCIA - PACIENTE agenda una cita disponible")
     void pacienteAgendaCita() throws Exception {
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
     @DisplayName("RBAC - ADMIN también puede agendar citas")
     void adminAgendaCita() throws Exception {
         mockMvc.perform(post("/api/citas/agendar")
                         .with(authentication(comoAdmin))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyCita("09:00:00", "10:00:00")))
                 .andExpect(status().isCreated());
     }

     @Test
     @DisplayName("RBAC - un FISIOTERAPEUTA no puede agendar citas directamente")
     void fisioNoPuedeAgendarCita() throws Exception {
         mockMvc.perform(post("/api/citas/agendar")
                         .with(authentication(comoFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyCita("10:00:00", "11:00:00")))
                 .andExpect(status().isForbidden());
     }

     // ------------------------------------------------------------------
     // REGLA DE NEGOCIO - traslapes y validación de rango
     // ------------------------------------------------------------------

     @Test
     @DisplayName("REGLA DE NEGOCIO - rechaza doble-booking traslapado del mismo fisio")
     void rechazaTraslapeAlAgendar() throws Exception {
         agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(post("/api/citas/agendar")
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyCita("10:30:00", "11:30:00")))
                 .andExpect(status().isConflict());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - rechaza agendar con hora de inicio después de hora de fin (400 a nivel DTO)")
     void rechazaRangoHorarioInvalido() throws Exception {
         mockMvc.perform(post("/api/citas/agendar")
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyCita("12:00:00", "11:00:00")))
                 .andExpect(status().isBadRequest());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - reprogramar rechaza traslape contra OTRA cita propia del mismo fisio")
     void reprogramarRechazaTraslapeContraOtraCita() throws Exception {
         Long idCitaA = agendarCitaYGuardarId("10:00:00", "11:00:00");
         agendarCitaYGuardarId("14:00:00", "15:00:00"); // idCitaB, no la usamos por id

         String body = bodyReprogramacion("14:30:00", "15:30:00");

         mockMvc.perform(put("/api/citas/{id}/reprogramar", idCitaA)
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isConflict());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - reprogramar SÍ permite mover una cita a su propio horario original (auto-exclusión)")
     void reprogramarPermiteMismoHorarioPropio() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         // Mismo horario, solo cambia el motivo implícito vía mismo rango: no debe chocar consigo misma
         mockMvc.perform(put("/api/citas/{id}/reprogramar", idCita)
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyReprogramacion("10:00:00", "11:00:00")))
                 .andExpect(status().isOk());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - no se puede reprogramar una cita cancelada")
     void reprogramarCitaCanceladaFalla() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita).with(authentication(comoPaciente)))
                 .andExpect(status().isOk());

         mockMvc.perform(put("/api/citas/{id}/reprogramar", idCita)
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyReprogramacion("16:00:00", "17:00:00")))
                 .andExpect(status().isUnprocessableEntity());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - no se puede cancelar una cita ya completada")
     void cancelarCitaCompletadaFalla() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");
         forzarEstado(idCita, "COMPLETADA");

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita).with(authentication(comoPaciente)))
                 .andExpect(status().isUnprocessableEntity());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - solo se puede confirmar una cita en estado PENDIENTE")
     void confirmarCitaYaConfirmadaFalla() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/confirmar", idCita).with(authentication(comoFisio)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.estado").value("CONFIRMADA"));

         mockMvc.perform(patch("/api/citas/{id}/confirmar", idCita).with(authentication(comoFisio)))
                 .andExpect(status().isUnprocessableEntity());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - no se puede registrar pago dos veces sobre la misma cita")
     void registrarPagoDuplicadoFalla() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/pago", idCita)
                         .with(authentication(comoFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyPago(350, "EFECTIVO")))
                 .andExpect(status().isOk());

         mockMvc.perform(patch("/api/citas/{id}/pago", idCita)
                         .with(authentication(comoFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyPago(350, "EFECTIVO")))
                 .andExpect(status().isUnprocessableEntity());
     }

     @Test
     @DisplayName("VALIDACIÓN REST - registrar pago rechaza monto negativo o cero (400 a nivel DTO)")
     void registrarPagoMontoInvalido() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/pago", idCita)
                         .with(authentication(comoFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyPago(-100, "EFECTIVO")))
                 .andExpect(status().isBadRequest());
     }

     // ------------------------------------------------------------------
     // RBAC - autoservicio del paciente (dueño vs ajeno)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - un paciente NO puede reprogramar la cita de otro paciente")
     void pacienteAjenoNoPuedeReprogramar() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         Paciente otroPaciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Otro Paciente",
                 LocalDate.of(1990, 1, 1), "4270000000", "otro@correo.com", "EMAIL");
         Authentication comoOtroPaciente = autenticarComo(otroPaciente);

         mockMvc.perform(put("/api/citas/{id}/reprogramar", idCita)
                         .with(authentication(comoOtroPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyReprogramacion("16:00:00", "17:00:00")))
                 .andExpect(status().isUnauthorized());
     }

     @Test
     @DisplayName("RBAC - un paciente NO puede cancelar la cita de otro paciente")
     void pacienteAjenoNoPuedeCancelar() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         Paciente otroPaciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Otro Paciente",
                 LocalDate.of(1990, 1, 1), "4270000001", "otro2@correo.com", "EMAIL");
         Authentication comoOtroPaciente = autenticarComo(otroPaciente);

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita).with(authentication(comoOtroPaciente)))
                 .andExpect(status().isUnauthorized());
     }

     @Test
     @DisplayName("RBAC - un paciente NO puede ver las citas de otro paciente")
     void pacienteNoPuedeVerCitasDeOtro() throws Exception {
         Paciente otroPaciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Otro Paciente",
                 LocalDate.of(1990, 1, 1), "4270000002", "otro3@correo.com", "EMAIL");
         Authentication comoOtroPaciente = autenticarComo(otroPaciente);

         mockMvc.perform(get("/api/citas/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoOtroPaciente)))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - un paciente SÍ puede ver sus propias citas")
     void pacienteVeSusPropiasCitas() throws Exception {
         agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(get("/api/citas/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoPaciente)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$").isArray());
     }

     // ------------------------------------------------------------------
     // RBAC - fisio asignado vs no asignado (asistencia / pago)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - FISIOTERAPEUTA asignado puede registrar asistencia de su propia cita")
     void fisioAsignadoRegistraAsistencia() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/asistencia", idCita)
                         .with(authentication(comoFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyAsistenciaYPago("ASISTIO", 350, "EFECTIVO")))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.estadoAsistencia").value("ASISTIO"));
     }

     @Test
     @DisplayName("RBAC - un FISIOTERAPEUTA NO asignado no puede registrar asistencia (403)")
     void fisioNoAsignadoNoRegistraAsistencia() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         Fisioterapeuta otroFisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dr. Otro",
                 "4273333333", "otro@physiocare.com", "General");
         Authentication comoOtroFisio = autenticarComo(otroFisio);

         mockMvc.perform(patch("/api/citas/{id}/asistencia", idCita)
                         .with(authentication(comoOtroFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyAsistenciaYPago("ASISTIO", 350, "EFECTIVO")))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - un FISIOTERAPEUTA NO asignado no puede registrar pago (403)")
     void fisioNoAsignadoNoRegistraPago() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         Fisioterapeuta otroFisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dr. Otro",
                 "4274444444", "otro2@physiocare.com", "General");
         Authentication comoOtroFisio = autenticarComo(otroFisio);

         mockMvc.perform(patch("/api/citas/{id}/pago", idCita)
                         .with(authentication(comoOtroFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyPago(350, "EFECTIVO")))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - solo ADMIN puede listar citas por estado")
     void soloAdminListaPorEstado() throws Exception {
         mockMvc.perform(get("/api/citas/estado").param("estado", "PENDIENTE")
                         .with(authentication(comoFisio)))
                 .andExpect(status().isForbidden());

         mockMvc.perform(get("/api/citas/estado").param("estado", "PENDIENTE")
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk());
     }

     // ------------------------------------------------------------------
     // B6 - motivo de cancelación
     // ------------------------------------------------------------------

     @Test
     @DisplayName("B6 - cancelar con motivo lo guarda y lo devuelve")
     void cancelarConMotivoLoGuardaYLoDevuelve() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita)
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content("{\"motivo\": \"Imprevisto de trabajo\"}"))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.estado").value("CANCELADA"))
                 .andExpect(jsonPath("$.motivoCancelacion").value("Imprevisto de trabajo"));
     }

     @Test
     @DisplayName("B6 - cancelar SIN cuerpo sigue funcionando y deja el motivo vacío")
     void cancelarSinCuerpoSigueFuncionando() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita)
                         .with(authentication(comoPaciente)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.estado").value("CANCELADA"))
                 .andExpect(jsonPath("$.motivoCancelacion").doesNotExist());
     }

     @Test
     @DisplayName("B6 - un motivo en blanco se guarda como vacío")
     void motivoEnBlancoSeGuardaVacio() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita)
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content("{\"motivo\": \"   \"}"))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.estado").value("CANCELADA"))
                 .andExpect(jsonPath("$.motivoCancelacion").doesNotExist());
     }

     @Test
     @DisplayName("VALIDACIÓN - un motivo de más de 255 caracteres es rechazado (400)")
     void motivoDemasiadoLargoEsRechazado() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");
         String motivoLargo = "x".repeat(256);

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita)
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content("{\"motivo\": \"" + motivoLargo + "\"}"))
                 .andExpect(status().isBadRequest())
                 .andExpect(jsonPath("$.errores.motivo").exists());
     }

     @Test
     @DisplayName("B6 - ADMIN también puede cancelar con motivo")
     void adminCancelaConMotivo() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");

         mockMvc.perform(patch("/api/citas/{id}/cancelar", idCita)
                         .with(authentication(comoAdmin))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content("{\"motivo\": \"Cancelada por la clinica\"}"))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.motivoCancelacion").value("Cancelada por la clinica"));
     }

     // ------------------------------------------------------------------
     // B5 - listar todas las citas (ADMIN)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("B5 - ADMIN lista todas las citas con nombres de paciente y fisioterapeuta")
     void adminListaTodasLasCitasConNombres() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");
         String filtroCita = "$[?(@.idCita == " + idCita + ")]";

         mockMvc.perform(get("/api/citas").with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath(filtroCita + ".nombrePaciente").value(hasItem(startsWith("Juan"))))
                 .andExpect(jsonPath(filtroCita + ".nombreFisioterapeuta").value(hasItem(startsWith("Dra."))))
                 .andExpect(jsonPath("$[*].paciente").doesNotExist())
                 .andExpect(jsonPath("$[*].fisioterapeuta").doesNotExist());
     }

     @Test
     @DisplayName("B5 - los filtros de fecha y estado se pueden combinar")
     void listarTodasFiltraPorFechaYEstado() throws Exception {
         Long idCita = agendarCitaYGuardarId("10:00:00", "11:00:00");
         String filtroCita = "$[?(@.idCita == " + idCita + ")]";

         // fecha y estado que coinciden: aparece, y todo lo devuelto es PENDIENTE
         mockMvc.perform(get("/api/citas")
                         .param("fecha", MANANA.toString())
                         .param("estado", "PENDIENTE")
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath(filtroCita + ".idCita").value(hasItem(idCita.intValue())))
                 .andExpect(jsonPath("$[?(@.estado != 'PENDIENTE')]").isEmpty());

         // solo estado: aparece
         mockMvc.perform(get("/api/citas")
                         .param("estado", "pendiente")
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath(filtroCita + ".idCita").value(hasItem(idCita.intValue())));

         // otra fecha: no aparece
         mockMvc.perform(get("/api/citas")
                         .param("fecha", MANANA.plusDays(400).toString())
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath(filtroCita).isEmpty());

         // otro estado: no aparece
         mockMvc.perform(get("/api/citas")
                         .param("fecha", MANANA.toString())
                         .param("estado", "CANCELADA")
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath(filtroCita).isEmpty());
     }

     @Test
     @DisplayName("B5 - un estado desconocido en el filtro es rechazado (422)")
     void listarTodasRechazaEstadoInvalido() throws Exception {
         mockMvc.perform(get("/api/citas")
                         .param("estado", "INVENTADO")
                         .with(authentication(comoAdmin)))
                 .andExpect(status().isUnprocessableEntity());
     }

     @Test
     @DisplayName("RBAC - solo ADMIN puede listar todas las citas")
     void soloAdminListaTodasLasCitas() throws Exception {
         mockMvc.perform(get("/api/citas").with(authentication(comoFisio)))
                 .andExpect(status().isForbidden());

         mockMvc.perform(get("/api/citas").with(authentication(comoPaciente)))
                 .andExpect(status().isForbidden());

         mockMvc.perform(get("/api/citas"))
                 .andExpect(status().isUnauthorized());
     }

     // ------------------------------------------------------------------
     // CONTRATO - las citas salen como DTO
     // ------------------------------------------------------------------

     @Test
     @DisplayName("CONTRATO - las respuestas de cita traen ids y nombres, no las entidades paciente/fisioterapeuta")
     void respuestasDeCitaNoExponenEntidadesAnidadas() throws Exception {
         mockMvc.perform(post("/api/citas/agendar")
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyCita("10:00:00", "11:00:00")))
                 .andExpect(status().isCreated())
                 .andExpect(jsonPath("$.idPaciente").value(idPaciente.intValue()))
                 .andExpect(jsonPath("$.idFisioterapeuta").value(idFisioterapeuta.intValue()))
                 .andExpect(jsonPath("$.nombrePaciente").value(startsWith("Juan")))
                 .andExpect(jsonPath("$.nombreFisioterapeuta").value(startsWith("Dra.")))
                 .andExpect(jsonPath("$.paciente").doesNotExist())
                 .andExpect(jsonPath("$.fisioterapeuta").doesNotExist());

         mockMvc.perform(get("/api/citas/paciente/{idPaciente}", idPaciente)
                         .with(authentication(comoPaciente)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$[0].nombrePaciente").exists())
                 .andExpect(jsonPath("$[*].paciente").doesNotExist())
                 .andExpect(jsonPath("$[*].fisioterapeuta").doesNotExist());
     }

     // ------------------------------------------------------------------
     // Helpers
     // ------------------------------------------------------------------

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

     private String bodyReprogramacion(String horaInicio, String horaFin) {
         return """
             {
               "idPaciente": %d,
               "idFisioterapeuta": %d,
               "fecha": "%s",
               "horaInicio": "%s",
               "horaFin": "%s",
               "motivo": "Reprogramada"
             }
             """.formatted(idPaciente, idFisioterapeuta, MANANA, horaInicio, horaFin);
     }

     private String bodyPago(int monto, String metodoPago) {
         return """
             {
               "estadoAsistencia": "ASISTIO",
               "monto": %d,
               "metodoPago": "%s"
             }
             """.formatted(monto, metodoPago);
     }

     private String bodyAsistenciaYPago(String estadoAsistencia, int monto, String metodoPago) {
         return """
             {
               "estadoAsistencia": "%s",
               "monto": %d,
               "metodoPago": "%s"
             }
             """.formatted(estadoAsistencia, monto, metodoPago);
     }

     private Long agendarCitaYGuardarId(String horaInicio, String horaFin) throws Exception {
         String response = mockMvc.perform(post("/api/citas/agendar")
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyCita(horaInicio, horaFin)))
                 .andExpect(status().isCreated())
                 .andReturn().getResponse().getContentAsString();

         return Long.valueOf(JsonPath.read(response, "$.idCita").toString());
     }

     private void forzarEstado(Long idCita, String estado) {
         Cita cita = citaRepository.findById(idCita).orElseThrow();
         cita.setEstado(estado);
         citaRepository.save(cita);
     }
}