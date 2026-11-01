package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Paciente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * B10: medioContacto solo admite LLAMADA, WHATSAPP, MENSAJE o EMAIL
 * (opcional: vacío o ausente también es válido).
 */
@DisplayName("B10 - medioContacto con valores canónicos")
class MedioContactoIntegrationTest extends BaseIntegrationTest {

    private Authentication comoAdmin;

    @BeforeEach
    void seedAdmin() {
        Admin admin = authService.registrarAdmin(
                "admin." + sufijoUnico(), "password123", "Admin Test");
        comoAdmin = autenticarComo(admin);
    }

    @Test
    @DisplayName("VALIDACIÓN - el POST acepta cada uno de los 4 valores canónicos")
    void postAceptaValoresCanonicos() throws Exception {
        for (String valor : List.of("LLAMADA", "WHATSAPP", "MENSAJE", "EMAIL")) {
            mockMvc.perform(post("/api/pacientes")
                            .with(authentication(comoAdmin))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyAlta("\"medioContacto\": \"" + valor + "\",")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.medioContacto").value(valor));
        }
    }

    @Test
    @DisplayName("VALIDACIÓN - el medioContacto es opcional (sin el campo, el POST responde 201)")
    void postSinMedioContacto() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyAlta("")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("VALIDACIÓN - un texto libre como 'Llamada telefónica' se rechaza (400 con errores.medioContacto)")
    void postRechazaTextoLibre() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyAlta("\"medioContacto\": \"Llamada telefónica\",")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.medioContacto").exists());
    }

    @Test
    @DisplayName("VALIDACIÓN - el valor distingue mayúsculas: 'WhatsApp' se rechaza en el PUT (400)")
    void putRechazaValorNoCanonico() throws Exception {
        Long id = crearPaciente();

        mockMvc.perform(put("/api/pacientes/{id}", id)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyEdicion("WhatsApp")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.medioContacto").exists());
    }

    @Test
    @DisplayName("EXPERIENCIA - el PUT guarda un valor canónico y lo devuelve")
    void putAceptaValorCanonico() throws Exception {
        Long id = crearPaciente();

        mockMvc.perform(put("/api/pacientes/{id}", id)
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyEdicion("LLAMADA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medioContacto").value("LLAMADA"));
    }

    @Test
    @DisplayName("VALIDACIÓN - el registro público también rechaza un medioContacto inválido (400)")
    void registroRechazaValorNoCanonico() throws Exception {
        String body = """
            {
              "nombreUsuario": "mc%d",
              "contrasena": "password123",
              "nombreCompleto": "Paciente Registro",
              "email": "registro@correo.com",
              "fechaNacimiento": "1990-01-01",
              "medioContacto": "Llamada telefónica"
            }
            """.formatted(System.nanoTime() % 100000);

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.medioContacto").exists());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Long crearPaciente() {
        Paciente paciente = authService.registrarPaciente(
                "paciente." + sufijoUnico(), "password123", "Paciente Prueba",
                LocalDate.of(1990, 1, 1), "4276666661", "prueba@correo.com", "EMAIL");
        return paciente.getIdUsuario();
    }

    /** El fragmento va antes de fechaNacimiento para poder omitirlo (cadena vacía). */
    private String bodyAlta(String fragmentoMedioContacto) {
        return """
            {
              "nombreCompleto": "Paciente Prueba",
              %s
              "fechaNacimiento": "1990-05-20"
            }
            """.formatted(fragmentoMedioContacto);
    }

    private String bodyEdicion(String medioContacto) {
        return """
            {
              "nombreCompleto": "Paciente Prueba",
              "fechaNacimiento": "1990-05-20",
              "medioContacto": "%s"
            }
            """.formatted(medioContacto);
    }
}