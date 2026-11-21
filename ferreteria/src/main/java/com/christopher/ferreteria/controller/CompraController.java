package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.dto.CompraForm;
import com.christopher.ferreteria.dto.LineaCompraForm;
import com.christopher.ferreteria.model.Compra;
import com.christopher.ferreteria.service.CompraService;
import com.christopher.ferreteria.service.ProductoService;
import com.christopher.ferreteria.service.ProveedorService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
@RequestMapping("/compras")
public class CompraController {

    private final CompraService compraService;
    private final ProveedorService proveedorService;
    private final ProductoService productoService;

    public CompraController(CompraService compraService, ProveedorService proveedorService,
                            ProductoService productoService) {
        this.compraService = compraService;
        this.proveedorService = proveedorService;
        this.productoService = productoService;
    }

    // ---------- Listado con filtro por proveedor ----------
    @GetMapping
    public String listar(@RequestParam(required = false) Long proveedorId, Model model) {
        List<Compra> compras = compraService.listar(proveedorId);
        model.addAttribute("compras", compras);
        model.addAttribute("proveedores", proveedorService.listar());
        model.addAttribute("proveedorId", proveedorId);
        model.addAttribute("totalListado", CompraService.sumarRegistradas(compras));
        return "compras/lista";
    }

    // ---------- Registrar compra ----------
    @GetMapping("/nueva")
    public String nueva(Model model) {
        CompraForm form = new CompraForm();
        form.getLineas().add(new LineaCompraForm());   // la pantalla empieza con una fila
        model.addAttribute("compraForm", form);
        cargarCombos(model);
        return "compras/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("compraForm") CompraForm compraForm,
                          BindingResult result, Authentication auth,
                          Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                // auth.getName() es el usuario con sesión iniciada
                Compra compra = compraService.registrar(compraForm, auth.getName());
                flash.addFlashAttribute("mensaje", "Compra N° " + compra.getId()
                        + " registrada correctamente. El stock de los productos fue actualizado.");
                return "redirect:/compras/" + compra.getId();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        if (compraForm.getLineas().isEmpty()) {
            compraForm.getLineas().add(new LineaCompraForm());
        }
        cargarCombos(model);
        return "compras/form";
    }

    // ---------- Detalle de una compra ----------
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        model.addAttribute("compra", compraService.obtener(id));
        return "compras/detalle";
    }

    // ---------- Anular compra (revierte el stock) ----------
    @PostMapping("/{id}/anular")
    public String anular(@PathVariable Long id, RedirectAttributes flash) {
        try {
            compraService.anular(id);
            flash.addFlashAttribute("mensaje", "Compra N° " + id + " anulada. El stock fue revertido.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/compras/" + id;
    }

    // ---------- Historial de compras por proveedor ----------
    @GetMapping("/proveedor/{proveedorId}")
    public String historialProveedor(@PathVariable Long proveedorId, Model model) {
        List<Compra> compras = compraService.listar(proveedorId);
        model.addAttribute("proveedor", proveedorService.obtener(proveedorId));
        model.addAttribute("compras", compras);
        model.addAttribute("cantidadVigentes", compras.stream().filter(c -> !c.isAnulada()).count());
        model.addAttribute("totalAcumulado", CompraService.sumarRegistradas(compras));
        model.addAttribute("ultimaCompra", compras.stream().filter(c -> !c.isAnulada()).findFirst().orElse(null));
        return "compras/historial";
    }

    private void cargarCombos(Model model) {
        model.addAttribute("proveedores", proveedorService.listar());
        model.addAttribute("productos", productoService.listar());
    }
}
