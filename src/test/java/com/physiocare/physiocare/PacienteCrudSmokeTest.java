package com.physiocare.physiocare;

import com.physiocare.physiocare.model.Admin;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * CRUD smoke test de Paciente. Sirve doble propósito:
 * 1. Validar que el flujo real (Controller -> Service -> Repository -> DB) funciona.
 * 2. Cada bloque documenta el request/response real de un endpoint para el entregable.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=${DB_URL}",
    "spring.datasource.username=${DB_USERNAME}",
    "spring.datasource.password=${DB_PASSWORD}"
})
@Transactional
class PacienteCrudSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    private Authentication comoAdmin;
    private Long idPacienteCreado;

    @BeforeEach
    void seedAdmin() {
        // Usuario ADMIN real, persistido, para autenticar las peticiones protegidas
        Admin admin = authService.registrarAdmin(
                "admin.smoke." + System.nanoTime(), "password123", "Admin Smoke Test");
        UsuarioPrincipal principal = new UsuarioPrincipal(admin.getUsuario());
        comoAdmin = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
    }

    @Test
    @DisplayName("CREATE - ADMIN crea un paciente y recibe usuario/contraseña autogenerados")
    void crearPaciente() throws Exception {
        String body = """
            {
              "nombreCompleto": "Marta Ruiz",
              "fechaNacimiento": "1990-05-20",
              "telefono": "4271234567",
              "email": "marta@correo.com",
              "medioContacto": "WhatsApp"
            }
            """;

        mockMvc.perform(post("/api/pacientes")
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreCompleto").value("Marta Ruiz"))
                .andExpect(jsonPath("$.nombreUsuarioGenerado").exists())
                .andExpect(jsonPath("$.contrasenaTemporal").exists())
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    @DisplayName("CREATE - rechaza paciente sin nombreCompleto ni fechaNacimiento (400)")
    void crearPacienteInvalido() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("READ - ADMIN lista todos los pacientes")
    void listarPacientes() throws Exception {
        crearPacienteYGuardarId();

        mockMvc.perform(get("/api/pacientes").with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("READ - ADMIN obtiene un paciente por ID")
    void obtenerPacientePorId() throws Exception {
        crearPacienteYGuardarId();

        mockMvc.perform(get("/api/pacientes/{id}", idPacienteCreado).with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPaciente").value(idPacienteCreado))
                .andExpect(jsonPath("$.nombreCompleto").value("Marta Ruiz"));
    }

    @Test
    @DisplayName("UPDATE (equivalente) - ADMIN desactiva un paciente (soft-delete vía estado de Usuario)")
    void desactivarPaciente() throws Exception {
        crearPacienteYGuardarId();

        mockMvc.perform(patch("/api/pacientes/{id}/desactivar", idPacienteCreado)
                        .with(authentication(comoAdmin)))
                .andExpect(status().isNoContent());

        // Confirmamos que el estado realmente cambió
        mockMvc.perform(get("/api/pacientes/{id}", idPacienteCreado).with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    private void crearPacienteYGuardarId() throws Exception {
        String body = """
            {
              "nombreCompleto": "Marta Ruiz",
              "fechaNacimiento": "1990-05-20",
              "telefono": "4271234567",
              "email": "marta@correo.com"
            }
            """;

        String response = mockMvc.perform(post("/api/pacientes")
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        idPacienteCreado = com.jayway.jsonpath.JsonPath.read(response, "$.idPaciente").toString()
                .equals("null") ? null : Long.valueOf(com.jayway.jsonpath.JsonPath.read(response, "$.idPaciente").toString());
    }
}