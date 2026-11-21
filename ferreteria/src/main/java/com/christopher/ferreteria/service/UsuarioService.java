package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.ResetPasswordForm;
import com.christopher.ferreteria.dto.UsuarioForm;
import com.christopher.ferreteria.model.Rol;
import com.christopher.ferreteria.model.Usuario;
import com.christopher.ferreteria.repository.RolRepository;
import com.christopher.ferreteria.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class UsuarioService {

    private static final String ROL_ADMIN = "ROLE_ADMIN";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------- Consultas ----------
    /** Lista usuarios; filtra por texto (nombre o usuario) y por rol si se indican. */
    public List<Usuario> listar(String q, Long rolId) {
        String texto = q == null ? "" : q.trim().toLowerCase();
        return usuarioRepository.findAllByOrderByNombreCompletoAsc().stream()
                .filter(u -> rolId == null || u.getRol().getId().equals(rolId))
                .filter(u -> texto.isEmpty()
                        || u.getNombreCompleto().toLowerCase().contains(texto)
                        || u.getUsername().toLowerCase().contains(texto))
                .toList();
    }

    public List<Rol> roles() {
        return rolRepository.findAll();
    }

    public Usuario obtener(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + id));
    }

    public UsuarioForm datosParaEditar(Long id) {
        Usuario u = obtener(id);
        UsuarioForm f = new UsuarioForm();
        f.setNombreCompleto(u.getNombreCompleto());
        f.setUsername(u.getUsername());
        f.setEmail(u.getEmail());
        f.setTelefono(u.getTelefono());
        f.setRolId(u.getRol().getId());
        return f;
    }

    // ---------- Crear ----------
    @Transactional
    public Usuario crear(UsuarioForm f) {
        validarUsernameLibre(f.getUsername(), null);
        Usuario u = new Usuario();
        aplicarDatos(u, f);
        u.setPassword(passwordEncoder.encode(f.getPassword()));   // BCrypt
        u.setActivo(true);
        return usuarioRepository.save(u);
    }

    // ---------- Editar ----------
    /**
     * Actualiza los datos, el usuario y el rol.
     *
     * @return true si el administrador editó SU PROPIA cuenta y cambió su usuario o su rol;
     *         en ese caso debe volver a iniciar sesión.
     */
    @Transactional
    public boolean actualizar(Long id, UsuarioForm f, String usernameSesion) {
        Usuario u = obtener(id);
        validarUsernameLibre(f.getUsername(), id);
        Rol nuevoRol = buscarRol(f.getRolId());

        boolean cambiaRol = !u.getRol().getId().equals(nuevoRol.getId());
        boolean cambiaUsername = !u.getUsername().equals(f.getUsername().trim());
        boolean esCuentaPropia = u.getUsername().equals(usernameSesion);

        if (cambiaRol && esUnicoAdminActivo(u)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar el rol: debe existir al menos un administrador activo.");
        }

        aplicarDatos(u, f);
        usuarioRepository.save(u);
        return esCuentaPropia && (cambiaRol || cambiaUsername);
    }

    // ---------- Activar / desactivar (baja lógica) ----------
    /** @return true si el usuario quedó activo, false si quedó desactivado */
    @Transactional
    public boolean cambiarEstado(Long id, String usernameSesion) {
        Usuario u = obtener(id);
        if (u.isActivo()) {
            if (u.getUsername().equals(usernameSesion)) {
                throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
            }
            if (esUnicoAdminActivo(u)) {
                throw new IllegalArgumentException("Debe existir al menos un administrador activo.");
            }
            u.setActivo(false);
        } else {
            u.setActivo(true);
        }
        usuarioRepository.save(u);
        return u.isActivo();
    }

    // ---------- Restablecer contraseña ----------
    @Transactional
    public void restablecerPassword(Long id, ResetPasswordForm f) {
        if (!f.getPasswordNueva().equals(f.getConfirmacion())) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }
        Usuario u = obtener(id);
        u.setPassword(passwordEncoder.encode(f.getPasswordNueva()));
        usuarioRepository.save(u);
    }

    // ---------- Auxiliares ----------
    private void aplicarDatos(Usuario u, UsuarioForm f) {
        u.setNombreCompleto(f.getNombreCompleto().trim());
        u.setUsername(f.getUsername().trim());
        u.setEmail(vacioANulo(f.getEmail()));
        u.setTelefono(vacioANulo(f.getTelefono()));
        u.setRol(buscarRol(f.getRolId()));
    }

    private Rol buscarRol(Long rolId) {
        return rolRepository.findById(rolId)
                .orElseThrow(() -> new IllegalArgumentException("El rol seleccionado no existe."));
    }

    private void validarUsernameLibre(String username, Long idExcluido) {
        boolean existe = usuarioRepository.findByUsernameIgnoreCase(username.trim())
                .filter(otro -> !otro.getId().equals(idExcluido))
                .isPresent();
        if (existe) {
            throw new IllegalArgumentException("El usuario \"" + username.trim() + "\" ya existe. Elija otro.");
        }
    }

    /** true si u es administrador activo y es el único que queda. */
    private boolean esUnicoAdminActivo(Usuario u) {
        return u.isActivo()
                && ROL_ADMIN.equals(u.getRol().getNombre())
                && usuarioRepository.countByRolNombreAndActivoTrue(ROL_ADMIN) <= 1;
    }

    private String vacioANulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
