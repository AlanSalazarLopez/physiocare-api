package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.paciente.PacienteCreadoResponse;
import com.physiocare.physiocare.dto.paciente.PacienteRequest;
import com.physiocare.physiocare.dto.paciente.PacienteResponse;
import com.physiocare.physiocare.exception.NegocioException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Rol;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.repository.PacienteRepository;
import com.physiocare.physiocare.repository.RolRepository;
import com.physiocare.physiocare.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final ExpedienteClinicoService expedienteClinicoService;

    @Transactional
    public PacienteCreadoResponse crearPacienteAutogenerado(PacienteRequest request) {
        Rol rolPaciente = rolRepository.findByNombreRol("PACIENTE")
                .orElseThrow(() -> new IllegalStateException("El Rol 'PACIENTE' no existe en la base de datos"));

        String usernameBase = generarUsernameBase(request.getNombreCompleto());
        String usernameFinal = usernameBase;
        int contador = 1;

        while (usuarioRepository.existsByNombreUsuario(usernameFinal)) {
            usernameFinal = usernameBase + contador++;
        }

        String contrasenaTemporal = generarPasswordTemporal(10);

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(usernameFinal);
        usuario.setContrasena(passwordEncoder.encode(contrasenaTemporal));
        usuario.setEstado("ACTIVO");
        usuario.setRol(rolPaciente);

        Usuario usuarioGuardado = usuarioRepository.save(usuario);

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuarioGuardado);
        paciente.setNombreCompleto(request.getNombreCompleto());
        paciente.setFechaNacimiento(request.getFechaNacimiento());
        paciente.setTelefono(request.getTelefono());
        paciente.setEmail(request.getEmail());
        paciente.setMedioContacto(request.getMedioContacto());
        paciente.setDireccion(request.getDireccion());
        paciente.setContactoEmergencia(request.getContactoEmergencia());

        Paciente pacienteGuardado = pacienteRepository.save(paciente);

        expedienteClinicoService.crearExpediente(pacienteGuardado.getIdUsuario(), null, null);

        return PacienteCreadoResponse.builder()
                .idPaciente(pacienteGuardado.getIdUsuario())
                .nombreCompleto(pacienteGuardado.getNombreCompleto())
                .fechaNacimiento(pacienteGuardado.getFechaNacimiento())
                .telefono(pacienteGuardado.getTelefono())
                .email(pacienteGuardado.getEmail())
                .medioContacto(pacienteGuardado.getMedioContacto())
                .direccion(pacienteGuardado.getDireccion())
                .contactoEmergencia(pacienteGuardado.getContactoEmergencia())
                .activo("ACTIVO".equalsIgnoreCase(usuarioGuardado.getEstado()))
                .nombreUsuarioGenerado(usernameFinal)
                .contrasenaTemporal(contrasenaTemporal)
                .build();
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> obtenerTodos() {
        return pacienteRepository.findAll().stream()
                .map(this::mapearAResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PacienteResponse obtenerPorIdResponse(Long idPaciente) {
        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente", idPaciente.toString()));
        return mapearAResponse(paciente);
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> buscarPorNombre(String nombre) {
        return pacienteRepository.findByNombreCompletoContainingIgnoreCase(nombre).stream()
                .map(this::mapearAResponse)
                .collect(Collectors.toList());
    }

    /**
     * B1: edita los datos del paciente. No toca usuario ni contraseña.
     * 404 si no existe; 422 si el teléfono ya lo usa otro paciente.
     */
    @Transactional
    public PacienteResponse actualizarPerfil(Long idPaciente, PacienteRequest request) {
        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente", idPaciente.toString()));

        validarTelefonoDisponible(request.getTelefono(), idPaciente);

        paciente.setNombreCompleto(request.getNombreCompleto());
        paciente.setFechaNacimiento(request.getFechaNacimiento());
        paciente.setTelefono(request.getTelefono());
        paciente.setEmail(request.getEmail());
        paciente.setMedioContacto(request.getMedioContacto());
        paciente.setDireccion(request.getDireccion());
        paciente.setContactoEmergencia(request.getContactoEmergencia());

        return mapearAResponse(pacienteRepository.save(paciente));
    }

    @Transactional
    public void desactivarPaciente(Long idPaciente) {
        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente", idPaciente.toString()));

        if (paciente.getUsuario() != null) {
            paciente.getUsuario().setEstado("INACTIVO");
            usuarioRepository.save(paciente.getUsuario());
        }
    }

    /**
     * B1: un teléfono vacío no se valida (el campo es opcional). Se consulta antes de
     * modificar la entidad, para no disparar un flush con datos a medio cambiar.
     */
    private void validarTelefonoDisponible(String telefono, Long idPaciente) {
        if (telefono == null || telefono.isBlank()) {
            return;
        }
        if (pacienteRepository.existsByTelefonoAndIdUsuarioNot(telefono, idPaciente)) {
            throw new NegocioException("El teléfono ya está registrado en otro paciente.");
        }
    }

    private String generarUsernameBase(String nombreCompleto) {
        String textoLimpio = Normalizer.normalize(nombreCompleto.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9]", "");

        if (textoLimpio.length() > 12) {
            textoLimpio = textoLimpio.substring(0, 12);
        }

        return textoLimpio + ".pac";
    }

    private String generarPasswordTemporal(int longitud) {
        String caracteres = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#$!";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(longitud);

        for (int i = 0; i < longitud; i++) {
            sb.append(caracteres.charAt(random.nextInt(caracteres.length())));
        }

        return sb.toString();
    }

    public PacienteResponse mapearAResponse(Paciente p) {
        return PacienteResponse.builder()
                .idPaciente(p.getIdUsuario())
                .nombreCompleto(p.getNombreCompleto())
                .fechaNacimiento(p.getFechaNacimiento())
                .telefono(p.getTelefono())
                .email(p.getEmail())
                .medioContacto(p.getMedioContacto())
                .direccion(p.getDireccion())
                .contactoEmergencia(p.getContactoEmergencia())
                .activo(p.getUsuario() != null && "ACTIVO".equalsIgnoreCase(p.getUsuario().getEstado()))
                .build();
    }
}