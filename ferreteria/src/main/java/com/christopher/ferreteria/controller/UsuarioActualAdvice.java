package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.model.Usuario;
import com.christopher.ferreteria.repository.UsuarioRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Agrega a TODAS las vistas los datos del usuario con sesión iniciada para la barra superior:
 * nombreUsuario, iniciales (para el círculo del avatar) y rolEtiqueta (texto bajo el nombre).
 */
@ControllerAdvice
public class UsuarioActualAdvice {

    private final UsuarioRepository usuarioRepository;

    public UsuarioActualAdvice(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @ModelAttribute
    public void datosDelUsuario(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return;
        }
        Usuario u = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (u == null) {
            return;
        }
        model.addAttribute("nombreUsuario", u.getNombreCompleto());
        model.addAttribute("iniciales", iniciales(u.getNombreCompleto()));
        model.addAttribute("rolEtiqueta", etiquetaRol(u.getRol().getNombre()));
    }

    /** "Juan Pérez" -> "JP"; una sola palabra ("Vendedor") -> sus dos primeras letras ("VE"). */
    private String iniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "US";
        }
        String[] partes = nombre.trim().split("\\s+");
        String r = partes.length >= 2
                ? "" + partes[0].charAt(0) + partes[1].charAt(0)
                : partes[0].substring(0, Math.min(2, partes[0].length()));
        return r.toUpperCase();
    }

    private String etiquetaRol(String rol) {
        return switch (rol) {
            case "ROLE_ADMIN" -> "Administración";
            case "ROLE_ALMACENERO" -> "Inventario";
            case "ROLE_VENDEDOR" -> "Ventas";
            default -> "";
        };
    }
}
