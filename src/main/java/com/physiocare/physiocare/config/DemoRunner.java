// src/main/java/com/physiocare/physiocare/config/DemoRunner.java
package com.physiocare.physiocare.config;

import com.physiocare.physiocare.dto.auth.AuthResponse;
import com.physiocare.physiocare.dto.auth.LoginRequest;
import com.physiocare.physiocare.dto.auth.RegisterRequest;
import com.physiocare.physiocare.dto.cita.CitaRequest;
import com.physiocare.physiocare.dto.cita.PagoAsistenciaUpdateRequest;
import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

@Component
@Profile("demo")
public class DemoRunner implements CommandLineRunner {

    private RestClient restClient;
    private String jwtToken;
    private String rolActual;

    private final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void run(String... args) {
        restClient = RestClient.builder()
                .baseUrl("http://localhost:8080")
                .build();

        System.out.println("========================================================");
        System.out.println(" PHYSIOCARE - MODO CONSOLA (HTTP real + JWT)");
        System.out.println(" El admin inicial ya se crea solo al arrancar (ver log).");
        System.out.println("========================================================");

        boolean salir = false;
        while (!salir) {
            mostrarMenu();
            String opcion = leerTexto("Elige una opcion: ");

            try {
                switch (opcion) {
                    case "1" -> registrarPaciente();
                    case "2" -> iniciarSesion();
                    case "3" -> crearFisioterapeuta();
                    case "4" -> crearPacienteComoAdmin();
                    case "5" -> agendarCita();
                    case "6" -> reprogramarCita();
                    case "7" -> cancelarCita();
                    case "8" -> confirmarCita();
                    case "9" -> registrarAsistenciaYPago();
                    case "10" -> crearTratamiento();
                    case "11" -> listarCitasDePaciente();
                    case "12" -> listarTratamientosActivos();
                    case "13" -> listarPacientes();
                    case "99" -> salir = true;
                    default -> System.out.println(">> Opcion invalida.");
                }
            } catch (RestClientResponseException e) {
                System.out.println(">> ERROR HTTP " + e.getStatusCode() + " -> " + e.getResponseBodyAsString());
            } catch (Exception e) {
                System.out.println(">> ERROR -> " + e.getMessage());
            }
        }

        System.out.println("Programa finalizado.");
    }

    private void mostrarMenu() {
        System.out.println();
        System.out.println("--------------------------------------------------------");
        System.out.println("Sesion actual: " + (jwtToken == null ? "SIN LOGIN" : "logueado como " + rolActual));
        System.out.println("--------------------------------------------------------");
        System.out.println("1.  Registrar paciente (HTTP publico)");
        System.out.println("2.  Iniciar sesion (HTTP)");
        System.out.println("3.  Crear fisioterapeuta (requiere login ADMIN)");
        System.out.println("4.  Crear paciente como admin (requiere login ADMIN)");
        System.out.println("5.  Agendar cita");
        System.out.println("6.  Reprogramar cita");
        System.out.println("7.  Cancelar cita");
        System.out.println("8.  Confirmar cita");
        System.out.println("9.  Registrar asistencia + pago de una cita");
        System.out.println("10. Crear tratamiento");
        System.out.println("11. Listar citas de un paciente");
        System.out.println("12. Listar tratamientos activos de un paciente");
        System.out.println("13. Listar todos los pacientes (requiere login ADMIN)");
        System.out.println("99. Salir");
    }

    // ---------- 1-2. Auth via HTTP real ----------

