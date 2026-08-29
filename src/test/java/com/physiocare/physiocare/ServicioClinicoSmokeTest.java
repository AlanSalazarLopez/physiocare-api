package com.physiocare.physiocare;

import com.physiocare.physiocare.model.*;
import com.physiocare.physiocare.repository.*;
import com.physiocare.physiocare.service.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=${DB_URL}",
    "spring.datasource.username=${DB_USERNAME}",
    "spring.datasource.password=${DB_PASSWORD}"
})
@Transactional
class ServiciosClinicosSmokeTest {

    @Autowired
    private NotaEvolucionService notaEvolucionService;

    @Autowired
    private TratamientoService tratamientoService;

    @Autowired
    private RecordatorioService recordatorioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private FisioterapeutaRepository fisioterapeutaRepository;

    @Autowired
    private ExpedienteClinicoRepository expedienteRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private RolRepository rolRepository;

    @Test
    @DisplayName("Smoke Test Fase 3: Validar NotaEvolucion, Tratamiento y Recordatorio con Lombok Builder")
    void probarServiciosClinicos() {

        // 0. Obtener o crear Roles de prueba
        Rol rolPaciente = rolRepository.findByNombreRol("PACIENTE")
                .orElseGet(() -> rolRepository.save(Rol.builder().nombreRol("PACIENTE").descripcion("Rol Paciente").build()));

        Rol rolFisio = rolRepository.findByNombreRol("FISIOTERAPEUTA")
                .orElseGet(() -> rolRepository.save(Rol.builder().nombreRol("FISIOTERAPEUTA").descripcion("Rol Fisio").build()));

        // 1. Crear Usuario y Paciente (Relación @MapsId)
        Usuario usuarioPaciente = usuarioRepository.save(Usuario.builder()
                .nombreUsuario("paciente_test")
                .contrasena("password123")
                .estado("ACTIVO")
                .rol(rolPaciente)
                .build());

        Paciente paciente = pacienteRepository.save(Paciente.builder()
                .usuario(usuarioPaciente)
                .nombreCompleto("Carlos Mendoza Soto")
                .telefono("4421112233")
                .medioContacto("WHATSAPP")
                .fechaNacimiento(LocalDate.of(1995, 5, 15))
                .build());

        // 2. Crear Usuario y Fisioterapeuta (Relación @MapsId)
        Usuario usuarioFisio = usuarioRepository.save(Usuario.builder()
                .nombreUsuario("fisio_test")
                .contrasena("password123")
                .estado("ACTIVO")
                .rol(rolFisio)
                .build());

        Fisioterapeuta fisio = fisioterapeutaRepository.save(Fisioterapeuta.builder()
                .usuario(usuarioFisio)
                .nombreCompleto("Dra. Elena Torres")
                .especialidad("Rehabilitación Deportiva")
                .telefono("4429998877")
                .correo("elena.torres@physiocare.com")
                .build());

        // 3. Crear Expediente Clínico
        ExpedienteClinico expediente = expedienteRepository.save(ExpedienteClinico.builder()
                .paciente(paciente)
                .antecedentesPatologicos("Sin antecedentes de relevancia")
                .diagnosticoInicial("Esguince de tobillo grado 2")
                .build());

        // -------------------------------------------------------------
        // TEST 1: NotaEvolucionService
        // -------------------------------------------------------------
        NotaEvolucion nota = notaEvolucionService.crearNota(
                expediente.getIdExpediente(),
                fisio.getIdUsuario(),
                "Paciente refiere disminución del dolor",
                "Movilidad articular mejorada",
                "Continuar con ejercicios de estiramiento"
        );

        assertNotNull(nota.getIdNota(), "La nota debe guardarse con ID generado");
        assertEquals("Paciente refiere disminución del dolor", nota.getSubjetivo());

        List<NotaEvolucion> notas = notaEvolucionService.obtenerNotasPorExpediente(expediente.getIdExpediente());
        assertFalse(notas.isEmpty(), "La lista de notas no debe estar vacía");

        // -------------------------------------------------------------
        // TEST 2: TratamientoService
        // -------------------------------------------------------------
        Tratamiento tratamiento = tratamientoService.crearTratamiento(
                paciente.getIdUsuario(),
                "Rehabilitación de Tobillo",
                "10 sesiones de fisioterapia focalizada",
                LocalDate.now(),
                LocalDate.now().plusMonths(1)
        );

        assertNotNull(tratamiento.getIdTratamiento(), "El tratamiento debe tener ID generado");
        assertEquals("ACTIVO", tratamiento.getEstado());

        List<Tratamiento> tratamientosActivos = tratamientoService.obtenerActivosPorPaciente(paciente.getIdUsuario());
        assertFalse(tratamientosActivos.isEmpty(), "Debe existir al menos un tratamiento activo");

        // -------------------------------------------------------------
        // TEST 3: RecordatorioService
        // -------------------------------------------------------------
        Cita cita = citaRepository.save(Cita.builder()
                .paciente(paciente)
                .fisioterapeuta(fisio)
                .fecha(LocalDate.now().plusDays(1))
                .horaInicio(LocalTime.of(10, 0))
                .horaFin(LocalTime.of(11, 0))
                .estado("PENDIENTE")
                .motivo("Valoración de tobillo")
                .build());

        Recordatorio recordatorio = recordatorioService.crearRecordatorio(cita.getIdCita(), "EMAIL");

        assertNotNull(recordatorio.getIdRecordatorio(), "El recordatorio debe tener ID generado");
        assertEquals("EMAIL", recordatorio.getCanal());
        assertEquals("PENDIENTE", recordatorio.getEstadoEnvio());

        List<Recordatorio> recordatorios = recordatorioService.obtenerPorCita(cita.getIdCita());
        assertFalse(recordatorios.isEmpty(), "Debe haber al menos un recordatorio para la cita");
    }
}