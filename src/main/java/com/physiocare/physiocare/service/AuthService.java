package com.physiocare.physiocare.service;

import com.physiocare.physiocare.dto.auth.PerfilUsuario;
import com.physiocare.physiocare.exception.AccesoNoAutorizadoException;
import com.physiocare.physiocare.exception.ResourceNotFoundException;
import com.physiocare.physiocare.exception.UsuarioYaExisteException;
import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.model.Rol;
import com.physiocare.physiocare.model.Usuario;
import com.physiocare.physiocare.repository.AdminRepository;
import com.physiocare.physiocare.repository.FisioterapeutaRepository;
import com.physiocare.physiocare.repository.PacienteRepository;
import com.physiocare.physiocare.repository.RolRepository;
import com.physiocare.physiocare.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String ESTADO_ACTIVO = "ACTIVO";
    private static final String ESTADO_INACTIVO = "INACTIVO";

    private static final String ROL_ADMIN = "ADMIN";
    private static final String ROL_FISIOTERAPEUTA = "FISIOTERAPEUTA";
    private static final String ROL_PACIENTE = "PACIENTE";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PacienteRepository pacienteRepository;
    private final FisioterapeutaRepository fisioterapeutaRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final ExpedienteClinicoService expedienteClinicoService;

    // ------------------------------------------------------------------
    // REGISTRO
    // ------------------------------------------------------------------

    /**
     * RF-01: crea el Usuario (con contraseña hasheada) y el perfil Paciente
     * vinculado por @MapsId, en una sola transacción. También crea
     * automáticamente su expediente clínico (RF-04: 1:1 estricto).
     */
    @Transactional
    public Paciente registrarPaciente(String nombreUsuario, String contrasenaPlano,
                                   String nombreCompleto, LocalDate fechaNacimiento,
                                   String telefono, String email, String medioContacto) {

        Usuario usuario = crearUsuarioBase(nombreUsuario, contrasenaPlano, ROL_PACIENTE);

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuario);
        paciente.setNombreCompleto(nombreCompleto);
        paciente.setFechaNacimiento(fechaNacimiento);
        paciente.setTelefono(telefono);
        paciente.setEmail(email);
        paciente.setMedioContacto(medioContacto);

        Paciente pacienteGuardado = pacienteRepository.save(paciente);

        expedienteClinicoService.crearExpediente(pacienteGuardado.getIdUsuario(), null, null);

        return pacienteGuardado;
    }

    /**
     * Crea Usuario + perfil Fisioterapeuta. Pensado para que solo un ADMIN
     * pueda invocarlo (la validación de rol del que hace la petición se
     * hace en el controller/seguridad, no aquí).
     */
    @Transactional
    public Fisioterapeuta registrarFisioterapeuta(String nombreUsuario, String contrasenaPlano,
                                                    String nombreCompleto, String telefono,
                                                    String correo, String especialidad) {

        Usuario usuario = crearUsuarioBase(nombreUsuario, contrasenaPlano, ROL_FISIOTERAPEUTA);

        Fisioterapeuta fisioterapeuta = new Fisioterapeuta();
        fisioterapeuta.setUsuario(usuario);
        fisioterapeuta.setNombreCompleto(nombreCompleto);
        fisioterapeuta.setTelefono(telefono);
        fisioterapeuta.setCorreo(correo);
        fisioterapeuta.setEspecialidad(especialidad);

        return fisioterapeutaRepository.save(fisioterapeuta);
    }

    /**
     * Crea Usuario + perfil Admin. En un sistema real este método debería
     * estar restringido (solo lo dispara un admin existente o un seed inicial).
     */
    @Transactional
    public Admin registrarAdmin(String nombreUsuario, String contrasenaPlano, String nombreAdmin) {

        Usuario usuario = crearUsuarioBase(nombreUsuario, contrasenaPlano, ROL_ADMIN);

        Admin admin = new Admin();
        admin.setUsuario(usuario);
        admin.setNombreAdmin(nombreAdmin);

        return adminRepository.save(admin);
    }

    /**
     * Lógica compartida por los tres registros: valida unicidad de
     * nombreUsuario, hashea la contraseña y resuelve el Rol por nombre.
     */
    private Usuario crearUsuarioBase(String nombreUsuario, String contrasenaPlano, String nombreRol) {
        if (usuarioRepository.existsByNombreUsuario(nombreUsuario)) {
            throw new UsuarioYaExisteException(nombreUsuario);
        }

        Rol rol = rolRepository.findByNombreRol(nombreRol)
                .orElseThrow(() -> new ResourceNotFoundException("Rol", nombreRol));

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(nombreUsuario);
        usuario.setContrasena(passwordEncoder.encode(contrasenaPlano));
        usuario.setEstado(ESTADO_ACTIVO);
        usuario.setRol(rol);

        return usuarioRepository.save(usuario);
    }

    // ------------------------------------------------------------------
    // AUTENTICACIÓN
    // ------------------------------------------------------------------

    /**
     * RF-03: valida credenciales y estado del usuario.
     * No distingue en el mensaje si el usuario no existe o la contraseña
     * es incorrecta, para no dar pistas a un atacante.
     */
    @Transactional(readOnly = true)
    public Usuario autenticar(String nombreUsuario, String contrasenaPlano) {

        Usuario usuario = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new AccesoNoAutorizadoException("Usuario o contraseña incorrectos."));

        if (ESTADO_INACTIVO.equals(usuario.getEstado())) {
            throw new AccesoNoAutorizadoException("El usuario '" + nombreUsuario + "' está inactivo.");
        }

        if (!passwordEncoder.matches(contrasenaPlano, usuario.getContrasena())) {
            throw new AccesoNoAutorizadoException("Usuario o contraseña incorrectos.");
        }

        return usuario;
    }

    /**
     * B9: resuelve el perfil asociado al usuario según su rol, para que el
     * login devuelva el id de perfil y el nombre. Los tres perfiles comparten
     * PK con Usuario (@MapsId), por eso se busca con findById(idUsuario).
     */
    @Transactional(readOnly = true)
    public PerfilUsuario obtenerPerfil(Usuario usuario) {
        Long id = usuario.getIdUsuario();

        return switch (usuario.getRol().getNombreRol()) {
            case ROL_PACIENTE -> pacienteRepository.findById(id)
                    .map(p -> new PerfilUsuario(p.getIdUsuario(), null, p.getNombreCompleto()))
                    .orElseGet(PerfilUsuario::vacio);
            case ROL_FISIOTERAPEUTA -> fisioterapeutaRepository.findById(id)
                    .map(f -> new PerfilUsuario(null, f.getIdUsuario(), f.getNombreCompleto()))
                    .orElseGet(PerfilUsuario::vacio);
            case ROL_ADMIN -> adminRepository.findById(id)
                    .map(a -> new PerfilUsuario(null, null, a.getNombreAdmin()))
                    .orElseGet(PerfilUsuario::vacio);
            default -> PerfilUsuario.vacio();
        };
    }

    /**
     * Helper para reglas de autoservicio en otros servicios (CitaService, etc.):
     * lanza si el usuario autenticado no coincide con el idUsuario dueño del recurso,
     * salvo que sea ADMIN.
     */
    public void validarPropietarioOAdmin(Usuario usuarioAutenticado, Long idUsuarioDueno) {
        boolean esAdmin = ROL_ADMIN.equals(usuarioAutenticado.getRol().getNombreRol());
        boolean esDueno = usuarioAutenticado.getIdUsuario().equals(idUsuarioDueno);

        if (!esAdmin && !esDueno) {
            throw new AccesoNoAutorizadoException("No tienes permiso para operar sobre este recurso.");
        }
    }
}