// src/test/java/com/physiocare/physiocare/AuthFisioUsuarioSmokeTest.java
package com.physiocare.physiocare;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
class AuthFisioUsuarioSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    private String tokenAdmin;
    private Long idAdmin;

    // ---------- RF-01/RF-03: Auth via HTTP real ----------

    @Test
    @DisplayName("CREATE - registro publico de paciente vía HTTP genera token JWT")
    void registroPacienteViaHttp() throws Exception {
        String body = """
            {
              "nombreUsuario": "paciente.http.%s",
              "contrasena": "Password123",
              "nombreCompleto": "Sofia Torres",
              "email": "sofia@correo.com",
              "fechaNacimiento": "1993-07-10",
              "telefono": "4275551234",
              "medioContacto": "EMAIL"
            }
            """.formatted(System.nanoTime());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.rol").value("PACIENTE"))
                .andExpect(jsonPath("$.mensaje").value("Registro exitoso"));
    }

    @Test
    @DisplayName("CREATE (rechazo) - registro con email invalido regresa 400")
    void registroPacienteEmailInvalido() throws Exception {
        String body = """
            {
              "nombreUsuario": "paciente.invalido.%s",
              "contrasena": "Password123",
              "nombreCompleto": "Test Invalido",
              "email": "no-es-un-email",
              "fechaNacimiento": "1993-07-10"
            }
            """.formatted(System.nanoTime());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("SEGURIDAD - login con contrasena incorrecta es rechazado")
    void loginContrasenaIncorrecta() throws Exception {
        long suffix = System.nanoTime();
        registrarPacienteDePrueba(suffix);

        String body = """
            {"nombreUsuario":"paciente.login.%s","contrasena":"contrasena-mala"}
            """.formatted(suffix);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    // ---------- RF: gestion de fisioterapeutas ----------

    @Test
    @DisplayName("CREATE - ADMIN crea un fisioterapeuta vía HTTP")
    void crearFisioterapeuta() throws Exception {
        autenticarComoAdmin();

        String body = """
            {
              "nombreUsuario": "fisio.http.%s",
              "contrasena": "Password123",
              "nombreCompleto": "Dr. Luis Vega",
              "telefono": "4276667788",
              "correo": "luis@physiocare.com",
              "especialidad": "Neurologica"
            }
            """.formatted(System.nanoTime());

        mockMvc.perform(post("/api/fisioterapeutas")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreCompleto").value("Dr. Luis Vega"))
                .andExpect(jsonPath("$.especialidad").value("Neurologica"));
    }

    @Test
    @DisplayName("SEGURIDAD - un PACIENTE no puede crear fisioterapeutas")
    void pacienteNoPuedeCrearFisio() throws Exception {
        long suffix = System.nanoTime();
        registrarPacienteDePrueba(suffix);
        String tokenPaciente = login("paciente.login." + suffix, "Password123");

        String body = """
            {"nombreUsuario":"fisio.intruso","contrasena":"Password123",
             "nombreCompleto":"X","telefono":"1","correo":"x@x.com","especialidad":"X"}
            """;

        mockMvc.perform(post("/api/fisioterapeutas")
                        .header("Authorization", "Bearer " + tokenPaciente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("READ - lista todos los fisioterapeutas")
    void listarFisioterapeutas() throws Exception {
        autenticarComoAdmin();

        mockMvc.perform(get("/api/fisioterapeutas")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    // ---------- RF-19/RF-20/RF-21: gestion de usuarios ----------

    @Test
    @DisplayName("READ - ADMIN lista todos los usuarios")
    void listarUsuarios() throws Exception {
        autenticarComoAdmin();

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("RF-19/20 - ADMIN desactiva y luego reactiva un usuario")
    void cambiarEstadoUsuario() throws Exception {
        autenticarComoAdmin();
        long suffix = System.nanoTime();
        registrarPacienteDePrueba(suffix);

        String responseLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nombreUsuario":"paciente.login.%s","contrasena":"Password123"}
                            """.formatted(suffix)))
                .andReturn().getResponse().getContentAsString();

        Long idPaciente = Long.valueOf(JsonPath.read(responseLogin, "$.idUsuario").toString());

        mockMvc.perform(patch("/api/usuarios/{id}/estado", idPaciente)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("nuevoEstado", "INACTIVO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO"));

        mockMvc.perform(patch("/api/usuarios/{id}/estado", idPaciente)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("nuevoEstado", "ACTIVO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
    }

    @Test
    @DisplayName("Regla de negocio - rechaza estado invalido distinto de ACTIVO/INACTIVO")
    void cambiarEstadoUsuarioInvalido() throws Exception {
        autenticarComoAdmin();

        mockMvc.perform(patch("/api/usuarios/{id}/estado", idAdmin)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("nuevoEstado", "BORRADO"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Helpers ----------

    private void registrarPacienteDePrueba(long suffix) throws Exception {
        String body = """
            {
              "nombreUsuario": "paciente.login.%s",
              "contrasena": "Password123",
              "nombreCompleto": "Usuario Prueba",
              "email": "prueba@correo.com",
              "fechaNacimiento": "1990-01-01"
            }
            """.formatted(suffix);

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private String login(String usuario, String contrasena) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nombreUsuario":"%s","contrasena":"%s"}
                            """.formatted(usuario, contrasena)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.token").toString();
    }

    private void autenticarComoAdmin() throws Exception {
        // Usa el admin que crea AdminBootstrapRunner al arrancar la app.
        // Si tu usuario/contrasena de bootstrap son distintos, ajusta aqui.
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nombreUsuario":"admin","contrasena":"TU_CONTRASENA_DE_BOOTSTRAP"}
                            """))
                .andReturn().getResponse().getContentAsString();

        tokenAdmin = JsonPath.read(response, "$.token").toString();
        idAdmin = Long.valueOf(JsonPath.read(response, "$.idUsuario").toString());
    }
    @Test
void debugEnvVars() {
    System.out.println("DB_URL visto por el test: " + System.getenv("DB_URL"));
    System.out.println("DB_URL como system property: " + System.getProperty("DB_URL"));
}
}
