package com.physiocare.physiocare;

import com.physiocare.physiocare.dto.paciente.PacienteCreadoResponse;
import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import com.physiocare.physiocare.dto.paciente.PacienteResponse;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Rol;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.repository.PacienteRepository;
import com.physiocare.physiocare.repository.RolRepository;
import com.physiocare.physiocare.repository.UsuarioRepository;
import com.physiocare.physiocare.service.PacienteService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=${DB_URL}",
    "spring.datasource.username=${DB_USERNAME}",
    "spring.datasource.password=${DB_PASSWORD}"
})
@Transactional
class PacienteSmokeTest {

    @Autowired
    private Validator validator;

    @Autowired
    private PacienteService pacienteService;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    @Test
    @DisplayName("Smoke Test PacienteRequest - validaciones básicas")
    void testPacienteRequestValidation() {
        PacienteRequest invalido = PacienteRequest.builder().build();
        Set<ConstraintViolation<PacienteRequest>> violations = validator.validate(invalido);
        assertFalse(violations.isEmpty(), "Debe fallar por campos obligatorios faltantes");

        boolean tieneNombre = violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("nombreCompleto"));
        boolean tieneFecha = violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("fechaNacimiento"));

        assertTrue(tieneNombre, "Debe marcar nombreCompleto como obligatorio");
        assertTrue(tieneFecha, "Debe marcar fechaNacimiento como obligatoria");
    }

    @Test
    @DisplayName("Smoke Test Paciente - creación autogenerada")
    void testCrearPacienteAutogenerado() {
        asegurarRolPaciente();

        PacienteRequest request = PacienteRequest.builder()
                .nombreCompleto("Juan Pérez López")
                .fechaNacimiento(LocalDate.of(1995, 5, 20))
                .telefono("4421234567")
                .email("juan.perez@example.com")
                .medioContacto("WhatsApp")
                .direccion("Calle Falsa 123, Querétaro")
                .contactoEmergencia("María López")
                .build();

        PacienteCreadoResponse response = pacienteService.crearPacienteAutogenerado(request);

        assertNotNull(response);
        assertNotNull(response.getIdPaciente());
        assertEquals("Juan Pérez López", response.getNombreCompleto());
        assertEquals("4421234567", response.getTelefono());
        assertNotNull(response.getNombreUsuarioGenerado());
        assertNotNull(response.getContrasenaTemporal());
        assertFalse(response.getNombreUsuarioGenerado().isBlank());
        assertFalse(response.getContrasenaTemporal().isBlank());

        Paciente guardado = pacienteRepository.findById(response.getIdPaciente()).orElse(null);
        assertNotNull(guardado);
        assertEquals("Juan Pérez López", guardado.getNombreCompleto());
        assertNotNull(guardado.getUsuario());

        Usuario usuario = guardado.getUsuario();
        assertEquals("ACTIVO", usuario.getEstado());
        assertEquals(response.getNombreUsuarioGenerado(), usuario.getNombreUsuario());

        assertTrue(usuario.getContrasena() != null && !usuario.getContrasena().isBlank());
    }

    @Test
    @DisplayName("Smoke Test Paciente - mapeo a PacienteResponse")
    void testMapearAResponse() {
        asegurarRolPaciente();

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario("maria.gomez.pac");
        usuario.setContrasena("hashed-value");
        usuario.setEstado("ACTIVO");
        usuario.setRol(rolRepository.findByNombreRol("PACIENTE").orElseThrow());
        usuario = usuarioRepository.save(usuario);

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuario);
        paciente.setNombreCompleto("María Gómez");
        paciente.setFechaNacimiento(LocalDate.of(1998, 1, 15));
        paciente.setTelefono("4420001111");
        paciente.setEmail("maria@example.com");
        paciente.setMedioContacto("Email");
        paciente.setDireccion("Centro");
        paciente.setContactoEmergencia("Ana Gómez");
        paciente = pacienteRepository.save(paciente);

        PacienteResponse response = pacienteService.mapearAResponse(paciente);

        assertNotNull(response);
        assertEquals(paciente.getIdUsuario(), response.getIdPaciente());
        assertEquals("María Gómez", response.getNombreCompleto());
        assertEquals("ACTIVO", usuario.getEstado());
        assertTrue(response.getActivo());
    }

    @Test
    @DisplayName("Smoke Test Paciente - desactivación lógica")
    void testDesactivarPaciente() {
        asegurarRolPaciente();

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario("carlos.soto.pac");
        usuario.setContrasena("hashed-value");
        usuario.setEstado("ACTIVO");
        usuario.setRol(rolRepository.findByNombreRol("PACIENTE").orElseThrow());
        usuario = usuarioRepository.save(usuario);

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuario);
        paciente.setNombreCompleto("Carlos Soto");
        paciente.setFechaNacimiento(LocalDate.of(1992, 9, 10));
        paciente.setTelefono("4429998888");
        paciente.setEmail("carlos@example.com");
        paciente.setMedioContacto("Llamada");
        paciente.setDireccion("Zona Centro");
        paciente.setContactoEmergencia("Laura Soto");
        paciente = pacienteRepository.save(paciente);

        pacienteService.desactivarPaciente(paciente.getIdUsuario());

        Usuario actualizado = usuarioRepository.findById(usuario.getIdUsuario()).orElseThrow();
        assertEquals("INACTIVO", actualizado.getEstado());
    }

    private void asegurarRolPaciente() {
        if (rolRepository.findByNombreRol("PACIENTE").isEmpty()) {
            Rol rol = Rol.builder()
                    .nombreRol("PACIENTE")
                    .descripcion("Rol de paciente")
                    .build();
            rolRepository.save(rol);
        }
    }
}