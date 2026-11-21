package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.service.CompraService;
import com.christopher.ferreteria.service.ProductoService;
import com.christopher.ferreteria.service.ProformaService;
import com.christopher.ferreteria.service.ProveedorService;
import com.christopher.ferreteria.service.VentaService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ProductoService productoService;
    private final ProveedorService proveedorService;
    private final CompraService compraService;
    private final VentaService ventaService;
    private final ProformaService proformaService;

    public HomeController(ProductoService productoService, ProveedorService proveedorService,
                          CompraService compraService, VentaService ventaService,
                          ProformaService proformaService) {
        this.productoService = productoService;
        this.proveedorService = proveedorService;
        this.compraService = compraService;
        this.ventaService = ventaService;
        this.proformaService = proformaService;
    }

    @GetMapping("/")
    public String inicio(Authentication auth, Model model) {
        // Datos de inventario y compras (reales)
        model.addAttribute("totalProductos", productoService.contar());
        model.addAttribute("stockTotal", productoService.stockTotal());
        model.addAttribute("totalStockBajo", productoService.stockBajo().size());
        model.addAttribute("totalProveedores", proveedorService.contar());
        model.addAttribute("totalCompras", compraService.totalComprado());          // monto en S/
        model.addAttribute("cantidadCompras", compraService.contarRegistradas());   // N° de compras

        // Ventas y proformas (Etapa 3): el ADMIN ve el total del negocio y el VENDEDOR solo lo suyo
        String alcance = AlcanceUsuario.username(auth);   // null = todas
        model.addAttribute("totalVentas", ventaService.contarEmitidas(alcance));    // N° de ventas vigentes
        model.addAttribute("montoVentas", ventaService.totalVendido(alcance));      // monto en S/
        model.addAttribute("ventasHoy", ventaService.contarHoy(alcance));
        model.addAttribute("totalProformas", proformaService.contarPendientes(alcance));
        model.addAttribute("totalVendido", ventaService.totalVendido(alcance));

        // Título y subtítulo de la barra superior según el rol
        if (tieneRol(auth, "ROLE_ADMIN")) {
            model.addAttribute("tituloPanel", "Panel de Administración");
            model.addAttribute("subtitulo", "Administración general del sistema");
        } else if (tieneRol(auth, "ROLE_ALMACENERO")) {
            model.addAttribute("tituloPanel", "Panel de Inventario");
            model.addAttribute("subtitulo", "Control y gestión de productos");
        } else {
            model.addAttribute("tituloPanel", "Panel de Ventas");
            model.addAttribute("subtitulo", "Gestión de ventas y proformas");
        }
        return "inicio";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(rol));
    }
}
