package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.LineaVentaForm;
import com.christopher.ferreteria.dto.ProformaForm;
import com.christopher.ferreteria.model.*;
import com.christopher.ferreteria.repository.ClienteRepository;
import com.christopher.ferreteria.repository.ProductoRepository;
import com.christopher.ferreteria.repository.ProformaRepository;
import com.christopher.ferreteria.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProformaService {

    private final ProformaRepository proformaRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final VentaService ventaService;

    public ProformaService(ProformaRepository proformaRepository, ClienteRepository clienteRepository,
                           ProductoRepository productoRepository, UsuarioRepository usuarioRepository,
                           VentaService ventaService) {
        this.proformaRepository = proformaRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.ventaService = ventaService;
    }

    /** Filtros opcionales: cliente y estado. username no null = solo las proformas de ese usuario. */
    public List<Proforma> listar(Long clienteId, String estado, String username) {
        String e = (estado == null || estado.isBlank()) ? null : estado;
        return proformaRepository.filtrar(clienteId, e, username);
    }

    public Proforma obtener(Long id, String username) {
        Proforma p = proformaRepository.findConDetalle(id)
                .orElseThrow(() -> new IllegalArgumentException("Proforma no encontrada: " + id));
        if (username != null && !p.getUsuario().getUsername().equals(username)) {
            throw new IllegalStateException("No tiene permiso para ver la proforma N° " + id + ".");
        }
        return p;
    }

    /** Crea una proforma PENDIENTE. NO descuenta stock: solo cotiza con el precio de venta actual. */
    @Transactional
    public Proforma registrar(ProformaForm form, String username) {
        Cliente cliente = clienteRepository.findById(form.getClienteId())
                .filter(Cliente::isActivo)
                .orElseThrow(() -> new IllegalArgumentException("El cliente seleccionado no existe o está inactivo."));
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("No se pudo identificar al usuario de la sesión."));
        if (form.getLineas() == null || form.getLineas().isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un producto a la proforma.");
        }

        Proforma proforma = new Proforma();
        proforma.setCliente(cliente);
        proforma.setUsuario(usuario);
        proforma.setFecha(LocalDateTime.now());
        proforma.setVigenciaDias(form.getVigenciaDias());
        proforma.setEstado(Proforma.PENDIENTE);

        Set<Long> productosVistos = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;

        for (LineaVentaForm linea : form.getLineas()) {
            Producto producto = productoRepository.findById(linea.getProductoId())
                    .filter(Producto::isActivo)
                    .orElseThrow(() -> new IllegalArgumentException("Un producto seleccionado no existe o fue eliminado."));
            if (!productosVistos.add(producto.getId())) {
                throw new IllegalArgumentException("El producto \"" + producto.getNombre()
                        + "\" está repetido. Use una sola fila por producto.");
            }
            DetalleProforma d = new DetalleProforma();
            d.setProducto(producto);
            d.setCantidad(linea.getCantidad());
            d.setPrecioUnitario(producto.getPrecioVenta().setScale(2, RoundingMode.HALF_UP));
            d.setSubtotal(d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP));
            proforma.agregarDetalle(d);
            total = total.add(d.getSubtotal());
        }
        proforma.setTotal(total);
        return proformaRepository.save(proforma);
    }

    /** Anula una proforma PENDIENTE (no toca el stock porque nunca lo descontó). */
    @Transactional
    public void anular(Long id, String username) {
        Proforma p = obtener(id, username);
        if (!p.isPendiente()) {
            throw new IllegalStateException("Solo se pueden anular proformas PENDIENTES. "
                    + "La proforma N° " + id + " está " + p.getEstado() + ".");
        }
        p.setEstado(Proforma.ANULADA);
        proformaRepository.save(p);
    }

    /**
     * Convierte la proforma en venta: crea la venta, DESCUENTA el stock en este momento y marca la
     * proforma como CONVERTIDA. Todo en una sola transacción: si falta stock, la proforma queda PENDIENTE.
     */
    @Transactional
    public Venta convertir(Long id, String tipoComprobante, String username, String usernameFiltro) {
        Proforma p = obtener(id, usernameFiltro);
        if (!p.isPendiente()) {
            throw new IllegalStateException("Solo se pueden convertir proformas PENDIENTES. "
                    + "La proforma N° " + id + " está " + p.getEstado() + ".");
        }
        if (p.isVencida()) {
            throw new IllegalStateException("La proforma N° " + id + " venció el "
                    + p.getFechaVencimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ". Genere una nueva proforma.");
        }
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("No se pudo identificar al usuario de la sesión."));

        Venta venta = ventaService.registrarDesdeProforma(p, tipoComprobante, usuario);
        p.setEstado(Proforma.CONVERTIDA);
        proformaRepository.save(p);
        return venta;
    }

    public long contarPendientes(String username) {
        return proformaRepository.contarPorEstado(Proforma.PENDIENTE, username);
    }
}
