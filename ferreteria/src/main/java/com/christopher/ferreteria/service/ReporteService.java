package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.CantidadMovidaDTO;
import com.christopher.ferreteria.dto.ItemsVentaDTO;
import com.christopher.ferreteria.dto.MovimientoStockDTO;
import com.christopher.ferreteria.dto.PeriodoReporte;
import com.christopher.ferreteria.dto.ReporteStockDTO;
import com.christopher.ferreteria.dto.ReporteVentasDTO;
import com.christopher.ferreteria.model.Producto;
import com.christopher.ferreteria.model.Venta;
import com.christopher.ferreteria.repository.DetalleCompraRepository;
import com.christopher.ferreteria.repository.DetalleVentaRepository;
import com.christopher.ferreteria.repository.ProductoRepository;
import com.christopher.ferreteria.repository.VentaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReporteService {

    private static final int TOP_PRODUCTOS = 10;

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final ProductoRepository productoRepository;
    private final DetalleCompraRepository detalleCompraRepository;

    public ReporteService(VentaRepository ventaRepository, DetalleVentaRepository detalleVentaRepository,
                          ProductoRepository productoRepository, DetalleCompraRepository detalleCompraRepository) {
        this.ventaRepository = ventaRepository;
        this.detalleVentaRepository = detalleVentaRepository;
        this.productoRepository = productoRepository;
        this.detalleCompraRepository = detalleCompraRepository;
    }

    /**
     * Arma el reporte de ventas del periodo que contiene a fechaReferencia.
     * username null = todas las ventas (ADMIN); si trae valor, solo las de ese vendedor.
     * Las ventas ANULADAS nunca entran en totales ni rankings.
     */
    @Transactional(readOnly = true)
    public ReporteVentasDTO reporteVentas(PeriodoReporte periodo, LocalDate fechaReferencia, String username) {
        if (periodo == null || fechaReferencia == null) {
            throw new IllegalArgumentException("Indique el periodo y la fecha de referencia.");
        }
        LocalDate inicio = periodo.inicio(fechaReferencia);
        LocalDate fin = periodo.fin(fechaReferencia);
        LocalDateTime desde = inicio.atStartOfDay();
        LocalDateTime hasta = fin.plusDays(1).atStartOfDay();    // límite superior excluido

        BigDecimal total = ventaRepository.sumaEmitidasEntre(desde, hasta, username);
        if (total == null) {
            total = BigDecimal.ZERO;
        }
        long cantidad = ventaRepository.contarEmitidasEntre(desde, hasta, username);
        BigDecimal ticket = cantidad > 0
                ? total.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Listado del periodo (incluye las anuladas, marcadas, pero no suman en nada)
        List<Venta> ventas = ventaRepository.filtrar(null, desde, hasta, username);

        ReporteVentasDTO r = new ReporteVentasDTO();
        r.setPeriodo(periodo);
        r.setFechaReferencia(fechaReferencia);
        r.setDesde(inicio);
        r.setHasta(fin);
        r.setTotalVendido(total);
        r.setCantidadVentas(cantidad);
        r.setTicketPromedio(ticket);
        r.setCantidadAnuladas(ventas.stream().filter(Venta::isAnulada).count());
        r.setVentas(ventas);
        r.setProductosMasVendidos(
                detalleVentaRepository.masVendidos(desde, hasta, username, PageRequest.of(0, TOP_PRODUCTOS)));
        // Base del "% del total" del ranking: monto de todos los productos vendidos (solo EMITIDA)
        BigDecimal montoProductos = detalleVentaRepository.montoTotalProductos(desde, hasta, username);
        r.setMontoTotalProductos(montoProductos != null ? montoProductos : BigDecimal.ZERO);
        // Ítems de cada venta del listado (una sola consulta agrupada, sin cargar los detalles uno a uno)
        Map<Long, Long> items = new HashMap<>();
        for (ItemsVentaDTO it : detalleVentaRepository.itemsPorVenta(desde, hasta, username)) {
            items.put(it.getVentaId(), it.getItems());
        }
        r.setItemsPorVenta(items);
        // "Ventas por vendedor" solo tiene sentido para el ADMIN (alcance total)
        if (username == null) {
            r.setVentasPorVendedor(ventaRepository.totalesPorVendedor(desde, hasta));
        }
        return r;
    }

    // ---------- Reporte de stock (Etapa 4 - Parte B) ----------

    /**
     * Arma el reporte de stock. El stock actual y el stock bajo son los de este momento
     * (stock bajo = stock <= stock mínimo, el mismo criterio de ProductoRepository.buscarStockBajo).
     * Los movimientos son del periodo que contiene a fechaReferencia: entradas = compras REGISTRADA,
     * salidas = ventas EMITIDA (las ANULADAS no cuentan).
     */
    @Transactional(readOnly = true)
    public ReporteStockDTO reporteStock(PeriodoReporte periodo, LocalDate fechaReferencia) {
        if (periodo == null || fechaReferencia == null) {
            throw new IllegalArgumentException("Indique el periodo y la fecha de referencia.");
        }
        LocalDate inicio = periodo.inicio(fechaReferencia);
        LocalDate fin = periodo.fin(fechaReferencia);
        LocalDateTime desde = inicio.atStartOfDay();
        LocalDateTime hasta = fin.plusDays(1).atStartOfDay();    // límite superior excluido

        List<Producto> activos = productoRepository.findByActivoTrueOrderByNombre();
        List<Producto> bajos = productoRepository.buscarStockBajo();

        // Une entradas y salidas por producto
        Map<Long, MovimientoStockDTO> porProducto = new LinkedHashMap<>();
        for (CantidadMovidaDTO e : detalleCompraRepository.entradasEntre(desde, hasta)) {
            porProducto.computeIfAbsent(e.getProductoId(),
                    id -> new MovimientoStockDTO(e.getCodigo(), e.getNombre(), e.getUnidad()))
                    .setEntradas(e.getCantidad());
        }
        for (CantidadMovidaDTO sa : detalleVentaRepository.salidasEntre(desde, hasta)) {
            porProducto.computeIfAbsent(sa.getProductoId(),
                    id -> new MovimientoStockDTO(sa.getCodigo(), sa.getNombre(), sa.getUnidad()))
                    .setSalidas(sa.getCantidad());
        }
        List<MovimientoStockDTO> movimientos = new ArrayList<>(porProducto.values());
        movimientos.sort(Comparator.comparingLong(MovimientoStockDTO::getTotalMovido).reversed()
                .thenComparing(MovimientoStockDTO::getNombre));

        ReporteStockDTO r = new ReporteStockDTO();
        r.setPeriodo(periodo);
        r.setFechaReferencia(fechaReferencia);
        r.setDesde(inicio);
        r.setHasta(fin);
        r.setStockActual(activos);
        r.setStockBajo(bajos);
        r.setTotalProductos(activos.size());
        r.setUnidadesEnStock(activos.stream().mapToLong(Producto::getStock).sum());
        r.setCantidadStockBajo(bajos.size());
        r.setCantidadSinStock(activos.stream().filter(p -> p.getStock() == 0).count());
        r.setMovimientos(movimientos);
        r.setTotalEntradas(movimientos.stream().mapToLong(MovimientoStockDTO::getEntradas).sum());
        r.setTotalSalidas(movimientos.stream().mapToLong(MovimientoStockDTO::getSalidas).sum());
        return r;
    }

    public static String estadoStock(Producto p) {
        if (p.getStock() == 0) {
            return "SIN STOCK";
        }
        return p.isStockBajo() ? "STOCK BAJO" : "OK";
    }
}
