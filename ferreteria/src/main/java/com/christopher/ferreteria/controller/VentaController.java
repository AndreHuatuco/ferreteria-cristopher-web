package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.dto.LineaVentaForm;
import com.christopher.ferreteria.dto.VentaForm;
import com.christopher.ferreteria.model.Venta;
import com.christopher.ferreteria.service.ClienteService;
import com.christopher.ferreteria.service.ProductoService;
import com.christopher.ferreteria.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/ventas")
public class VentaController {

    private final VentaService ventaService;
    private final ClienteService clienteService;
    private final ProductoService productoService;

    public VentaController(VentaService ventaService, ClienteService clienteService,
                           ProductoService productoService) {
        this.ventaService = ventaService;
        this.clienteService = clienteService;
        this.productoService = productoService;
    }

    // ---------- Listado con filtros por cliente y fechas ----------
    @GetMapping
    public String listar(@RequestParam(required = false) Long clienteId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         Authentication auth, Model model) {
        List<Venta> ventas;
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            model.addAttribute("error", "La fecha \"Desde\" no puede ser posterior a la fecha \"Hasta\".");
            ventas = List.of();
        } else {
            ventas = ventaService.listar(clienteId, desde, hasta, AlcanceUsuario.username(auth));
        }
        model.addAttribute("ventas", ventas);
        model.addAttribute("clientes", clienteService.listar());
        model.addAttribute("clienteId", clienteId);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("totalListado", VentaService.sumarEmitidas(ventas));
        return "ventas/lista";
    }

    // ---------- Nueva venta ----------
    @GetMapping("/nueva")
    public String nueva(Model model) {
        VentaForm form = new VentaForm();
        form.getLineas().add(new LineaVentaForm());   // la pantalla empieza con una fila
        model.addAttribute("ventaForm", form);
        cargarCombos(model);
        return "ventas/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("ventaForm") VentaForm ventaForm,
                          BindingResult result, Authentication auth,
                          Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                // auth.getName() es el usuario con sesión iniciada
                Venta venta = ventaService.registrar(ventaForm, auth.getName());
                flash.addFlashAttribute("mensaje", "Venta N° " + venta.getId()
                        + " registrada correctamente. El stock de los productos fue descontado.");
                return "redirect:/ventas/" + venta.getId();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        if (ventaForm.getLineas().isEmpty()) {
            ventaForm.getLineas().add(new LineaVentaForm());
        }
        cargarCombos(model);
        return "ventas/form";
    }

    // ---------- Detalle de una venta ----------
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Authentication auth,
                          Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("venta", ventaService.obtener(id, AlcanceUsuario.username(auth)));
            return "ventas/detalle";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return "redirect:/ventas";
        }
    }

    // ---------- Anular venta (devuelve el stock) ----------
    @PostMapping("/{id}/anular")
    public String anular(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try {
            ventaService.anular(id, AlcanceUsuario.username(auth));
            flash.addFlashAttribute("mensaje", "Venta N° " + id + " anulada. El stock fue devuelto al inventario.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/ventas/" + id;
    }

    private void cargarCombos(Model model) {
        model.addAttribute("clientes", clienteService.listar());
        model.addAttribute("productos", productoService.listar());
    }
}
