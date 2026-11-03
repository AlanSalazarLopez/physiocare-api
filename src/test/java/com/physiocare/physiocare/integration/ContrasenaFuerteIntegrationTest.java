package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Paciente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * B11: contraseña fuerte en el servidor (registro público, crear fisioterapeuta,
 * crear administrador y cambio de contraseña).
 */
class ContrasenaFuerteIntegrationTest extends BaseIntegrationTest {

    // Usernames y teléfonos cortos: RegisterRequest exige usuario de 4 a 20 caracteres
    private String usernameCorto() {
        return "cf" + String.format("%06d", System.nanoTime() % 1_000_000L);
    }

    private String telefonoUnico() {
        return "55" + String.format("%08d", System.nanoTime() % 100_000_000L);
    }

    private String jsonRegistro(String contrasena) {
        String username = usernameCorto();
        return """
                {"nombreUsuario":"%s","contrasena":"%s","nombreCompleto":"Paciente Prueba","email":"%s@prueba.com","fechaNacimiento":"1990-05-10","telefono":"%s","medioContacto":"EMAIL"}
                """.formatted(username, contrasena, username, telefonoUnico());
    }

    private Paciente crearPaciente() {
        return authService.registrarPaciente(
                usernameCorto(), "password123", "Paciente Prueba",
                LocalDate.of(1990, 5, 10), telefonoUnico(),
                "cf" + sufijoUnico() + "@prueba.com", "EMAIL");
    }

    // ---------- Registro público ----------

    @ParameterizedTest(name = "contraseña débil rechazada: {0}")
    @ValueSource(strings = {"password123", "PASSWORD123!", "Password!!!", "Password123", "Pa1!"})
    @DisplayName("VALIDACIÓN: el registro rechaza contraseñas que incumplen la regla con 400")
    void registroRechazaContrasenaDebil(String contrasena) throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRegistro(contrasena)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasena").exists());
    }

    @Test
    @DisplayName("CONTRATO: el registro acepta una contraseña que cumple la regla")
    void registroAceptaContrasenaFuerte() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRegistro("Segura123!")))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.token").exists());
    }

    // ---------- Cambio de contraseña ----------

    @Test
    @DisplayName("VALIDACIÓN: cambiar contraseña rechaza una nueva contraseña débil con 400")
    void cambiarContrasenaRechazaNuevaDebil() throws Exception {
        Paciente paciente = crearPaciente();

        mockMvc.perform(patch("/api/usuarios/cambiar-contrasena")
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasenaActual\":\"password123\",\"nuevaContrasena\":\"debil\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nuevaContrasena").exists());
    }

    @Test
    @DisplayName("VALIDACIÓN: cambiar contraseña con un campo faltante da 400 (antes daba 500)")
    void cambiarContrasenaConCampoFaltanteDa400() throws Exception {
        Paciente paciente = crearPaciente();

        mockMvc.perform(patch("/api/usuarios/cambiar-contrasena")
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasenaActual\":\"password123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nuevaContrasena").exists());
    }

    @Test
    @DisplayName("VALIDACIÓN: cambiar contraseña con cuerpo vacío reporta los dos campos")
    void cambiarContrasenaConCuerpoVacioReportaAmbosCampos() throws Exception {
        Paciente paciente = crearPaciente();

        mockMvc.perform(patch("/api/usuarios/cambiar-contrasena")
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasenaActual").exists())
                .andExpect(jsonPath("$.errores.nuevaContrasena").exists());
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO: cambiar contraseña con la actual incorrecta se rechaza")
    void cambiarContrasenaConActualIncorrectaSeRechaza() throws Exception {
        Paciente paciente = crearPaciente();

        mockMvc.perform(patch("/api/usuarios/cambiar-contrasena")
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasenaActual\":\"OtraCosa123!\",\"nuevaContrasena\":\"Segura123!\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("CONTRATO: cambiar contraseña con datos válidos da 204 y la nueva queda guardada")
    void cambiarContrasenaValidaDa204YSeGuarda() throws Exception {
        Paciente paciente = crearPaciente();

        mockMvc.perform(patch("/api/usuarios/cambiar-contrasena")
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasenaActual\":\"password123\",\"nuevaContrasena\":\"Segura123!\"}"))
                .andExpect(status().isNoContent());

        // Si la nueva quedó guardada, ahora funciona como contraseña actual
        mockMvc.perform(patch("/api/usuarios/cambiar-contrasena")
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasenaActual\":\"Segura123!\",\"nuevaContrasena\":\"OtraSegura456#\"}"))
                .andExpect(status().isNoContent());
    }

    // ---------- Crear fisioterapeuta y crear administrador (solo ADMIN) ----------

    private String jsonFisio(String contrasena) {
        String username = usernameCorto();
        return """
                {"nombreUsuario":"%s","contrasena":"%s","nombreCompleto":"Fisio Prueba","telefono":"%s","correo":"%s@prueba.com","especialidad":"Ortopedia"}
                """.formatted(username, contrasena, telefonoUnico(), username);
    }

    private String jsonAdmin(String contrasena) {
        return """
                {"nombreUsuario":"%s","contrasena":"%s","nombreAdmin":"Admin Prueba"}
                """.formatted(usernameCorto(), contrasena);
    }

    private Admin crearAdminAutenticable() {
        return authService.registrarAdmin("admin." + sufijoUnico(), "password123", "Admin Test");
    }

    @ParameterizedTest(name = "fisioterapeuta con contraseña débil rechazada: {0}")
    @ValueSource(strings = {"password123", "PASSWORD123!", "Password!!!", "Password123", "Pa1!"})
    @DisplayName("VALIDACIÓN: crear fisioterapeuta rechaza contraseñas que incumplen la regla con 400")
    void crearFisioRechazaContrasenaDebil(String contrasena) throws Exception {
        Admin admin = crearAdminAutenticable();

        mockMvc.perform(post("/api/fisioterapeutas")
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFisio(contrasena)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasena").exists());
    }

    @Test
    @DisplayName("CONTRATO: crear fisioterapeuta acepta una contraseña que cumple la regla")
    void crearFisioAceptaContrasenaFuerte() throws Exception {
        Admin admin = crearAdminAutenticable();

        mockMvc.perform(post("/api/fisioterapeutas")
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFisio("Segura123!")))
                .andExpect(status().is2xxSuccessful());
    }

    @ParameterizedTest(name = "admin con contraseña débil rechazada: {0}")
    @ValueSource(strings = {"password123", "PASSWORD123!", "Password!!!", "Password123", "Pa1!"})
    @DisplayName("VALIDACIÓN: crear administrador rechaza contraseñas que incumplen la regla con 400")
    void crearAdminRechazaContrasenaDebil(String contrasena) throws Exception {
        Admin admin = crearAdminAutenticable();

        mockMvc.perform(post("/api/admin")
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonAdmin(contrasena)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasena").exists());
    }

    @Test
    @DisplayName("CONTRATO: crear administrador acepta una contraseña que cumple la regla")
    void crearAdminAceptaContrasenaFuerte() throws Exception {
        Admin admin = crearAdminAutenticable();

        mockMvc.perform(post("/api/admin")
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonAdmin("Segura123!")))
                .andExpect(status().is2xxSuccessful());
    }
}