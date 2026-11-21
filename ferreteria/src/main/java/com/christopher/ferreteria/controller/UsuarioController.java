package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.dto.ResetPasswordForm;
import com.christopher.ferreteria.dto.UsuarioForm;
import com.christopher.ferreteria.model.Usuario;
import com.christopher.ferreteria.service.UsuarioService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Administración de usuarios y roles (solo ADMIN: ver regla /usuarios/** en SecurityConfig). */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // ---------- Listado con búsqueda y filtro por rol ----------
    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long rolId, Model model) {
        model.addAttribute("usuarios", usuarioService.listar(q, rolId));
        model.addAttribute("roles", usuarioService.roles());
        model.addAttribute("q", q);
        model.addAttribute("rolId", rolId);
        return "usuarios/lista";
    }

    // ---------- Crear ----------
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioForm());
        prepararForm(model, null);
        return "usuarios/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("usuarioForm") UsuarioForm usuarioForm,
                          BindingResult result, Model model, RedirectAttributes flash) {
        validarPasswordInicial(usuarioForm, result);
        if (!result.hasErrors()) {
            try {
                Usuario u = usuarioService.crear(usuarioForm);
                flash.addFlashAttribute("mensaje", "Usuario \"" + u.getUsername() + "\" creado correctamente.");
                return "redirect:/usuarios";
            } catch (IllegalArgumentException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        prepararForm(model, null);
        return "usuarios/form";
    }

    // ---------- Editar ----------
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("usuarioForm", usuarioService.datosParaEditar(id));
        prepararForm(model, id);
        return "usuarios/form";
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("usuarioForm") UsuarioForm usuarioForm,
                             BindingResult result, Authentication auth, Model model,
                             RedirectAttributes flash,
                             HttpServletRequest request, HttpServletResponse response) {
        if (!result.hasErrors()) {
            try {
                boolean debeVolverAIniciarSesion = usuarioService.actualizar(id, usuarioForm, auth.getName());
                if (debeVolverAIniciarSesion) {
                    // El administrador cambió su propio usuario o rol: se cierra su sesión
                    new SecurityContextLogoutHandler().logout(request, response, auth);
                    Cookie recordarme = new Cookie("remember-me", "");
                    recordarme.setMaxAge(0);
                    recordarme.setPath("/");
                    response.addCookie(recordarme);
                    return "redirect:/login?cambio";
                }
                flash.addFlashAttribute("mensaje", "Datos del usuario actualizados correctamente.");
                return "redirect:/usuarios";
            } catch (IllegalArgumentException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        prepararForm(model, id);
        return "usuarios/form";
    }

    // ---------- Activar / desactivar ----------
    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try {
            boolean activo = usuarioService.cambiarEstado(id, auth.getName());
            flash.addFlashAttribute("mensaje", activo
                    ? "Usuario activado."
                    : "Usuario desactivado. Ya no podrá iniciar sesión.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    // ---------- Restablecer contraseña ----------
    @PostMapping("/{id}/password")
    public String restablecerPassword(@PathVariable Long id,
                                      @Valid @ModelAttribute("resetForm") ResetPasswordForm resetForm,
                                      BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                usuarioService.restablecerPassword(id, resetForm);
                flash.addFlashAttribute("mensaje", "Contraseña restablecida correctamente.");
                return "redirect:/usuarios/" + id + "/editar";
            } catch (IllegalArgumentException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("usuarioForm", usuarioService.datosParaEditar(id));
        prepararForm(model, id);
        return "usuarios/form";
    }

    // ---------- Auxiliares ----------
    /** Datos comunes de la pantalla: roles, modo (nuevo/editar) y formulario de contraseña. */
    private void prepararForm(Model model, Long id) {
        model.addAttribute("roles", usuarioService.roles());
        model.addAttribute("esNuevo", id == null);
        if (id != null) {
            model.addAttribute("usuarioId", id);
            model.addAttribute("usuario", usuarioService.obtener(id));
            if (!model.containsAttribute("resetForm")) {
                model.addAttribute("resetForm", new ResetPasswordForm());
            }
        }
    }

    /** Al crear un usuario la contraseña inicial es obligatoria. */
    private void validarPasswordInicial(UsuarioForm f, BindingResult result) {
        String p = f.getPassword();
        if (p == null || p.length() < 6 || p.length() > 50) {
            result.rejectValue("password", "password.invalida", "La contraseña debe tener entre 6 y 50 caracteres");
        } else if (!p.equals(f.getConfirmacion())) {
            result.rejectValue("confirmacion", "confirmacion.distinta", "Las contraseñas no coinciden");
        }
    }
}
