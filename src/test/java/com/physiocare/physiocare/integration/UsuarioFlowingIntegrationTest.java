package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Paciente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * B8: los endpoints de /api/usuarios devuelven UsuarioResponse
 * {idUsuario, nombreUsuario, estado, rol} y nunca la entidad.
 *
 * Idea clave: se afirma que el JSON tiene EXACTAMENTE 4 campos. Si en el
 * futuro alguien agrega un campo sensible al DTO (o vuelve a exponer la
 * entidad), esta prueba falla.
 */
@DisplayName("Usuarios - contrato de respuesta (B8) y permisos")
class UsuarioFlowIntegrationTest extends BaseIntegrationTest {

     private Admin crearAdmin() {
         return authService.registrarAdmin("admin." + sufijoUnico(), "password123", "Admin Test");
     }

     // Sin puntos en el username: se usa como variable de ruta en /username/{nombreUsuario}
     private Paciente crearPaciente(String prefijo, String telefono) {
         String username = prefijo + sufijoUnico();
         return authService.registrarPaciente(
                 username, "password123", "Paciente " + prefijo,
                 LocalDate.of(1990, 1, 1), telefono, username + "@correo.com", "EMAIL");
     }

     // ------------------------------------------------------------------
     // CONTRATO (ADMIN)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("CONTRATO - GET /api/usuarios devuelve DTOs sin contraseña y con rol como texto")
     void listaDevuelveDtoSinContrasena() throws Exception {
         Admin admin = crearAdmin();
         crearPaciente("lista", "4270000001");

         mockMvc.perform(get("/api/usuarios")
                         .with(authentication(autenticarComo(admin))))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$[0].idUsuario").exists())
                 .andExpect(jsonPath("$[0].nombreUsuario").exists())
                 .andExpect(jsonPath("$[0].estado").exists())
                 .andExpect(jsonPath("$[0].rol").isString())
                 .andExpect(jsonPath("$[0].*", hasSize(4)))
                 .andExpect(jsonPath("$[*].contrasena").doesNotExist())
                 .andExpect(jsonPath("$[*].rol.nombreRol").doesNotExist());
     }

     @Test
     @DisplayName("CONTRATO - GET /api/usuarios/{id} devuelve exactamente 4 campos y rol como texto")
     void adminLeePorIdConContratoDelDto() throws Exception {
         Admin admin = crearAdmin();
         Paciente paciente = crearPaciente("porid", "4270000002");

         mockMvc.perform(get("/api/usuarios/{id}", paciente.getIdUsuario())
                         .with(authentication(autenticarComo(admin))))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.idUsuario").value(paciente.getIdUsuario().intValue()))
                 .andExpect(jsonPath("$.nombreUsuario").value(paciente.getUsuario().getNombreUsuario()))
                 .andExpect(jsonPath("$.estado").value("ACTIVO"))
                 .andExpect(jsonPath("$.rol").value("PACIENTE"))
                 .andExpect(jsonPath("$.*", hasSize(4)))
                 .andExpect(jsonPath("$.contrasena").doesNotExist());
     }

     @Test
     @DisplayName("CONTRATO - GET /api/usuarios/username/{u} devuelve el mismo DTO")
     void adminLeePorUsernameConContratoDelDto() throws Exception {
         Admin admin = crearAdmin();
         Paciente paciente = crearPaciente("poruser", "4270000003");
         String username = paciente.getUsuario().getNombreUsuario();

         mockMvc.perform(get("/api/usuarios/username/{u}", username)
                         .with(authentication(autenticarComo(admin))))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.nombreUsuario").value(username))
                 .andExpect(jsonPath("$.rol").value("PACIENTE"))
                 .andExpect(jsonPath("$.*", hasSize(4)))
                 .andExpect(jsonPath("$.contrasena").doesNotExist());
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - usuario inexistente devuelve 404")
     void usuarioInexistenteDevuelve404() throws Exception {
         Admin admin = crearAdmin();

         mockMvc.perform(get("/api/usuarios/{id}", 999999999L)
                         .with(authentication(autenticarComo(admin))))
                 .andExpect(status().isNotFound());
     }

     @Test
     @DisplayName("CONTRATO - PATCH /api/usuarios/{id}/estado devuelve el DTO con el estado nuevo")
     void cambiarEstadoDevuelveDto() throws Exception {
         Admin admin = crearAdmin();
         Paciente paciente = crearPaciente("estado", "4270000004");

         mockMvc.perform(patch("/api/usuarios/{id}/estado", paciente.getIdUsuario())
                         .param("nuevoEstado", "INACTIVO")
                         .with(authentication(autenticarComo(admin))))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.estado").value("INACTIVO"))
                 .andExpect(jsonPath("$.rol").value("PACIENTE"))
                 .andExpect(jsonPath("$.*", hasSize(4)))
                 .andExpect(jsonPath("$.contrasena").doesNotExist());
     }

     // ------------------------------------------------------------------
     // PERMISOS (RBAC)
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - un usuario puede leer su propio registro (200)")
     void usuarioLeeSuPropioRegistro() throws Exception {
         Paciente paciente = crearPaciente("propio", "4270000005");

         mockMvc.perform(get("/api/usuarios/{id}", paciente.getIdUsuario())
                         .with(authentication(autenticarComo(paciente))))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.idUsuario").value(paciente.getIdUsuario().intValue()))
                 .andExpect(jsonPath("$.*", hasSize(4)));
     }

     @Test
     @DisplayName("RBAC - un paciente no puede leer el registro de otro usuario (403)")
     void pacienteNoLeeRegistroAjeno() throws Exception {
         Paciente yo = crearPaciente("yo", "4270000006");
         Paciente otro = crearPaciente("otro", "4270000007");

         mockMvc.perform(get("/api/usuarios/{id}", otro.getIdUsuario())
                         .with(authentication(autenticarComo(yo))))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - un paciente no puede listar usuarios ni buscar por username (403)")
     void pacienteNoListaNiBuscaPorUsername() throws Exception {
         Paciente paciente = crearPaciente("sinlista", "4270000008");

         mockMvc.perform(get("/api/usuarios")
                         .with(authentication(autenticarComo(paciente))))
                 .andExpect(status().isForbidden());

         mockMvc.perform(get("/api/usuarios/username/{u}", paciente.getUsuario().getNombreUsuario())
                         .with(authentication(autenticarComo(paciente))))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - un paciente no puede cambiar estados (403)")
     void pacienteNoCambiaEstado() throws Exception {
         Paciente paciente = crearPaciente("noestado", "4270000009");

         mockMvc.perform(patch("/api/usuarios/{id}/estado", paciente.getIdUsuario())
                         .param("nuevoEstado", "INACTIVO")
                         .with(authentication(autenticarComo(paciente))))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("SEGURIDAD - sin token, /api/usuarios es rechazado (401)")
     void sinTokenEsRechazado() throws Exception {
         mockMvc.perform(get("/api/usuarios"))
                 .andExpect(status().isUnauthorized());
     }
}