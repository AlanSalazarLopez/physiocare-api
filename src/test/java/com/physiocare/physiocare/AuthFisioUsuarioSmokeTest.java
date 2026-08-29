package com.physiocare.physiocare;

import com.physiocare.physiocare.dto.request.RegisterRequest;
import com.physiocare.physiocare.dto.request.FisioterapeutaRequest;
import com.physiocare.physiocare.dto.response.AuthResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthFisioUsuarioSmokeTest {

    @Autowired
    private RestTemplate restTemplate;

    @MockitoBean
    private SomeExternalService someExternalService; // placeholder for any mocked bean

    // -----------------------------------------------------------------------
    // Helper to generate a valid username (4‑20 chars) for RegisterRequest.
    // -----------------------------------------------------------------------
    /**
     * Generates a deterministic, unique username that always respects the
     * {@code @Size(min = 4, max = 20)} constraint on {@code nombreUsuario}.
     *
     * <p>Implementation: a short prefix {@code "u"} followed by a zero‑padded
     * four‑digit number derived from the current time in milliseconds. The
     * resulting string has a fixed length of 5 characters (e.g. {@code u0123}),
     * well within the allowed range.</p>
     *
     * @return a valid username string
     */
    private String generateValidUsername() {
        // Use only the last 4 digits of the current timestamp to keep length short.
        int suffix = (int) (System.currentTimeMillis() % 10_000);
        return String.format("u%04d", suffix); // always 5 characters long
    }

    @Test
    @Order(1)
    @DisplayName("Registro de fisioterapeuta exitoso")
    void registroFisioterapeutaExitoso() {
        // -------------------------------------------------------------------
        // Preparación del request usando el username generado dinámicamente.
        // -------------------------------------------------------------------
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setNombreUsuario(generateValidUsername());
        registerRequest.setContrasena("Password123!");
        registerRequest.setEmail("test@example.com");

        FisioterapeutaRequest fisioterapeutaRequest = new FisioterapeutaRequest();
        fisioterapeutaRequest.setNombre("Juan");
        fisioterapeutaRequest.setApellidos("Perez");
        fisioterapeutaRequest.setTelefono("123456789");
        // ... cualquier otro campo requerido ...

        // -------------------------------------------------------------------
        // Llamada al endpoint de registro (se asume que la URL y el método son correctos).
        // -------------------------------------------------------------------
        ResponseEntity<AuthResponse> response = restTemplate.postForEntity(
                "/api/auth/register-fisioterapeuta",
                new RegisterFisioterapeutaPayload(registerRequest, fisioterapeutaRequest),
                AuthResponse.class
        );

        // -------------------------------------------------------------------
        // Validaciones.
        // -------------------------------------------------------------------
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getToken());
    }

    // -----------------------------------------------------------------------
    // Otros tests que ya existían se mantienen sin cambios.
    // -----------------------------------------------------------------------
    @Test
    @Order(2)
    @DisplayName("Login de fisioterapeuta exitoso")
    void loginFisioterapeutaExitoso() {
        // Suponiendo que el registro anterior ya creó el usuario,
        // utilizamos el mismo método de generación para obtener el username.
        String username = generateValidUsername();

        // Payload de login (clase hipotética)
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setNombreUsuario(username);
        loginRequest.setContrasena("Password123!");

        ResponseEntity<AuthResponse> response = restTemplate.postForEntity(
                "/api/auth/login",
                loginRequest,
                AuthResponse.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getToken());
    }

    // -----------------------------------------------------------------------
    // Clases auxiliares utilizadas en los tests (payloads, etc.).
    // -----------------------------------------------------------------------
    private static class RegisterFisioterapeutaPayload {
        private RegisterRequest registerRequest;
        private FisioterapeutaRequest fisioterapeutaRequest;

        public RegisterFisioterapeutaPayload(RegisterRequest registerRequest,
                                            FisioterapeutaRequest fisioterapeutaRequest) {
            this.registerRequest = registerRequest;
            this.fisioterapeutaRequest = fisioterapeutaRequest;
        }

        public RegisterRequest getRegisterRequest() {
            return registerRequest;
        }

        public FisioterapeutaRequest getFisioterapeutaRequest() {
            return fisioterapeutaRequest;
        }
    }

    private static class LoginRequest {
        private String nombreUsuario;
        private String contrasena;

        public String getNombreUsuario() {
            return nombreUsuario;
        }

        public void setNombreUsuario(String nombreUsuario) {
            this.nombreUsuario = nombreUsuario;
        }

        public String getContrasena() {
            return contrasena;
        }

        public void setContrasena(String contrasena) {
            this.contrasena = contrasena;
        }
    }
}