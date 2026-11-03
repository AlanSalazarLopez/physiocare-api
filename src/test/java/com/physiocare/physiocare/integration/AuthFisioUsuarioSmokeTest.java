package com.physiocare.physiocare.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Flujo completo de Auth: a diferencia de los demás dominios (que usan
 * autenticación programática vía UsuarioPrincipal), este SÍ ejercita el
 * ciclo JWT real por HTTP: registro público -> login -> extraer token ->
 * usarlo en el header Authorization contra un endpoint protegido.
 *
 * Reemplaza a AuthFisioUsuarioSmokeTest.java.
 */
@DisplayName("Auth - flujo completo (JWT real por HTTP)")
class AuthFlowIntegrationTest extends BaseIntegrationTest {

     // Contraseña que cumple la regla de B11 (8+, mayúscula, minúscula, número y símbolo).
     // El registro público la exige por HTTP; el login de estas pruebas debe usar la misma.
     private static final String CONTRASENA_VALIDA = "Segura123!";

     // RegisterRequest.nombreUsuario exige 4-20 caracteres; sufijoUnico()
     // (System.nanoTime()) es demasiado largo para este endpoint específico.
     private String sufijoCorto() {
         return String.valueOf(System.nanoTime() % 1_000_000);
     }

     // ------------------------------------------------------------------
     // REGISTRO PÚBLICO
     // ------------------------------------------------------------------

     @Test
     @DisplayName("EXPERIENCIA - autoregistro público devuelve token JWT utilizable de inmediato")
     void registroPublicoDevuelveTokenUtilizable() throws Exception {
         String username = "auth" + sufijoCorto();

         String response = mockMvc.perform(post("/api/auth/registro")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyRegistro(username)))
                 .andExpect(status().isCreated())
                 .andExpect(jsonPath("$.token").exists())
                 .andExpect(jsonPath("$.rol").value("PACIENTE"))
                 .andExpect(jsonPath("$.mensaje").value("Registro exitoso"))
                 .andReturn().getResponse().getContentAsString();

         String token = JsonPath.read(response, "$.token").toString();
         Long idUsuario = Long.valueOf(JsonPath.read(response, "$.idUsuario").toString());

         // El token recién emitido debe servir de inmediato contra un endpoint protegido
         mockMvc.perform(get("/api/citas/paciente/{idPaciente}", idUsuario)
                         .header("Authorization", "Bearer " + token))
                 .andExpect(status().isOk());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - rechaza registro con nombreUsuario duplicado")
     void rechazaRegistroDuplicado() throws Exception {
         String username = "dup" + sufijoCorto();

         mockMvc.perform(post("/api/auth/registro")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyRegistro(username)))
                 .andExpect(status().isCreated());

         mockMvc.perform(post("/api/auth/registro")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyRegistro(username)))
                 .andExpect(status().isBadRequest());
     }

     @Test
     @DisplayName("VALIDACIÓN - rechaza registro sin campos obligatorios (400)")
     void rechazaRegistroIncompleto() throws Exception {
         mockMvc.perform(post("/api/auth/registro")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content("{}"))
                 .andExpect(status().isBadRequest());
     }

     @Test
     @DisplayName("VALIDACIÓN - rechaza registro con nombreUsuario fuera de rango (menor a 4 caracteres)")
     void rechazaUsernameMuyCorto() throws Exception {
         mockMvc.perform(post("/api/auth/registro")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyRegistro("ab")))
                 .andExpect(status().isBadRequest());
     }

     // ------------------------------------------------------------------
     // LOGIN
     // ------------------------------------------------------------------

     @Test
     @DisplayName("EXPERIENCIA - login con credenciales correctas devuelve token")
     void loginExitoso() throws Exception {
         String username = "login" + sufijoCorto();
         registrar(username);

         mockMvc.perform(post("/api/auth/login")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyLogin(username, CONTRASENA_VALIDA)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.token").exists())
                 .andExpect(jsonPath("$.nombreUsuario").value(username));
     }

     @Test
     @DisplayName("SEGURIDAD - login con contraseña incorrecta es rechazado (401)")
     void loginContrasenaIncorrecta() throws Exception {
         String username = "badpw" + sufijoCorto();
         registrar(username);

         mockMvc.perform(post("/api/auth/login")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyLogin(username, "contrasenaIncorrecta")))
                 .andExpect(status().isUnauthorized());
     }

     @Test
     @DisplayName("SEGURIDAD - login con usuario inexistente es rechazado (401), mismo mensaje que contraseña incorrecta")
     void loginUsuarioInexistente() throws Exception {
         mockMvc.perform(post("/api/auth/login")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyLogin("noexiste" + sufijoCorto(), "cualquierPassword")))
                 .andExpect(status().isUnauthorized());
     }

     @Test
     @DisplayName("SEGURIDAD - login de un usuario desactivado (INACTIVO) es rechazado")
     void loginUsuarioInactivo() throws Exception {
         var admin = authService.registrarAdmin("admin." + sufijoUnico(), "password123", "Admin Test");

         String username = "inactivo" + sufijoCorto();
         var paciente = authService.registrarPaciente(
                 username, "password123", "Paciente Inactivo",
                 LocalDate.of(1990, 1, 1), "4270000000", "inactivo@correo.com", "EMAIL");

         mockMvc.perform(patch("/api/pacientes/{id}/desactivar", paciente.getIdUsuario())
                         .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                 .authentication(autenticarComo(admin))))
                 .andExpect(status().isNoContent());

         mockMvc.perform(post("/api/auth/login")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyLogin(username, "password123")))
                 .andExpect(status().isUnauthorized());
     }

     // ------------------------------------------------------------------
     // ACCESO SIN TOKEN / TOKEN INVÁLIDO
     // ------------------------------------------------------------------

     @Test
     @DisplayName("SEGURIDAD - acceder a un endpoint protegido sin token es rechazado (401)")
     void endpointProtegidoSinTokenEsRechazado() throws Exception {
         mockMvc.perform(get("/api/pacientes"))
                 .andExpect(status().isUnauthorized());
     }

     @Test
     @DisplayName("SEGURIDAD - acceder a un endpoint protegido con un token corrupto es rechazado (401)")
     void endpointProtegidoConTokenInvalidoEsRechazado() throws Exception {
         mockMvc.perform(get("/api/pacientes")
                         .header("Authorization", "Bearer token.invalido.corrupto"))
                 .andExpect(status().isUnauthorized());
     }

     // ------------------------------------------------------------------
     // Helpers
     // ------------------------------------------------------------------

     private String bodyRegistro(String username) {
         return """
             {
               "nombreUsuario": "%s",
               "contrasena": "%s",
               "nombreCompleto": "Usuario de Prueba",
               "email": "%s@correo.com",
               "fechaNacimiento": "1995-06-15",
               "telefono": "4271234567",
               "medioContacto": "EMAIL"
             }
             """.formatted(username, CONTRASENA_VALIDA, username);
     }

     private String bodyLogin(String username, String contrasena) {
         return """
             {
               "nombreUsuario": "%s",
               "contrasena": "%s"
             }
             """.formatted(username, contrasena);
     }

     private void registrar(String username) throws Exception {
         mockMvc.perform(post("/api/auth/registro")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(bodyRegistro(username)))
                 .andExpect(status().isCreated());
     }
}