package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.validation.ReglasContrasena;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Registro y contraseñas - validaciones")
class RegistroValidacionIntegrationTest extends BaseIntegrationTest {

    private String registro(String nombre, String contrasena, String telefono) {
        String usuario = "rv" + System.nanoTime() % 1_000_000_000L;
        return """
                {"nombreUsuario":"%s","contrasena":"%s","nombreCompleto":"%s","email":"%s@prueba.com","fechaNacimiento":"1990-05-10","telefono":"%s","medioContacto":"EMAIL"}
                """.formatted(usuario, contrasena, nombre, usuario, telefono);
    }

    private void esperarError(String cuerpo, String campo) throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores." + campo).exists());
    }

    @Test
    @DisplayName("VALIDACIÓN: el registro rechaza un teléfono con letras")
    void telefonoConLetras() throws Exception {
        esperarError(registro("Paciente Prueba", "Segura123!", "abcdefghij"), "telefono");
    }

    @Test
    @DisplayName("VALIDACIÓN: el registro rechaza un nombre con números")
    void nombreConNumeros() throws Exception {
        esperarError(registro("Paciente 123", "Segura123!", "4271234567"), "nombreCompleto");
    }

    @Test
    @DisplayName("VALIDACIÓN: el registro rechaza una contraseña de más de 72 bytes")
    void contrasenaDemasiadoLarga() throws Exception {
        esperarError(registro("Paciente Prueba", "Aa1!" + "ñ".repeat(35), "4271234567"), "contrasena");
    }

    @Test
    @DisplayName("CONTRATO: la contraseña temporal cumple la regla de contraseña fuerte")
    void contrasenaTemporalCumpleRegla() throws Exception {
        var admin = authService.registrarAdmin("rva" + System.nanoTime() % 1_000_000_000L, "password123", "Admin Prueba");

        for (int i = 0; i < 5; i++) {
            String respuesta = mockMvc.perform(post("/api/pacientes")
                            .with(authentication(autenticarComo(admin)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombreCompleto\":\"Paciente Temporal\",\"fechaNacimiento\":\"1990-05-10\"}"))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            String temporal = JsonPath.read(respuesta, "$.contrasenaTemporal");
            assertTrue(temporal.matches(ReglasContrasena.REGEX));
        }
    }
}