    private void registrarPaciente() {
        System.out.println("--- Registrar paciente (POST /api/auth/registro) ---");
        RegisterRequest body = new RegisterRequest();
        body.setNombreUsuario(leerTexto("Usuario (4-20 caracteres): "));
        body.setContrasena(leerTexto("Contrasena (min 8 caracteres): "));
        body.setNombreCompleto(leerTexto("Nombre completo: "));
        body.setEmail(leerTexto("Email: "));
        body.setFechaNacimiento(leerFecha("Fecha de nacimiento (yyyy-MM-dd): "));
        body.setTelefono(leerTexto("Telefono: "));
        body.setMedioContacto(leerTexto("Medio de contacto: "));

        AuthResponse response = restClient.post()
                .uri("/api/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(AuthResponse.class);

        System.out.println(">> Registrado. id: " + response.getIdUsuario() + " | rol: " + response.getRol());
        aplicarSesion(response);
    }

    private void iniciarSesion() {
        System.out.println("--- Iniciar sesion (POST /api/auth/login) ---");
        LoginRequest body = new LoginRequest();
        body.setNombreUsuario(leerTexto("Usuario: "));
        body.setContrasena(leerTexto("Contrasena: "));

        AuthResponse response = restClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(AuthResponse.class);

        System.out.println(">> Login OK. id: " + response.getIdUsuario() + " | rol: " + response.getRol());
        aplicarSesion(response);
    }

    private void aplicarSesion(AuthResponse response) {
        this.jwtToken = response.getToken();
        this.rolActual = response.getRol();
    }

    // ---------- 3. Crear fisioterapeuta ----------

    private void crearFisioterapeuta() {
        System.out.println("--- Crear fisioterapeuta (POST /api/fisioterapeutas) ---");

        Map<String, String> body = Map.of(
                "nombreUsuario", leerTexto("Usuario para el fisio: "),
                "contrasena", leerTexto("Contrasena: "),
                "nombreCompleto", leerTexto("Nombre completo: "),
                "telefono", leerTexto("Telefono: "),
                "correo", leerTexto("Correo: "),
                "especialidad", leerTexto("Especialidad: ")
        );

        Map<?, ?> response = restClient.post()
                .uri("/api/fisioterapeutas")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Fisioterapeuta creado -> " + response);
    }

    // ---------- 4. Crear paciente como admin ----------

    private void crearPacienteComoAdmin() {
        System.out.println("--- Crear paciente como admin (POST /api/pacientes) ---");
        PacienteRequest body = new PacienteRequest();
        body.setNombreCompleto(leerTexto("Nombre completo: "));
        body.setFechaNacimiento(leerFecha("Fecha de nacimiento (yyyy-MM-dd): "));
        body.setTelefono(leerTexto("Telefono (10 digitos o vacio): "));
        body.setEmail(leerTexto("Email: "));
        body.setMedioContacto(leerTexto("Medio de contacto: "));

        Map<?, ?> response = restClient.post()
                .uri("/api/pacientes")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Paciente creado -> usuario: " + response.get("nombreUsuarioGenerado")
                + " | contrasena temporal: " + response.get("contrasenaTemporal"));
    }

    // ---------- 5-9. Citas ----------

    private void agendarCita() {
        System.out.println("--- Agendar cita (POST /api/citas/agendar) ---");
        CitaRequest body = new CitaRequest();
        body.setIdPaciente(leerLong("id del paciente: "));
        body.setIdFisioterapeuta(leerLong("id del fisioterapeuta: "));
        body.setFecha(leerFecha("Fecha (yyyy-MM-dd): "));
        body.setHoraInicio(leerHora("Hora inicio (HH:mm): "));
        body.setHoraFin(leerHora("Hora fin (HH:mm): "));
        body.setMotivo(leerTexto("Motivo: "));

        Map<?, ?> response = restClient.post()
                .uri("/api/citas/agendar")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Cita creada -> id: " + response.get("idCita") + " | estado: " + response.get("estado"));
    }

    private void reprogramarCita() {
        System.out.println("--- Reprogramar cita (PUT /api/citas/{id}/reprogramar) ---");
        Long idCita = leerLong("id de la cita: ");

        CitaRequest body = new CitaRequest();
        body.setIdPaciente(leerLong("id del paciente (igual al original): "));
        body.setIdFisioterapeuta(leerLong("id del fisioterapeuta (igual al original): "));
        body.setFecha(leerFecha("Nueva fecha (yyyy-MM-dd): "));
        body.setHoraInicio(leerHora("Nueva hora inicio (HH:mm): "));
        body.setHoraFin(leerHora("Nueva hora fin (HH:mm): "));
        body.setMotivo(leerTexto("Motivo: "));

        Map<?, ?> response = restClient.put()
                .uri("/api/citas/{id}/reprogramar", idCita)
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Cita reprogramada -> nueva hora: " + response.get("horaInicio"));
    }

    private void cancelarCita() {
        System.out.println("--- Cancelar cita (PATCH /api/citas/{id}/cancelar) ---");
        Long idCita = leerLong("id de la cita: ");

        Map<?, ?> response = restClient.patch()
                .uri("/api/citas/{id}/cancelar", idCita)
                .header("Authorization", "Bearer " + jwtToken)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Cita cancelada -> estado: " + response.get("estado"));
    }

    private void confirmarCita() {
        System.out.println("--- Confirmar cita (PATCH /api/citas/{id}/confirmar) ---");
        Long idCita = leerLong("id de la cita: ");

        Map<?, ?> response = restClient.patch()
                .uri("/api/citas/{id}/confirmar", idCita)
                .header("Authorization", "Bearer " + jwtToken)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Cita confirmada -> estado: " + response.get("estado"));
    }

