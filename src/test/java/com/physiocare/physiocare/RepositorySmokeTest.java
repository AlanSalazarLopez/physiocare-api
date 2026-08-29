package com.physiocare.physiocare;

import com.physiocare.physiocare.model.Cita;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Rol;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.repository.CitaRepository;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import com.physiocare.physiocare.repository.RolRepository;
import com.physiocare.physiocare.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=${DB_URL}",
    "spring.datasource.username=${DB_USERNAME}",
    "spring.datasource.password=${DB_PASSWORD}"
})
@Transactional

class RepositorySmokeTest {

    @Autowired
    private RolRepository rolRepo;

    @Autowired
    private UsuarioRepository usuarioRepo;

    @Autowired
    private FisioterapeutaRepository fisioRepo;

    @Autowired
    private PacienteRepository pacienteRepo;

    @Autowired
    private CitaRepository citaRepo;

    @Test
    @DisplayName("Smoke Test - Repositorios Fase 2")
    void smokeTestRepositorios() {

        // ============================================================
        // 1. Crear datos de prueba
        // ============================================================

        Rol rolFisio = rolRepo.save(Rol.builder()
                .nombreRol("FISIOTERAPEUTA_TEST")
                .descripcion("Rol de prueba")
                .build());

        Rol rolPaciente = rolRepo.save(Rol.builder()
                .nombreRol("PACIENTE_TEST")
                .descripcion("Rol de prueba")
                .build());

        Usuario usuarioFisio = usuarioRepo.save(Usuario.builder()
                .nombreUsuario("fisio_smoketest")
                .contrasena("hash_temporal")
                .estado("ACTIVO")
                .rol(rolFisio)
                .build());

        Usuario usuarioPaciente = usuarioRepo.save(Usuario.builder()
                .nombreUsuario("paciente_smoketest")
                .contrasena("hash_temporal")
                .estado("ACTIVO")
                .rol(rolPaciente)
                .build());

        Fisioterapeuta fisio = fisioRepo.save(Fisioterapeuta.builder()
                .usuario(usuarioFisio)
                .nombreCompleto("Fisio Smoke Test")
                .especialidad("Rehabilitación")
                .build());

        Paciente paciente = pacienteRepo.save(Paciente.builder()
                .usuario(usuarioPaciente)
                .nombreCompleto("Paciente Smoke Test")
                .build());

        Cita cita = citaRepo.save(Cita.builder()
                .paciente(paciente)
                .fisioterapeuta(fisio)
                .fecha(LocalDate.now())
                .horaInicio(LocalTime.of(10, 0))
                .horaFin(LocalTime.of(11, 0))
                .estado("CONFIRMADA")
                .build());

        // ============================================================
        // 2. Validar creación
        // ============================================================

        assertNotNull(rolFisio.getIdRol());
        assertNotNull(rolPaciente.getIdRol());
        assertNotNull(usuarioFisio.getIdUsuario());
        assertNotNull(usuarioPaciente.getIdUsuario());
        assertNotNull(fisio.getIdUsuario());
        assertNotNull(paciente.getIdUsuario());
        assertNotNull(cita.getIdCita());

        // ============================================================
        // 3. UsuarioRepository
        // ============================================================

        var usuario = usuarioRepo.findByNombreUsuario("fisio_smoketest");

        assertTrue(usuario.isPresent());
        assertEquals("fisio_smoketest", usuario.get().getNombreUsuario());

        // ============================================================
        // 4. findSolapamientos (Debe encontrar 1)
        // ============================================================

        var solapaSi = citaRepo.findSolapamientos(
                fisio.getIdUsuario(),
                LocalDate.now(),
                LocalTime.of(10, 30),
                LocalTime.of(11, 30));

        assertEquals(1, solapaSi.size());

        // ============================================================
        // 5. findSolapamientos (Debe encontrar 0)
        // ============================================================

        var solapaNo = citaRepo.findSolapamientos(
                fisio.getIdUsuario(),
                LocalDate.now(),
                LocalTime.of(12, 0),
                LocalTime.of(13, 0));

        assertTrue(solapaNo.isEmpty());

        // ============================================================
        // 6. findSolapamientosExcluyendoCita
        // ============================================================

        var excluyendo = citaRepo.findSolapamientosExcluyendoCita(
                fisio.getIdUsuario(),
                LocalDate.now(),
                LocalTime.of(10, 0),
                LocalTime.of(11, 0),
                cita.getIdCita());

        assertTrue(excluyendo.isEmpty());

        // ============================================================
        // 7. Otros Query Methods
        // ============================================================

        assertEquals(1, citaRepo.findByPacienteIdUsuario(paciente.getIdUsuario()).size());

        assertEquals(1, citaRepo.findByFisioterapeutaIdUsuario(fisio.getIdUsuario()).size());

        assertEquals(1,
                citaRepo.findByFisioterapeutaIdUsuarioAndFecha(
                        fisio.getIdUsuario(),
                        LocalDate.now()).size());

        assertEquals(1, citaRepo.findByEstado("CONFIRMADA").size());

        assertTrue(usuarioRepo.existsByNombreUsuario("fisio_smoketest"));
    }
}