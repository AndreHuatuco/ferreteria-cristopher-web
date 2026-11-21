package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.ActualizarPerfilForm;
import com.christopher.ferreteria.dto.CambioPasswordForm;
import com.christopher.ferreteria.model.Usuario;
import com.christopher.ferreteria.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerfilService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public PerfilService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Usuario obtener(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("No se encontró al usuario de la sesión."));
    }

    /** Carga los datos actuales del usuario en el formulario de edición. */
    public ActualizarPerfilForm datosParaEditar(String username) {
        Usuario u = obtener(username);
        ActualizarPerfilForm form = new ActualizarPerfilForm();
        form.setNombreCompleto(u.getNombreCompleto());
        form.setEmail(u.getEmail());
        form.setTelefono(u.getTelefono());
        return form;
    }

    /** Actualiza nombre, correo y teléfono. El usuario (login) y el rol no se pueden cambiar aquí. */
    @Transactional
    public void actualizarDatos(String username, ActualizarPerfilForm form) {
        Usuario usuario = obtener(username);
        usuario.setNombreCompleto(form.getNombreCompleto().trim());
        usuario.setEmail(vacioANulo(form.getEmail()));
        usuario.setTelefono(vacioANulo(form.getTelefono()));
        usuarioRepository.save(usuario);
    }

    /** Cambia la contraseña del usuario con sesión iniciada (se guarda cifrada con BCrypt). */
    @Transactional
    public void cambiarPassword(String username, CambioPasswordForm form) {
        Usuario usuario = obtener(username);

        if (!passwordEncoder.matches(form.getPasswordActual(), usuario.getPassword())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }
        if (!form.getPasswordNueva().equals(form.getConfirmacion())) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }
        if (form.getPasswordNueva().equals(form.getPasswordActual())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser distinta a la actual.");
        }
        usuario.setPassword(passwordEncoder.encode(form.getPasswordNueva()));
        usuarioRepository.save(usuario);
    }

    private String vacioANulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
