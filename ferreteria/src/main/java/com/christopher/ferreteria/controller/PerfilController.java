package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.dto.ActualizarPerfilForm;
import com.christopher.ferreteria.dto.CambioPasswordForm;
import com.christopher.ferreteria.service.PerfilService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private final PerfilService perfilService;

    public PerfilController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping
    public String ver(Authentication auth, Model model) {
        return mostrar(auth, model);
    }

    // ---------- Editar datos personales ----------
    @PostMapping("/datos")
    public String actualizarDatos(@Valid @ModelAttribute("datosForm") ActualizarPerfilForm datosForm,
                                  BindingResult result, Authentication auth,
                                  Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                perfilService.actualizarDatos(auth.getName(), datosForm);
                flash.addFlashAttribute("mensaje", "Tus datos fueron actualizados correctamente.");
                return "redirect:/perfil";
            } catch (IllegalArgumentException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        return mostrar(auth, model);
    }

    // ---------- Cambiar contraseña ----------
    @PostMapping("/password")
    public String cambiarPassword(@Valid @ModelAttribute("cambioForm") CambioPasswordForm cambioForm,
                                  BindingResult result, Authentication auth,
                                  Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                perfilService.cambiarPassword(auth.getName(), cambioForm);
                flash.addFlashAttribute("mensaje", "Contraseña actualizada correctamente.");
                return "redirect:/perfil";
            } catch (IllegalArgumentException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        return mostrar(auth, model);
    }

    /** Prepara la pantalla: datos del usuario y los dos formularios (sin pisar el que tiene errores). */
    private String mostrar(Authentication auth, Model model) {
        model.addAttribute("perfil", perfilService.obtener(auth.getName()));
        if (!model.containsAttribute("datosForm")) {
            model.addAttribute("datosForm", perfilService.datosParaEditar(auth.getName()));
        }
        if (!model.containsAttribute("cambioForm")) {
            model.addAttribute("cambioForm", new CambioPasswordForm());
        }
        return "perfil";
    }
}