    private void registrarAsistenciaYPago() {
        System.out.println("--- Registrar asistencia + pago (comparten DTO, ambos campos son obligatorios) ---");
        Long idCita = leerLong("id de la cita: ");

        PagoAsistenciaUpdateRequest body = new PagoAsistenciaUpdateRequest();
        body.setEstadoAsistencia(leerTexto("Estado de asistencia (ASISTIO/NO_ASISTIO): "));
        body.setMonto(new BigDecimal(leerTexto("Monto (positivo): ")));
        body.setMetodoPago(leerTexto("Metodo de pago (EFECTIVO/TARJETA/TRANSFERENCIA): "));
        body.setReferenciaPago(leerTexto("Referencia (opcional, enter para omitir): "));

        String endpoint = leerTexto("Endpoint (1=asistencia, 2=pago): ").equals("1") ? "asistencia" : "pago";

        Map<?, ?> response = restClient.patch()
                .uri("/api/citas/{id}/" + endpoint, idCita)
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Actualizado -> " + response);
    }

    // ---------- 10. Tratamiento ----------
    // OJO: paquete exacto de TratamientoRequest no confirmado en esta sesion.

    private void crearTratamiento() {
        System.out.println("--- Crear tratamiento (POST /api/tratamientos/paciente/{id}) ---");
        Long idPaciente = leerLong("id del paciente: ");

        Map<String, String> body = new java.util.HashMap<>();
        body.put("nombreTratamiento", leerTexto("Nombre del tratamiento: "));
        body.put("descripcion", leerTexto("Descripcion: "));
        body.put("fechaInicio", leerTexto("Fecha inicio (yyyy-MM-dd): "));
        String fechaFin = leerTexto("Fecha fin (yyyy-MM-dd, enter para omitir): ");
        if (!fechaFin.isBlank()) body.put("fechaFin", fechaFin);

        Map<?, ?> response = restClient.post()
                .uri("/api/tratamientos/paciente/{id}", idPaciente)
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<?, ?>>() {});

        System.out.println(">> Tratamiento creado -> " + response.get("nombreTratamiento")
                + " | estado: " + response.get("estado"));
    }

    // ---------- 11-13. Listados ----------

    private void listarCitasDePaciente() {
        System.out.println("--- Listar citas de un paciente (GET /api/citas/paciente/{id}) ---");
        Long idPaciente = leerLong("id del paciente: ");

        List<Map<String, Object>> citas = restClient.get()
                .uri("/api/citas/paciente/{id}", idPaciente)
                .header("Authorization", "Bearer " + jwtToken)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        if (citas.isEmpty()) {
            System.out.println(">> Sin citas.");
        } else {
            citas.forEach(c -> System.out.println("  - id: " + c.get("idCita")
                    + " | fecha: " + c.get("fecha") + " | estado: " + c.get("estado")));
        }
    }

    private void listarTratamientosActivos() {
        System.out.println("--- Tratamientos activos de un paciente (GET .../activos) ---");
        Long idPaciente = leerLong("id del paciente: ");

        List<Map<String, Object>> activos = restClient.get()
                .uri("/api/tratamientos/paciente/{id}/activos", idPaciente)
                .header("Authorization", "Bearer " + jwtToken)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        if (activos.isEmpty()) {
            System.out.println(">> Sin tratamientos activos.");
        } else {
            activos.forEach(t -> System.out.println("  - " + t.get("nombreTratamiento")));
        }
    }

    private void listarPacientes() {
        System.out.println("--- Listar pacientes (GET /api/pacientes) ---");

        List<Map<String, Object>> pacientes = restClient.get()
                .uri("/api/pacientes")
                .header("Authorization", "Bearer " + jwtToken)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        pacientes.forEach(p -> System.out.println("  - " + p.get("nombreCompleto")));
    }

    // ---------- Helpers ----------

    private String leerTexto(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private Long leerLong(String prompt) {
        System.out.print(prompt);
        return Long.parseLong(scanner.nextLine().trim());
    }

    private LocalDate leerFecha(String prompt) {
        System.out.print(prompt);
        return LocalDate.parse(scanner.nextLine().trim(), FECHA_FMT);
    }

    private LocalTime leerHora(String prompt) {
        System.out.print(prompt);
        return LocalTime.parse(scanner.nextLine().trim(), HORA_FMT);
    }
}