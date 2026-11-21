package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.LineaVentaForm;
import com.christopher.ferreteria.dto.VentaForm;
import com.christopher.ferreteria.model.*;
import com.christopher.ferreteria.repository.ClienteRepository;
import com.christopher.ferreteria.repository.ProductoRepository;
import com.christopher.ferreteria.repository.UsuarioRepository;
import com.christopher.ferreteria.repository.VentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class VentaService {

    private final VentaRepository ventaRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public VentaService(VentaRepository ventaRepository, ClienteRepository clienteRepository,
                        ProductoRepository productoRepository, UsuarioRepository usuarioRepository) {
        this.ventaRepository = ventaRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /** Línea ya validada de una venta. Si precio es null se usa el precio de venta actual del producto. */
    private record Item(Long productoId, int cantidad, BigDecimal precio) { }

    /**
     * Lista ventas con filtros opcionales (cliente y fechas). Si username no es null solo devuelve
     * las ventas de ese usuario (el VENDEDOR ve únicamente las suyas; el ADMIN pasa null y ve todas).
     */
    public List<Venta> listar(Long clienteId, LocalDate desde, LocalDate hasta, String username) {
        LocalDateTime d = desde != null ? desde.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0);
        LocalDateTime h = hasta != null ? hasta.plusDays(1).atStartOfDay() : LocalDateTime.of(2100, 1, 1, 0, 0);
        return ventaRepository.filtrar(clienteId, d, h, username);
    }

    public Venta obtener(Long id, String username) {
        Venta venta = ventaRepository.findConDetalle(id)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada: " + id));
        if (username != null && !venta.getUsuario().getUsername().equals(username)) {
            throw new IllegalStateException("No tiene permiso para ver la venta N° " + id + ".");
        }
        return venta;
    }

    /**
     * Registra la venta, guarda su detalle y DESCUENTA el stock. Todo en UNA sola transacción:
     * si algo falla (stock insuficiente, producto repetido...) no se guarda nada.
     * El precio de cada línea es el precio de venta del producto (no viene del formulario).
     */
    @Transactional
    public Venta registrar(VentaForm form, String username) {
        Cliente cliente = null;
        if (form.getClienteId() != null) {
            cliente = clienteRepository.findById(form.getClienteId())
                    .filter(Cliente::isActivo)
                    .orElseThrow(() -> new IllegalArgumentException("El cliente seleccionado no existe o está inactivo."));
        }
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("No se pudo identificar al usuario de la sesión."));
        if (form.getLineas() == null || form.getLineas().isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un producto a la venta.");
        }
        List<Item> items = new ArrayList<>();
        for (LineaVentaForm l : form.getLineas()) {
            items.add(new Item(l.getProductoId(), l.getCantidad(), null));
        }
        return crearVenta(cliente, usuario, form.getTipoComprobante(), items);
    }

    /**
     * Convierte una proforma en venta (la llama ProformaService dentro de su transacción).
     * Usa los precios cotizados en la proforma y descuenta el stock en este momento.
     */
    @Transactional
    public Venta registrarDesdeProforma(Proforma proforma, String tipoComprobante, Usuario usuario) {
        List<Item> items = new ArrayList<>();
        for (DetalleProforma d : proforma.getDetalles()) {
            items.add(new Item(d.getProducto().getId(), d.getCantidad(), d.getPrecioUnitario()));
        }
        return crearVenta(proforma.getCliente(), usuario, tipoComprobante, items);
    }

    private Venta crearVenta(Cliente cliente, Usuario usuario, String tipoComprobante, List<Item> items) {
        validarComprobante(tipoComprobante, cliente);

        Venta venta = new Venta();
        venta.setCliente(cliente);
        venta.setUsuario(usuario);
        venta.setFecha(LocalDateTime.now());
        venta.setTipoComprobante(tipoComprobante);
        venta.setEstado(Venta.EMITIDA);

        Set<Long> productosVistos = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Item item : items) {
            // findByIdBloqueado: bloquea la fila del producto hasta el final de la transacción
            Producto producto = productoRepository.findByIdBloqueado(item.productoId())
                    .filter(Producto::isActivo)
                    .orElseThrow(() -> new IllegalArgumentException("Un producto seleccionado no existe o fue eliminado."));

            if (!productosVistos.add(producto.getId())) {
                throw new IllegalArgumentException("El producto \"" + producto.getNombre()
                        + "\" está repetido. Use una sola fila por producto.");
            }
            if (producto.getStock() < item.cantidad()) {
                throw new IllegalStateException("Stock insuficiente de \"" + producto.getNombre()
                        + "\": disponible " + producto.getStock() + ", solicitado " + item.cantidad() + ".");
            }

            BigDecimal precio = (item.precio() != null ? item.precio() : producto.getPrecioVenta())
                    .setScale(2, RoundingMode.HALF_UP);
            DetalleVenta detalle = new DetalleVenta();
            detalle.setProducto(producto);
            detalle.setCantidad(item.cantidad());
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(precio.multiply(BigDecimal.valueOf(item.cantidad())).setScale(2, RoundingMode.HALF_UP));
            venta.agregarDetalle(detalle);
            total = total.add(detalle.getSubtotal());

            // Efecto en el inventario: baja el stock
            producto.setStock(producto.getStock() - item.cantidad());
            productoRepository.save(producto);
        }

        venta.setTotal(total);
        return ventaRepository.save(venta);
    }

    private void validarComprobante(String tipo, Cliente cliente) {
        if (!Venta.BOLETA.equals(tipo) && !Venta.FACTURA.equals(tipo) && !Venta.NOTA_VENTA.equals(tipo)) {
            throw new IllegalArgumentException("Tipo de comprobante no válido.");
        }
        if (Venta.FACTURA.equals(tipo) && (cliente == null || !cliente.isRuc())) {
            throw new IllegalArgumentException("Para emitir una FACTURA el cliente debe estar registrado con RUC.");
        }
    }

    /** Anula una venta: cambia el estado y DEVUELVE el stock de cada producto. */
    @Transactional
    public void anular(Long id, String username) {
        Venta venta = obtener(id, username);
        if (venta.isAnulada()) {
            throw new IllegalStateException("La venta N° " + id + " ya se encuentra anulada.");
        }
        for (DetalleVenta d : venta.getDetalles()) {
            Producto p = productoRepository.findByIdBloqueado(d.getProducto().getId())
                    .orElseThrow(() -> new IllegalStateException("No se encontró un producto de la venta."));
            p.setStock(p.getStock() + d.getCantidad());
            productoRepository.save(p);
        }
        venta.setEstado(Venta.ANULADA);
        ventaRepository.save(venta);
    }

    // ---------- Datos para el panel de inicio y los resúmenes (username null = todas) ----------

    public long contarEmitidas(String username) { return ventaRepository.contarEmitidas(username); }

    public BigDecimal totalVendido(String username) {
        BigDecimal suma = ventaRepository.sumaEmitidas(username);
        return suma != null ? suma : BigDecimal.ZERO;
    }

    public long contarHoy(String username) {
        LocalDateTime inicio = LocalDate.now().atStartOfDay();
        return ventaRepository.contarEmitidasEntre(inicio, inicio.plusDays(1), username);
    }

    /** Suma solo las ventas vigentes (no anuladas) de una lista. */
    public static BigDecimal sumarEmitidas(List<Venta> ventas) {
        return ventas.stream()
                .filter(v -> !v.isAnulada())
                .map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
