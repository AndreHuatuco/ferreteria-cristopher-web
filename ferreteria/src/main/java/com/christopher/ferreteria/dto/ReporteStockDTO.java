package com.christopher.ferreteria.dto;

import com.christopher.ferreteria.model.Producto;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Resultado del reporte de stock. El stock actual y el stock bajo son "de hoy" (foto del momento);
 * los movimientos corresponden al periodo elegido: entradas por compras REGISTRADA y salidas por ventas EMITIDA.
 */
public class ReporteStockDTO {

    private static final DateTimeFormatter DIA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MES_FMT =
            DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"));

    private PeriodoReporte periodo = PeriodoReporte.DIA;
    private LocalDate fechaReferencia;
    private LocalDate desde;
    private LocalDate hasta;
    private long totalProductos;
    private long unidadesEnStock;
    private long cantidadStockBajo;
    private long cantidadSinStock;
    private long totalEntradas;
    private long totalSalidas;
    private List<Producto> stockActual = new ArrayList<>();
    private List<Producto> stockBajo = new ArrayList<>();
    private List<MovimientoStockDTO> movimientos = new ArrayList<>();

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
    public long getNetoPeriodo() { return totalEntradas - totalSalidas; }

    public PeriodoReporte getPeriodo() { return periodo; }
    public void setPeriodo(PeriodoReporte periodo) { this.periodo = periodo; }
    public LocalDate getFechaReferencia() { return fechaReferencia; }
    public void setFechaReferencia(LocalDate fechaReferencia) { this.fechaReferencia = fechaReferencia; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public long getTotalProductos() { return totalProductos; }
    public void setTotalProductos(long totalProductos) { this.totalProductos = totalProductos; }
    public long getUnidadesEnStock() { return unidadesEnStock; }
    public void setUnidadesEnStock(long unidadesEnStock) { this.unidadesEnStock = unidadesEnStock; }
    public long getCantidadStockBajo() { return cantidadStockBajo; }
    public void setCantidadStockBajo(long cantidadStockBajo) { this.cantidadStockBajo = cantidadStockBajo; }
    public long getCantidadSinStock() { return cantidadSinStock; }
    public void setCantidadSinStock(long cantidadSinStock) { this.cantidadSinStock = cantidadSinStock; }
    public long getTotalEntradas() { return totalEntradas; }
    public void setTotalEntradas(long totalEntradas) { this.totalEntradas = totalEntradas; }
    public long getTotalSalidas() { return totalSalidas; }
    public void setTotalSalidas(long totalSalidas) { this.totalSalidas = totalSalidas; }
    public List<Producto> getStockActual() { return stockActual; }
    public void setStockActual(List<Producto> stockActual) { this.stockActual = stockActual; }
    public List<Producto> getStockBajo() { return stockBajo; }
    public void setStockBajo(List<Producto> stockBajo) { this.stockBajo = stockBajo; }
    public List<MovimientoStockDTO> getMovimientos() { return movimientos; }
    public void setMovimientos(List<MovimientoStockDTO> movimientos) { this.movimientos = movimientos; }
}
