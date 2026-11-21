package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.model.Proveedor;
import com.christopher.ferreteria.service.ProveedorService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        if (q != null && !q.isBlank()) {
            model.addAttribute("proveedores", proveedorService.buscar(q.trim()));
        } else {
            model.addAttribute("proveedores", proveedorService.listar());
        }
        model.addAttribute("q", q);
        return "proveedores/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("proveedor", new Proveedor());
        return "proveedores/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("proveedor", proveedorService.obtener(id));
        return "proveedores/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("proveedor") Proveedor proveedor,
                          BindingResult result, RedirectAttributes flash) {
        if (proveedor.getRuc() != null && proveedorService.rucDuplicado(proveedor)) {
            result.rejectValue("ruc", "duplicado", "Ya existe un proveedor con ese RUC");
        }
        if (result.hasErrors()) {
            return "proveedores/form";
        }
        boolean esNuevo = proveedor.getId() == null;
        proveedorService.guardar(proveedor);
        flash.addFlashAttribute("mensaje",
                esNuevo ? "Proveedor registrado correctamente." : "Proveedor actualizado correctamente.");
        return "redirect:/proveedores";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes flash) {
        proveedorService.eliminar(id);
        flash.addFlashAttribute("mensaje", "Proveedor eliminado correctamente.");
        return "redirect:/proveedores";
    }
}
