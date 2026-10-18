package com.physiocare.physiocare;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S1 (rutas públicas y /health) + B9 (respuesta enriquecida del login).
 * Mismo estilo que AuthFisioUsuarioSmokeTest: contexto completo contra Neon,
 * con rollback por @Transactional.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SeguridadWebYLoginSmokeTest {

    private static final String CONTRASENA_VALIDA = "Clave#2026a";

    @Autowired
    private MockMvc mockMvc;

    // ------------------------------------------------------------------
    // S1
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S1 - /health es público y responde UP sin token")
    void healthEsPublico() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("S1 - los recursos estáticos no se bloquean por seguridad (ni 401 ni 403)")
    void estaticosNoSeBloquean() throws Exception {
        String[] rutas = {"/", "/index.html", "/css/app.css", "/js/app.js", "/img/logo.png", "/favicon.ico"};

        for (String ruta : rutas) {
            int estado = mockMvc.perform(get(ruta)).andReturn().getResponse().getStatus();
            // Si el archivo aún no existe, 404 es correcto; lo que no debe pasar es 401/403.
            assertThat(estado).as("estado de %s", ruta).isNotIn(401, 403);
        }
    }

    @Test
    @DisplayName("S1 - la API sigue protegida: sin token responde 401")
    void apiSigueProtegida() throws Exception {
        mockMvc.perform(get("/api/pacientes"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------
    // B9
    // ------------------------------------------------------------------

    @Test
    @DisplayName("B9 - login de paciente devuelve rol, idPaciente, nombre y token")
    void loginPacienteTraePerfil() throws Exception {
        long suffix = System.nanoTime();
        String usuario = "t" + (suffix % 1_000_000_000L); // máx. 10 caracteres (el límite es 20)

        String registro = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nombreUsuario":"%s","contrasena":"%s","nombreCompleto":"Paciente Prueba",
                             "fechaNacimiento":"1995-05-20","telefono":"%010d",
                             "email":"%s@prueba.com","medioContacto":"WhatsApp"}
                            """.formatted(usuario, CONTRASENA_VALIDA, suffix % 10_000_000_000L, usuario)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer idUsuario = JsonPath.read(registro, "$.idUsuario");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nombreUsuario":"%s","contrasena":"%s"}
                            """.formatted(usuario, CONTRASENA_VALIDA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("PACIENTE"))
                .andExpect(jsonPath("$.idUsuario").value(idUsuario))
                .andExpect(jsonPath("$.idPaciente").value(idUsuario))
                .andExpect(jsonPath("$.nombre").value("Paciente Prueba"))
                .andExpect(jsonPath("$.idFisioterapeuta").doesNotExist())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipoToken").value("Bearer"));
    }
}