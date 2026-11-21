package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.dto.LineaVentaForm;
import com.christopher.ferreteria.dto.ProformaForm;
import com.christopher.ferreteria.model.Proforma;
import com.christopher.ferreteria.model.Venta;
import com.christopher.ferreteria.service.ClienteService;
import com.christopher.ferreteria.service.ProductoService;
import com.christopher.ferreteria.service.ProformaService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/proformas")
public class ProformaController {

    private final ProformaService proformaService;
    private final ClienteService clienteService;
    private final ProductoService productoService;

    public ProformaController(ProformaService proformaService, ClienteService clienteService,
                              ProductoService productoService) {
        this.proformaService = proformaService;
        this.clienteService = clienteService;
        this.productoService = productoService;
    }

    // ---------- Listado con filtros por cliente y estado ----------
    @GetMapping
    public String listar(@RequestParam(required = false) Long clienteId,
                         @RequestParam(required = false) String estado,
                         Authentication auth, Model model) {
        model.addAttribute("proformas", proformaService.listar(clienteId, estado, AlcanceUsuario.username(auth)));
        model.addAttribute("clientes", clienteService.listar());
        model.addAttribute("clienteId", clienteId);
        model.addAttribute("estado", estado);
        return "proformas/lista";
    }

    // ---------- Nueva proforma (no descuenta stock) ----------
    @GetMapping("/nueva")
    public String nueva(Model model) {
        ProformaForm form = new ProformaForm();
        form.getLineas().add(new LineaVentaForm());
        model.addAttribute("proformaForm", form);
        cargarCombos(model);
        return "proformas/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("proformaForm") ProformaForm proformaForm,
                          BindingResult result, Authentication auth,
                          Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                Proforma proforma = proformaService.registrar(proformaForm, auth.getName());
                flash.addFlashAttribute("mensaje", "Proforma N° " + proforma.getId()
                        + " registrada correctamente. No se descontó stock.");
                return "redirect:/proformas/" + proforma.getId();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        if (proformaForm.getLineas().isEmpty()) {
            proformaForm.getLineas().add(new LineaVentaForm());
        }
        cargarCombos(model);
        return "proformas/form";
    }

    // ---------- Detalle ----------
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Authentication auth,
                          Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("proforma", proformaService.obtener(id, AlcanceUsuario.username(auth)));
            return "proformas/detalle";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return "redirect:/proformas";
        }
    }

    // ---------- Anular ----------
    @PostMapping("/{id}/anular")
    public String anular(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try {
            proformaService.anular(id, AlcanceUsuario.username(auth));
            flash.addFlashAttribute("mensaje", "Proforma N° " + id + " anulada.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/proformas/" + id;
    }

    // ---------- Convertir en venta (aquí SÍ se descuenta el stock) ----------
    @PostMapping("/{id}/convertir")
    public String convertir(@PathVariable Long id, @RequestParam String tipoComprobante,
                            Authentication auth, RedirectAttributes flash) {
        try {
            Venta venta = proformaService.convertir(id, tipoComprobante, auth.getName(),
                    AlcanceUsuario.username(auth));
            flash.addFlashAttribute("mensaje", "Proforma N° " + id + " convertida en la venta N° "
                    + venta.getId() + ". El stock fue descontado.");
            return "redirect:/ventas/" + venta.getId();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return "redirect:/proformas/" + id;
        }
    }

    private void cargarCombos(Model model) {
        model.addAttribute("clientes", clienteService.listar());
        model.addAttribute("productos", productoService.listar());
    }
}
