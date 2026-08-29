package com.physiocare.physiocare.security;

import com.physiocare.physiocare.model.Rol;
import com.physiocare.physiocare.model.Usuario;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Implementación de UserDetails que envuelve la entidad Usuario.
 *
 * IMPORTANTE: expone getIdUsuario() directamente, para que los controllers
 * (ej. NotaEvolucionController) puedan resolver el ID real del usuario
 * autenticado sin tener que hacer un segundo lookup por username al service.
 * Úsalo con @AuthenticationPrincipal UsuarioPrincipal en vez de UserDetails.
 */
@Getter
public class UsuarioPrincipal implements UserDetails {

    private final Long idUsuario;
    private final String nombreUsuario;
    private final String contrasena;
    private final String estado;
    private final String nombreRol; // ej: "ADMIN", "FISIOTERAPEUTA", "PACIENTE"

    public UsuarioPrincipal(Usuario usuario) {
        this.idUsuario = usuario.getIdUsuario();
        this.nombreUsuario = usuario.getNombreUsuario();
        this.contrasena = usuario.getContrasena();
        this.estado = usuario.getEstado();
        this.nombreRol = usuario.getRol().getNombreRol();
    }
    public Usuario getUsuario() {
     Rol rol = new Rol();
    rol.setNombreRol(this.nombreRol);

    Usuario usuario = new Usuario();
    usuario.setIdUsuario(this.idUsuario);
    usuario.setNombreUsuario(this.nombreUsuario);
    usuario.setEstado(this.estado);
    usuario.setRol(rol);
    return usuario;
}

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Prefijo ROLE_ obligatorio para que hasRole('ADMIN') funcione en @PreAuthorize
        return List.of(new SimpleGrantedAuthority("ROLE_" + nombreRol));
    }

    @Override
    public String getPassword() {
        return contrasena;
    }

    @Override
    public String getUsername() {
        return nombreUsuario;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        // Se conecta con tu campo Usuario.estado ("ACTIVO" / lo que sea distinto)
        return "ACTIVO".equalsIgnoreCase(estado);
    }
}