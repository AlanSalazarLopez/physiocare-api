package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.dto.paciente.PacienteCreadoResponse;
import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.repository.ExpedienteClinicoRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.PacienteService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Flujo completo de Paciente: validación de datos, alta administrativa
 * (con creación automática de expediente clínico), RBAC de los endpoints
 * REST, y desactivación lógica.
 *
 * Reemplaza a PacienteSmokeTest.java y PacienteCrudSmokeTest.java.
 */
@DisplayName("Paciente - flujo completo")
class PacienteFlowIntegrationTest extends BaseIntegrationTest {

     @Autowired
     private Validator validator;

     @Autowired
     private PacienteService pacienteService;

     @Autowired
     private PacienteRepository pacienteRepository;

     @Autowired
     private ExpedienteClinicoRepository expedienteClinicoRepository;

     private Authentication comoAdmin;

     @BeforeEach
     void seedAdmin() {
         Admin admin = authService.registrarAdmin(
                 "admin." + sufijoUnico(), "password123", "Admin Test");
         comoAdmin = autenticarComo(admin);
     }

     // ------------------------------------------------------------------
     // VALIDACIÓN
     // ------------------------------------------------------------------

     @Test
     @DisplayName("VALIDACIÓN - PacienteRequest vacío falla por campos obligatorios")
     void requestVacioFallaValidacion() {
         PacienteRequest invalido = PacienteRequest.builder().build();
         Set<ConstraintViolation<PacienteRequest>> violations = validator.validate(invalido);

         assertFalse(violations.isEmpty());
         assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("nombreCompleto")));
         assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fechaNacimiento")));
     }

     // ------------------------------------------------------------------
     // REGLA DE NEGOCIO: creación automática de expediente
     // ------------------------------------------------------------------

     @Test
     @DisplayName("REGLA DE NEGOCIO - al crear un paciente, se le genera un expediente clínico automáticamente")
     void crearPacienteGeneraExpedienteAutomaticamente() {
         PacienteRequest request = PacienteRequest.builder()
                 .nombreCompleto("Juan Pérez López")
                 .fechaNacimiento(LocalDate.of(1995, 5, 20))
                 .telefono("4421234567")
                 .email("juan.perez@example.com")
                 .medioContacto("WhatsApp")
                 .build();

         PacienteCreadoResponse response = pacienteService.crearPacienteAutogenerado(request);

         assertNotNull(response.getIdPaciente());
         assertTrue(
                 expedienteClinicoRepository.existsByPacienteIdUsuario(response.getIdPaciente()),
                 "El paciente recién creado debe tener un expediente clínico automáticamente"
         );
     }

     @Test
     @DisplayName("REGLA DE NEGOCIO - la respuesta de alta trae usuario y contraseña temporal generados")
     void crearPacienteGeneraCredenciales() {
         PacienteRequest request = PacienteRequest.builder()
                 .nombreCompleto("Ana Torres")
                 .fechaNacimiento(LocalDate.of(1990, 1, 1))
                 .build();

         PacienteCreadoResponse response = pacienteService.crearPacienteAutogenerado(request);

         assertNotNull(response.getNombreUsuarioGenerado());
         assertNotNull(response.getContrasenaTemporal());
         assertFalse(response.getNombreUsuarioGenerado().isBlank());
         assertTrue(response.getActivo());

         Paciente guardado = pacienteRepository.findById(response.getIdPaciente()).orElseThrow();
         assertEquals("ACTIVO", guardado.getUsuario().getEstado());
     }

     // ------------------------------------------------------------------
     // EXPERIENCIA DE USUARIO / REST - ADMIN
     // ------------------------------------------------------------------

     @Test
     @DisplayName("EXPERIENCIA - ADMIN crea, lista, consulta y desactiva un paciente (flujo completo)")
     void flujoCompletoAdmin() throws Exception {
         String body = """
             {
               "nombreCompleto": "Marta Ruiz",
               "fechaNacimiento": "1990-05-20",
               "telefono": "4271234567",
               "email": "marta@correo.com"
             }
             """;

         String creado = mockMvc.perform(post("/api/pacientes")
                         .with(authentication(comoAdmin))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isCreated())
                 .andExpect(jsonPath("$.nombreUsuarioGenerado").exists())
                 .andExpect(jsonPath("$.contrasenaTemporal").exists())
                 .andReturn().getResponse().getContentAsString();

         Long id = Long.valueOf(com.jayway.jsonpath.JsonPath.read(creado, "$.idPaciente").toString());

         mockMvc.perform(get("/api/pacientes").with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$").isArray());

         mockMvc.perform(get("/api/pacientes/{id}", id).with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.nombreCompleto").value("Marta Ruiz"));

         mockMvc.perform(patch("/api/pacientes/{id}/desactivar", id).with(authentication(comoAdmin)))
                 .andExpect(status().isNoContent());

         mockMvc.perform(get("/api/pacientes/{id}", id).with(authentication(comoAdmin)))
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.activo").value(false));
     }

     @Test
     @DisplayName("VALIDACIÓN REST - rechaza alta sin nombreCompleto ni fechaNacimiento (400)")
     void crearPacienteInvalidoViaHttp() throws Exception {
         mockMvc.perform(post("/api/pacientes")
                         .with(authentication(comoAdmin))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content("{}"))
                 .andExpect(status().isBadRequest());
     }

     // ------------------------------------------------------------------
     // RBAC
     // ------------------------------------------------------------------

     @Test
     @DisplayName("RBAC - FISIOTERAPEUTA también puede dar de alta pacientes")
     void fisioterapeutaPuedeCrearPaciente() throws Exception {
         var fisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dra. Ana López",
                 "4272222222", "ana@physiocare.com", "Rehabilitación deportiva");
         Authentication comoFisio = autenticarComo(fisio);

         String body = """
             {
               "nombreCompleto": "Paciente de Fisio",
               "fechaNacimiento": "1988-03-15"
             }
             """;

         mockMvc.perform(post("/api/pacientes")
                         .with(authentication(comoFisio))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isCreated());
     }

     @Test
     @DisplayName("RBAC - un PACIENTE no puede dar de alta a otros pacientes (403)")
     void pacienteNoPuedeCrearPaciente() throws Exception {
         Paciente paciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Paciente Normal",
                 LocalDate.of(1995, 3, 10), "4271111111", "paciente@correo.com", "EMAIL");
         Authentication comoPaciente = autenticarComo(paciente);

         String body = """
             {
               "nombreCompleto": "Otro Paciente",
               "fechaNacimiento": "1988-03-15"
             }
             """;

         mockMvc.perform(post("/api/pacientes")
                         .with(authentication(comoPaciente))
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(body))
                 .andExpect(status().isForbidden());
     }

     @Test
     @DisplayName("RBAC - solo ADMIN puede desactivar pacientes (FISIOTERAPEUTA recibe 403)")
     void fisioterapeutaNoPuedeDesactivarPaciente() throws Exception {
         Paciente paciente = authService.registrarPaciente(
                 "paciente." + sufijoUnico(), "password123", "Paciente Target",
                 LocalDate.of(1993, 6, 1), "4271112222", "target@correo.com", "EMAIL");

         var fisio = authService.registrarFisioterapeuta(
                 "fisio." + sufijoUnico(), "password123", "Dr. Fisio",
                 "4273333333", "fisio@physiocare.com", "General");
         Authentication comoFisio = autenticarComo(fisio);

         mockMvc.perform(patch("/api/pacientes/{id}/desactivar", paciente.getIdUsuario())
                         .with(authentication(comoFisio)))
                 .andExpect(status().isForbidden());
     }
}