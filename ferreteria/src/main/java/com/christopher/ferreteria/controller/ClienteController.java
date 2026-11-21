package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.model.Cliente;
import com.christopher.ferreteria.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        if (q != null && !q.isBlank()) {
            model.addAttribute("clientes", clienteService.buscar(q.trim()));
        } else {
            model.addAttribute("clientes", clienteService.listar());
        }
        model.addAttribute("q", q);
        return "clientes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "clientes/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("cliente", clienteService.obtener(id));
        return "clientes/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cliente") Cliente cliente,
                          BindingResult result, RedirectAttributes flash) {
        clienteService.validarDocumento(cliente, result);
        if (result.hasErrors()) {
            return "clientes/form";
        }
        boolean esNuevo = cliente.getId() == null;
        clienteService.guardar(cliente);
        flash.addFlashAttribute("mensaje",
                esNuevo ? "Cliente registrado correctamente." : "Cliente actualizado correctamente.");
        return "redirect:/clientes";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes flash) {
        clienteService.eliminar(id);
        flash.addFlashAttribute("mensaje", "Cliente eliminado correctamente.");
        return "redirect:/clientes";
    }

    /**
     * Creación rápida desde las pantallas de venta y proforma (ventana emergente).
     * Responde texto plano: "OK|id|etiqueta" si se creó, o el mensaje de error con código 400.
     */
    @PostMapping(value = "/rapido", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> crearRapido(@Valid @ModelAttribute("cliente") Cliente cliente,
                                              BindingResult result) {
        cliente.setId(null);          // aquí siempre se crea uno nuevo
        cliente.setActivo(true);
        clienteService.validarDocumento(cliente, result);
        if (result.hasErrors()) {
            String mensaje = result.getFieldErrors().stream()
                    .map(FieldError::getDefaultMessage)
                    .distinct()
                    .reduce((a, b) -> a + " · " + b)
                    .orElse("Datos de cliente no válidos.");
            return ResponseEntity.badRequest().body(mensaje);
        }
        Cliente guardado = clienteService.guardar(cliente);
        return ResponseEntity.ok("OK|" + guardado.getId() + "|" + guardado.getEtiqueta());
    }
}
