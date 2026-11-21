package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.model.Categoria;
import com.christopher.ferreteria.model.Producto;
import com.christopher.ferreteria.repository.CategoriaRepository;
import com.christopher.ferreteria.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final CategoriaRepository categoriaRepository;

    public ProductoController(ProductoService productoService, CategoriaRepository categoriaRepository) {
        this.productoService = productoService;
        this.categoriaRepository = categoriaRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long categoriaId,
                         Model model) {
        List<Producto> lista;
        if (q != null && !q.isBlank()) {
            lista = productoService.buscar(q.trim());          // búsqueda 1
        } else if (categoriaId != null) {
            lista = productoService.porCategoria(categoriaId); // búsqueda 2
        } else {
            lista = productoService.listar();
        }
        model.addAttribute("productos", lista);
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("q", q);
        model.addAttribute("categoriaId", categoriaId);
        model.addAttribute("soloBajo", false);
        return "productos/lista";
    }

    @GetMapping("/stock-bajo")
    public String stockBajo(Model model) {                     // búsqueda 3
        model.addAttribute("productos", productoService.stockBajo());
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("soloBajo", true);
        return "productos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Producto p = new Producto();
        p.setCategoria(new Categoria());
        model.addAttribute("producto", p);
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "productos/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("producto", productoService.obtener(id));
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "productos/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("producto") Producto producto,
                          BindingResult result, Model model, RedirectAttributes flash) {

        if (producto.getCategoria() == null) {
            producto.setCategoria(new Categoria());
        }
        if (producto.getCategoria().getId() == null) {
            result.addError(new FieldError("producto", "categoria.id", "Seleccione una categoría"));
        } else {
            producto.setCategoria(categoriaRepository.findById(producto.getCategoria().getId()).orElse(null));
        }
        if (producto.getCodigo() != null && productoService.codigoDuplicado(producto)) {
            result.rejectValue("codigo", "duplicado", "Ya existe un producto con ese código");
        }

        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaRepository.findAll());
            return "productos/form";
        }

        boolean esNuevo = producto.getId() == null;
        productoService.guardar(producto);
        flash.addFlashAttribute("mensaje",
                esNuevo ? "Producto registrado correctamente." : "Producto actualizado correctamente.");
        return "redirect:/productos";
    }

    @PostMapping("/{id}/stock")
    public String actualizarStock(@PathVariable Long id, @RequestParam Integer stock,
                                  RedirectAttributes flash) {
        if (stock == null || stock < 0) {
            flash.addFlashAttribute("error", "El stock no puede ser negativo.");
            return "redirect:/productos";
        }
        productoService.actualizarStock(id, stock);
        flash.addFlashAttribute("mensaje", "Stock actualizado correctamente.");
        return "redirect:/productos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes flash) {
        productoService.eliminar(id);
        flash.addFlashAttribute("mensaje", "Producto eliminado correctamente.");
        return "redirect:/productos";
    }
}
