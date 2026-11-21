package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.CompraForm;
import com.christopher.ferreteria.dto.LineaCompraForm;
import com.christopher.ferreteria.model.Compra;
import com.christopher.ferreteria.model.DetalleCompra;
import com.christopher.ferreteria.model.Producto;
import com.christopher.ferreteria.model.Proveedor;
import com.christopher.ferreteria.model.Usuario;
import com.christopher.ferreteria.repository.CompraRepository;
import com.christopher.ferreteria.repository.ProductoRepository;
import com.christopher.ferreteria.repository.ProveedorRepository;
import com.christopher.ferreteria.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CompraService {

    private final CompraRepository compraRepository;
    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public CompraService(CompraRepository compraRepository, ProveedorRepository proveedorRepository,
                         ProductoRepository productoRepository, UsuarioRepository usuarioRepository) {
        this.compraRepository = compraRepository;
        this.proveedorRepository = proveedorRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /** Lista todas las compras o solo las de un proveedor (si proveedorId no es null). */
    public List<Compra> listar(Long proveedorId) {
        if (proveedorId != null) {
            return compraRepository.findByProveedorIdOrderByFechaDesc(proveedorId);
        }
        return compraRepository.findAllByOrderByFechaDesc();
    }

    public Compra obtener(Long id) {
        return compraRepository.findConDetalle(id)
                .orElseThrow(() -> new IllegalArgumentException("Compra no encontrada: " + id));
    }

    /**
     * Registra la compra, guarda su detalle, AUMENTA el stock de cada producto y actualiza
     * su precio de compra. Todo ocurre en UNA sola transacción: si algo falla, no se guarda nada.
     */
    @Transactional
    public Compra registrar(CompraForm form, String username) {
        Proveedor proveedor = proveedorRepository.findById(form.getProveedorId())
                .filter(Proveedor::isActivo)
                .orElseThrow(() -> new IllegalArgumentException("El proveedor seleccionado no existe o está inactivo."));
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("No se pudo identificar al usuario de la sesión."));
        if (form.getLineas() == null || form.getLineas().isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un producto a la compra.");
        }

        Compra compra = new Compra();
        compra.setProveedor(proveedor);
        compra.setUsuario(usuario);
        compra.setFecha(LocalDateTime.now());
        compra.setEstado(Compra.REGISTRADA);

        Set<Long> productosVistos = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;

        for (LineaCompraForm linea : form.getLineas()) {
            Producto producto = productoRepository.findById(linea.getProductoId())
                    .filter(Producto::isActivo)
                    .orElseThrow(() -> new IllegalArgumentException("Un producto seleccionado no existe o fue eliminado."));

            if (!productosVistos.add(producto.getId())) {
                throw new IllegalArgumentException("El producto \"" + producto.getNombre()
                        + "\" está repetido. Use una sola fila por producto.");
            }

            DetalleCompra detalle = new DetalleCompra();
            detalle.setProducto(producto);
            detalle.setCantidad(linea.getCantidad());
            detalle.setPrecioUnitario(linea.getPrecioUnitario().setScale(2, RoundingMode.HALF_UP));
            detalle.setSubtotal(detalle.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(detalle.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP));
            compra.agregarDetalle(detalle);
            total = total.add(detalle.getSubtotal());

            // Efecto en el inventario: sube el stock y se actualiza el precio de compra
            producto.setStock(producto.getStock() + detalle.getCantidad());
            producto.setPrecioCompra(detalle.getPrecioUnitario());
            productoRepository.save(producto);
        }

        compra.setTotal(total);
        return compraRepository.save(compra);
    }

    /**
     * Anula una compra: cambia el estado y REVIERTE el stock. Antes de tocar nada verifica que
     * ningún producto quede con stock negativo (por ejemplo, si ya se vendió parte de lo comprado).
     */
    @Transactional
    public void anular(Long id) {
        Compra compra = obtener(id);
        if (compra.isAnulada()) {
            throw new IllegalStateException("La compra N° " + id + " ya se encuentra anulada.");
        }

        // 1) Validar primero, sin modificar nada
        for (DetalleCompra d : compra.getDetalles()) {
            Producto p = d.getProducto();
            if (p.getStock() < d.getCantidad()) {
                throw new IllegalStateException("No se puede anular: el stock actual de \"" + p.getNombre()
                        + "\" (" + p.getStock() + ") es menor que la cantidad comprada (" + d.getCantidad()
                        + "). El stock quedaría negativo.");
            }
        }

        // 2) Revertir el stock y cambiar el estado
        for (DetalleCompra d : compra.getDetalles()) {
            Producto p = d.getProducto();
            p.setStock(p.getStock() - d.getCantidad());
            productoRepository.save(p);
        }
        compra.setEstado(Compra.ANULADA);
        compraRepository.save(compra);
    }

    // ---------- Datos para el panel de inicio y los resúmenes ----------

    /** Monto total de las compras vigentes (no anuladas). */
    public BigDecimal totalComprado() {
        BigDecimal suma = compraRepository.sumaTotalRegistradas();
        return suma != null ? suma : BigDecimal.ZERO;
    }

    public long contarRegistradas() {
        return compraRepository.countByEstado(Compra.REGISTRADA);
    }

    /** Suma solo las compras vigentes de una lista (para el listado filtrado y el historial). */
    public static BigDecimal sumarRegistradas(List<Compra> compras) {
        return compras.stream()
                .filter(c -> !c.isAnulada())
                .map(Compra::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
