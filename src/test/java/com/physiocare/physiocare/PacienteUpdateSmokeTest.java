package com.physiocare.physiocare;

import com.jayway.jsonpath.JsonPath;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * B1: PUT /api/pacientes/{id}. Mismo estilo que PacienteCrudSmokeTest, pero sin
 * credenciales de base de datos en el código: usa las variables de entorno de la app.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PacienteUpdateSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    private Authentication comoAdmin;
    private Authentication comoFisio;

    @BeforeEach
    void seedUsuarios() {
        long sufijo = System.nanoTime();

        Admin admin = authService.registrarAdmin(
                "admin.b1." + sufijo, "password123", "Admin B1 Test");
        UsuarioPrincipal pAdmin = new UsuarioPrincipal(admin.getUsuario());
        comoAdmin = new UsernamePasswordAuthenticationToken(pAdmin, null, pAdmin.getAuthorities());

        Fisioterapeuta fisio = authService.registrarFisioterapeuta(
                "fisio.b1." + sufijo, "password123", "Fisio B1 Test",
                "4270000000", "fisio.b1@correo.com", "Ortopedia");
        UsuarioPrincipal pFisio = new UsuarioPrincipal(fisio.getUsuario());
        comoFisio = new UsernamePasswordAuthenticationToken(pFisio, null, pFisio.getAuthorities());
    }

    // ------------------------------------------------------------------
    // Casos felices
    // ------------------------------------------------------------------

    @Test
    @DisplayName("B1 - ADMIN edita un paciente y los cambios quedan guardados")
    void editarPaciente() throws Exception {
        Integer id = crearPaciente("Marta Ruiz", telefonoUnico());
        String nuevoTelefono = telefonoUnico();

        actualizar(id, cuerpo("Marta Ruiz Lopez", "1991-06-15", nuevoTelefono), comoAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPaciente").value(id))
                .andExpect(jsonPath("$.nombreCompleto").value("Marta Ruiz Lopez"))
                .andExpect(jsonPath("$.fechaNacimiento").value("1991-06-15"))
                .andExpect(jsonPath("$.telefono").value(nuevoTelefono))
                .andExpect(jsonPath("$.activo").value(true));

        mockMvc.perform(get("/api/pacientes/" + id).with(authentication(comoAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreCompleto").value("Marta Ruiz Lopez"))
                .andExpect(jsonPath("$.telefono").value(nuevoTelefono));
    }

    @Test
    @DisplayName("B1 - conservar su propio teléfono al editar NO da 422")
    void mismoTelefonoPropioEsValido() throws Exception {
        String telefono = telefonoUnico();
        Integer id = crearPaciente("Pedro Gomez", telefono);

        actualizar(id, cuerpo("Pedro Gomez Perez", "1985-01-10", telefono), comoAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefono").value(telefono));
    }

    // ------------------------------------------------------------------
    // Errores
    // ------------------------------------------------------------------

    @Test
    @DisplayName("B1 - paciente inexistente responde 404")
    void pacienteInexistente() throws Exception {
        actualizar(999999999, cuerpo("Nadie Existe", "1990-01-01", telefonoUnico()), comoAdmin)
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("B1 - nombre con números responde 400 con el campo señalado")
    void nombreInvalido() throws Exception {
        Integer id = crearPaciente("Ana Torres", telefonoUnico());

        actualizar(id, cuerpo("Ana Torres 123", "1990-01-01", telefonoUnico()), comoAdmin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombreCompleto").exists());
    }

    @Test
    @DisplayName("B1 - teléfono que no tiene 10 dígitos responde 400")
    void telefonoInvalido() throws Exception {
        Integer id = crearPaciente("Luis Mora", telefonoUnico());

        actualizar(id, cuerpo("Luis Mora", "1990-01-01", "12345"), comoAdmin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.telefono").exists());
    }

    @Test
    @DisplayName("B1 - fecha de nacimiento futura responde 400")
    void fechaFutura() throws Exception {
        Integer id = crearPaciente("Rosa Vega", telefonoUnico());
        String manana = LocalDate.now().plusDays(1).toString();

        actualizar(id, cuerpo("Rosa Vega", manana, telefonoUnico()), comoAdmin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.fechaNacimiento").exists());
    }

    @Test
    @DisplayName("B1 - teléfono que ya usa otro paciente responde 422")
    void telefonoDuplicado() throws Exception {
        String telefonoDelPrimero = telefonoUnico();
        crearPaciente("Primero Paciente", telefonoDelPrimero);
        Integer idSegundo = crearPaciente("Segundo Paciente", telefonoUnico());

        actualizar(idSegundo, cuerpo("Segundo Paciente", "1990-01-01", telefonoDelPrimero), comoAdmin)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    // ------------------------------------------------------------------
    // Permisos
    // ------------------------------------------------------------------

    @Test
    @DisplayName("B1 - un FISIOTERAPEUTA no puede editar pacientes (403)")
    void fisioNoPuedeEditar() throws Exception {
        Integer id = crearPaciente("Carla Nunez", telefonoUnico());

        actualizar(id, cuerpo("Carla Nunez", "1990-01-01", telefonoUnico()), comoFisio)
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("B1 - sin token responde 401")
    void sinToken() throws Exception {
        mockMvc.perform(put("/api/pacientes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Sin Token", "1990-01-01", telefonoUnico())))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Integer crearPaciente(String nombre, String telefono) throws Exception {
        String respuesta = mockMvc.perform(post("/api/pacientes")
                        .with(authentication(comoAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(nombre, "1990-05-20", telefono)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(respuesta, "$.idPaciente");
    }

    private ResultActions actualizar(Integer id, String body, Authentication auth) throws Exception {
        return mockMvc.perform(put("/api/pacientes/" + id)
                .with(authentication(auth))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String cuerpo(String nombre, String fechaNacimiento, String telefono) {
        return """
            {
              "nombreCompleto": "%s",
              "fechaNacimiento": "%s",
              "telefono": "%s",
              "email": "paciente@correo.com",
              "medioContacto": "WhatsApp"
            }
            """.formatted(nombre, fechaNacimiento, telefono);
    }

    private String telefonoUnico() {
        return String.format("%010d", System.nanoTime() % 10_000_000_000L);
    }
}