package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.dto.tratamiento.TratamientoRequest;
import com.physiocare.physiocare.dto.tratamiento.TratamientoResponse;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.service.TratamientoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TratamientoFlowIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TratamientoService tratamientoService;

    private Admin admin;
    private Fisioterapeuta fisio;
    private Paciente paciente;
    private Paciente otroPaciente;

    @BeforeEach
    void prepararDatos() {
        String s = sufijoUnico();
        admin = authService.registrarAdmin("adm" + s, "password123", "Admin Prueba");
        fisio = authService.registrarFisioterapeuta("fis" + s, "password123", "Fisio Prueba",
                "5587654321", "fis" + s + "@test.com", "Rehabilitación");
        paciente = authService.registrarPaciente("pac" + s, "password123", "Paciente Prueba",
                LocalDate.of(1990, 5, 20), "5512345678", "pac" + s + "@test.com", "WhatsApp");
        otroPaciente = authService.registrarPaciente("otr" + s, "password123", "Otro Paciente",
                LocalDate.of(1988, 3, 10), "5511112222", "otr" + s + "@test.com", "WhatsApp");
    }

    // ---------- Ayudas ----------

    private TratamientoResponse crear(String nombre, String estado) {
        return tratamientoService.crearTratamiento(paciente.getIdUsuario(),
                TratamientoRequest.builder()
                        .nombreTratamiento(nombre)
                        .descripcion("Descripción de prueba")
                        .fechaInicio(LocalDate.of(2026, 10, 1))
                        .fechaFin(LocalDate.of(2026, 12, 1))
                        .estado(estado)
                        .build());
    }

    private String cuerpo(String nombre, String fechaInicio, String fechaFin, String estado) {
        String estadoJson = estado == null ? "" : ",\n  \"estado\": \"%s\"".formatted(estado);
        return """
                {
                  "nombreTratamiento": "%s",
                  "descripcion": "Descripción de prueba",
                  "fechaInicio": "%s",
                  "fechaFin": "%s"%s
                }
                """.formatted(nombre, fechaInicio, fechaFin, estadoJson);
    }

    // ---------- POST (B4a) ----------

    @Test
    @DisplayName("CONTRATO: POST sin estado crea el tratamiento ACTIVO y responde un DTO de 7 campos")
    void crearSinEstadoQuedaActivo() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{id}", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Rehabilitación de rodilla", "2026-10-01", "2026-12-01", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.*", hasSize(7)))
                .andExpect(jsonPath("$.idPaciente", is(paciente.getIdUsuario().intValue())))
                .andExpect(jsonPath("$.nombreTratamiento", is("Rehabilitación de rodilla")))
                .andExpect(jsonPath("$.estado", is("ACTIVO")));
    }

    @Test
    @DisplayName("CONTRATO: POST con estado explícito lo respeta")
    void crearConEstadoExplicito() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{id}", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(fisio)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-10-01", "2026-12-01", "SUSPENDIDO")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado", is("SUSPENDIDO")));
    }

    @Test
    @DisplayName("VALIDACIÓN: POST con estado inválido responde 400 con errores.estado")
    void crearConEstadoInvalido() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{id}", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-10-01", "2026-12-01", "CANCELADO")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.estado").exists());
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO: POST con fecha fin anterior al inicio responde 422")
    void crearConFechasInvertidas() throws Exception {
        mockMvc.perform(post("/api/tratamientos/paciente/{id}", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-12-01", "2026-10-01", null)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ---------- PUT (B4b) ----------

    @Test
    @DisplayName("CONTRATO: PUT actualiza los campos y el estado, y responde el DTO de 7 campos")
    void actualizarTratamiento() throws Exception {
        TratamientoResponse creado = crear("Rehabilitación de rodilla", null);

        mockMvc.perform(put("/api/tratamientos/{id}", creado.getIdTratamiento())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Rehabilitación de hombro", "2026-11-01", "2026-12-15", "FINALIZADO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.*", hasSize(7)))
                .andExpect(jsonPath("$.idTratamiento", is(creado.getIdTratamiento().intValue())))
                .andExpect(jsonPath("$.nombreTratamiento", is("Rehabilitación de hombro")))
                .andExpect(jsonPath("$.fechaInicio", is("2026-11-01")))
                .andExpect(jsonPath("$.fechaFin", is("2026-12-15")))
                .andExpect(jsonPath("$.estado", is("FINALIZADO")));
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO: PUT sin estado conserva el estado actual")
    void actualizarSinEstadoConservaEstado() throws Exception {
        TratamientoResponse creado = crear("Terapia manual", "SUSPENDIDO");

        mockMvc.perform(put("/api/tratamientos/{id}", creado.getIdTratamiento())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual ajustada", "2026-10-01", "2026-12-01", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreTratamiento", is("Terapia manual ajustada")))
                .andExpect(jsonPath("$.estado", is("SUSPENDIDO")));
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO: PUT con fecha fin anterior al inicio responde 422")
    void actualizarConFechasInvertidas() throws Exception {
        TratamientoResponse creado = crear("Terapia manual", null);

        mockMvc.perform(put("/api/tratamientos/{id}", creado.getIdTratamiento())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-12-01", "2026-10-01", null)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("VALIDACIÓN: PUT con estado inválido responde 400 con errores.estado")
    void actualizarConEstadoInvalido() throws Exception {
        TratamientoResponse creado = crear("Terapia manual", null);

        mockMvc.perform(put("/api/tratamientos/{id}", creado.getIdTratamiento())
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-10-01", "2026-12-01", "CANCELADO")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.estado").exists());
    }

    @Test
    @DisplayName("CONTRATO: PUT sobre un tratamiento que no existe responde 404")
    void actualizarInexistente() throws Exception {
        mockMvc.perform(put("/api/tratamientos/{id}", 999999999L)
                        .with(authentication(autenticarComo(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-10-01", "2026-12-01", null)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RBAC: un fisioterapeuta puede editar un tratamiento")
    void fisioPuedeActualizar() throws Exception {
        TratamientoResponse creado = crear("Terapia manual", null);

        mockMvc.perform(put("/api/tratamientos/{id}", creado.getIdTratamiento())
                        .with(authentication(autenticarComo(fisio)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-10-01", "2026-12-01", "FINALIZADO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("FINALIZADO")));
    }

    @Test
    @DisplayName("RBAC: un paciente no puede editar un tratamiento (403)")
    void pacienteNoPuedeActualizar() throws Exception {
        TratamientoResponse creado = crear("Terapia manual", null);

        mockMvc.perform(put("/api/tratamientos/{id}", creado.getIdTratamiento())
                        .with(authentication(autenticarComo(paciente)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Terapia manual", "2026-10-01", "2026-12-01", "FINALIZADO")))
                .andExpect(status().isForbidden());
    }

    // ---------- GET (ahora devuelven DTO) ----------

    @Test
    @DisplayName("CONTRATO: el paciente dueño lista sus tratamientos como DTO de 7 campos")
    void pacienteVeSusTratamientos() throws Exception {
        crear("Rehabilitación de rodilla", null);

        mockMvc.perform(get("/api/tratamientos/paciente/{id}", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(paciente))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].*", hasSize(7)))
                .andExpect(jsonPath("$[0].idPaciente", is(paciente.getIdUsuario().intValue())));
    }

    @Test
    @DisplayName("RBAC: un paciente no puede ver los tratamientos de otro paciente (403)")
    void pacienteNoVeTratamientosAjenos() throws Exception {
        crear("Rehabilitación de rodilla", null);

        mockMvc.perform(get("/api/tratamientos/paciente/{id}", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(otroPaciente))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REGLA DE NEGOCIO: la lista de activos no incluye los FINALIZADOS")
    void activosNoIncluyeFinalizados() throws Exception {
        crear("Tratamiento activo", "ACTIVO");
        crear("Tratamiento terminado", "FINALIZADO");

        mockMvc.perform(get("/api/tratamientos/paciente/{id}/activos", paciente.getIdUsuario())
                        .with(authentication(autenticarComo(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombreTratamiento", is("Tratamiento activo")));
    }
}