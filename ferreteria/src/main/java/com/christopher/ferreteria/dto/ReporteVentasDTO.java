package com.christopher.ferreteria.dto;

import com.christopher.ferreteria.model.Venta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Resultado del reporte de ventas de un periodo. Los totales y rankings NO incluyen ventas ANULADAS;
 * la lista "ventas" sí las trae (marcadas) para que se vea el detalle completo del periodo.
 */
public class ReporteVentasDTO {

    private static final DateTimeFormatter DIA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MES_FMT =
            DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"));

    private PeriodoReporte periodo = PeriodoReporte.DIA;
    private LocalDate fechaReferencia;
    private LocalDate desde;          // primer día del periodo
    private LocalDate hasta;          // último día del periodo (incluido)
    private BigDecimal totalVendido = BigDecimal.ZERO;
    private long cantidadVentas;
    private BigDecimal ticketPromedio = BigDecimal.ZERO;
    private long cantidadAnuladas;
    private List<VentaPorVendedorDTO> ventasPorVendedor = new ArrayList<>();   // solo lo llena el ADMIN
    private List<ProductoVendidoDTO> productosMasVendidos = new ArrayList<>();
    private List<Venta> ventas = new ArrayList<>();
    /** Monto de TODOS los productos vendidos del periodo (solo EMITIDA): base del "% del total" del ranking. */
    private BigDecimal montoTotalProductos = BigDecimal.ZERO;
    /** Cantidad de ítems (líneas de detalle) por id de venta, para el listado. */
    private Map<Long, Long> itemsPorVenta = new HashMap<>();

    /** Texto para mostrar: "30/10/2026", "Semana del 26/10/2026 al 01/11/2026" o "Octubre de 2026". */
    public String getEtiquetaPeriodo() {
        return switch (periodo) {
            case DIA -> desde.format(DIA_FMT);
            case SEMANA -> "Semana del " + desde.format(DIA_FMT) + " al " + hasta.format(DIA_FMT);
            case MES -> {
                String mes = desde.format(MES_FMT);
                yield mes.substring(0, 1).toUpperCase(Locale.forLanguageTag("es-PE")) + mes.substring(1);
            }
        };
    }

    public LocalDate getFechaAnterior() { return periodo.anterior(fechaReferencia); }
    public LocalDate getFechaSiguiente() { return periodo.siguiente(fechaReferencia); }

    public PeriodoReporte getPeriodo() { return periodo; }
    public void setPeriodo(PeriodoReporte periodo) { this.periodo = periodo; }
    public LocalDate getFechaReferencia() { return fechaReferencia; }
    public void setFechaReferencia(LocalDate fechaReferencia) { this.fechaReferencia = fechaReferencia; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public BigDecimal getTotalVendido() { return totalVendido; }
    public void setTotalVendido(BigDecimal totalVendido) { this.totalVendido = totalVendido; }
    public long getCantidadVentas() { return cantidadVentas; }
    public void setCantidadVentas(long cantidadVentas) { this.cantidadVentas = cantidadVentas; }
    public BigDecimal getTicketPromedio() { return ticketPromedio; }
    public void setTicketPromedio(BigDecimal ticketPromedio) { this.ticketPromedio = ticketPromedio; }
    public long getCantidadAnuladas() { return cantidadAnuladas; }
    public void setCantidadAnuladas(long cantidadAnuladas) { this.cantidadAnuladas = cantidadAnuladas; }
    public List<VentaPorVendedorDTO> getVentasPorVendedor() { return ventasPorVendedor; }
    public void setVentasPorVendedor(List<VentaPorVendedorDTO> ventasPorVendedor) { this.ventasPorVendedor = ventasPorVendedor; }
    public List<ProductoVendidoDTO> getProductosMasVendidos() { return productosMasVendidos; }
    public void setProductosMasVendidos(List<ProductoVendidoDTO> productosMasVendidos) { this.productosMasVendidos = productosMasVendidos; }
    public List<Venta> getVentas() { return ventas; }
    public void setVentas(List<Venta> ventas) { this.ventas = ventas; }
    public BigDecimal getMontoTotalProductos() { return montoTotalProductos; }
    public void setMontoTotalProductos(BigDecimal montoTotalProductos) { this.montoTotalProductos = montoTotalProductos; }
    public Map<Long, Long> getItemsPorVenta() { return itemsPorVenta; }
    public void setItemsPorVenta(Map<Long, Long> itemsPorVenta) { this.itemsPorVenta = itemsPorVenta; }
}
