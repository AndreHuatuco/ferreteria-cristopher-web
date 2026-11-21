package com.christopher.ferreteria.service;

import com.christopher.ferreteria.dto.MovimientoStockDTO;
import com.christopher.ferreteria.dto.ProductoVendidoDTO;
import com.christopher.ferreteria.dto.ReporteStockDTO;
import com.christopher.ferreteria.dto.ReporteVentasDTO;
import com.christopher.ferreteria.dto.VentaPorVendedorDTO;
import com.christopher.ferreteria.model.Producto;
import com.christopher.ferreteria.model.Venta;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xddf.usermodel.XDDFColor;
import org.apache.poi.xddf.usermodel.XDDFShapeProperties;
import org.apache.poi.xddf.usermodel.XDDFSolidFillProperties;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisOrientation;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFChartLegend;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFPieChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exportación de los reportes a Excel (.xlsx) con Apache POI.
 * Diseño: banner azul con franja amarilla (colores del sistema), tarjetas de totales en la hoja
 * "Resumen", tablas con encabezado fijo, filas alternadas, filtros, colores por estado y fila de totales.
 * Los montos y cantidades se guardan como números reales para poder sumarlos y filtrarlos en Excel.
 */
@Service
public class ExcelReporteService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Paleta (RGB)
    private static final int AZUL = 0x071A2B;
    private static final int AMARILLO = 0xEAAA22;
    private static final int AMARILLO_CLARO = 0xFFF4D6;
    private static final int GRIS_ZEBRA = 0xF3F5F8;
    private static final int GRIS_BORDE = 0xD5DAE1;
    private static final int GRIS_TEXTO = 0x5B6573;
    private static final int TEXTO = 0x1F2937;
    private static final int BLANCO = 0xFFFFFF;

    private enum Tipo { TEXTO, CENTRO, ENTERO, MONTO, NETO, FECHA, PORCENTAJE, BARRA }

    // ======================================================================
    //  REPORTE DE VENTAS
    // ======================================================================

    public byte[] ventasExcel(ReporteVentasDTO r) {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Estilos e = new Estilos(wb);
            String subtitulo = r.getPeriodo().getEtiqueta() + "   |   Del " + r.getDesde().format(FECHA)
                    + " al " + r.getHasta().format(FECHA) + "   |   Generado el " + LocalDateTime.now().format(FECHA_HORA);

            // ----- Hoja "Resumen": tarjetas (los gráficos se agregan al final, cuando ya existen los datos) -----
            XSSFSheet resumen = wb.createSheet("Resumen");
            banner(resumen, e, "REPORTE DE VENTAS  ·  Ferretería Christopher", subtitulo, 6);
            anchos(resumen, 20, 20, 20, 20, 20, 20);
            int f = 4;
            tarjetaMonto(resumen, e, f, 0, "TOTAL VENDIDO", r.getTotalVendido(), e.kpiMonto);
            tarjetaNumero(resumen, e, f, 2, "CANTIDAD DE VENTAS", r.getCantidadVentas(), e.kpiEntero);
            tarjetaMonto(resumen, e, f, 4, "TICKET PROMEDIO", r.getTicketPromedio(), e.kpiMonto);
            f += 3;
            tarjetaNumero(resumen, e, f, 0, "VENTAS ANULADAS", r.getCantidadAnuladas(), e.kpiAlerta);
            tarjetaTexto(resumen, e, f, 2, "DESDE", r.getDesde().format(FECHA));
            tarjetaTexto(resumen, e, f, 4, "HASTA", r.getHasta().format(FECHA));
            f += 3;
            nota(resumen, e, f, 6, "Las ventas ANULADAS no se incluyen en los totales ni en los rankings.");

            // ----- Hoja "Por vendedor": ranking y comparación (solo si hay datos: lo llena el ADMIN) -----
            List<VentaPorVendedorDTO> vendedores = new ArrayList<>(r.getVentasPorVendedor());
            vendedores.sort(Comparator.comparing(VentaPorVendedorDTO::getTotal).reversed());
            XSSFSheet hojaVend = null;
            if (!vendedores.isEmpty()) {
                String[] cols = {"Puesto", "Vendedor", "Cantidad de ventas", "Total vendido", "Ticket promedio",
                        "% participación", "Comparación"};
                hojaVend = wb.createSheet("Por vendedor");
                int fila = abrirTabla(hojaVend, e, "RENDIMIENTO Y RANKING DE VENDEDORES", subtitulo, cols,
                        new int[]{10, 32, 19, 18, 18, 17, 28});
                int primera = fila;
                long sumaCantidad = 0;
                BigDecimal sumaTotal = BigDecimal.ZERO;
                BigDecimal mayor = BigDecimal.ZERO;
                for (VentaPorVendedorDTO v : vendedores) {
                    sumaTotal = sumaTotal.add(v.getTotal());
                    sumaCantidad += v.getCantidad();
                    if (v.getTotal().compareTo(mayor) > 0) {
                        mayor = v.getTotal();
                    }
                }
                int i = 0;
                for (VentaPorVendedorDTO v : vendedores) {
                    boolean z = i % 2 == 1;
                    Row row = hojaVend.createRow(fila++);
                    row.setHeightInPoints(20);
                    numero(row, 0, i + 1, i == 0 ? e.puestoOro : i == 1 ? e.puestoPlata : i == 2 ? e.puestoBronce
                            : e.dato(Tipo.CENTRO, z));
                    texto(row, 1, v.getVendedor(), e.dato(Tipo.TEXTO, z));
                    numero(row, 2, v.getCantidad(), e.dato(Tipo.ENTERO, z));
                    numero(row, 3, v.getTotal().doubleValue(), e.dato(Tipo.MONTO, z));
                    BigDecimal ticket = v.getCantidad() > 0
                            ? v.getTotal().divide(BigDecimal.valueOf(v.getCantidad()), 2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;
                    numero(row, 4, ticket.doubleValue(), e.dato(Tipo.MONTO, z));
                    double participacion = sumaTotal.signum() > 0
                            ? v.getTotal().doubleValue() / sumaTotal.doubleValue() : 0;
                    numero(row, 5, participacion, e.dato(Tipo.PORCENTAJE, z));
                    // barra de comparación: el mejor vendedor llena 20 bloques, los demás en proporción
                    int bloques = mayor.signum() > 0
                            ? (int) Math.round(v.getTotal().doubleValue() / mayor.doubleValue() * 20) : 0;
                    texto(row, 6, "█".repeat(Math.max(bloques, 0)), e.dato(Tipo.BARRA, z));
                    i++;
                }
                Row tot = hojaVend.createRow(fila);
                combinarTexto(hojaVend, fila, 0, 1, e.totalEtiqueta, "TOTAL");
                numero(tot, 2, sumaCantidad, e.totalEntero);
                numero(tot, 3, sumaTotal.doubleValue(), e.totalMonto);
                BigDecimal ticketGeneral = sumaCantidad > 0
                        ? sumaTotal.divide(BigDecimal.valueOf(sumaCantidad), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                numero(tot, 4, ticketGeneral.doubleValue(), e.totalMonto);
                numero(tot, 5, sumaTotal.signum() > 0 ? 1 : 0, e.totalPorcentaje);
                texto(tot, 6, "", e.totalEtiqueta);
                cerrarTabla(hojaVend, cols.length, primera - 1, fila - 1);
            }

            // ----- Hoja "Más vendidos" -----
            // Columnas: 0 N°, 1 Código, 2 Producto, 3 Categoría, 4 Unidades, 5 Monto, 6 % del total
            // (el gráfico de productos del Resumen lee la col. 2 como categoría y la col. 4 como valor)
            XSSFSheet hojaTop = wb.createSheet("Más vendidos");
            int nProd;
            {
                String[] cols = {"N°", "Código", "Producto", "Categoría", "Unidades", "Monto", "% del total"};
                int fila = abrirTabla(hojaTop, e, "PRODUCTOS MÁS VENDIDOS", subtitulo, cols,
                        new int[]{8, 14, 40, 22, 14, 18, 14});
                int primera = fila;
                long sumaUnidades = 0;
                BigDecimal sumaMonto = BigDecimal.ZERO;
                // Base del %: monto de TODOS los productos vendidos del periodo (solo EMITIDA), no solo del top
                BigDecimal montoGeneral = r.getMontoTotalProductos();
                int i = 0;
                for (ProductoVendidoDTO p : r.getProductosMasVendidos()) {
                    boolean z = i % 2 == 1;
                    Row row = hojaTop.createRow(fila++);
                    row.setHeightInPoints(20);
                    numero(row, 0, i + 1, i == 0 ? e.puestoOro : i == 1 ? e.puestoPlata : i == 2 ? e.puestoBronce
                            : e.dato(Tipo.CENTRO, z));
                    texto(row, 1, p.getCodigo(), e.dato(Tipo.CENTRO, z));
                    texto(row, 2, p.getNombre(), e.dato(Tipo.TEXTO, z));
                    texto(row, 3, p.getCategoria(), e.dato(Tipo.TEXTO, z));
                    numero(row, 4, p.getUnidades(), e.dato(Tipo.ENTERO, z));
                    numero(row, 5, p.getMonto().doubleValue(), e.dato(Tipo.MONTO, z));
                    double porcentaje = montoGeneral.signum() > 0
                            ? p.getMonto().doubleValue() / montoGeneral.doubleValue() : 0;
                    numero(row, 6, porcentaje, e.dato(Tipo.PORCENTAJE, z));
                    sumaUnidades += p.getUnidades();
                    sumaMonto = sumaMonto.add(p.getMonto());
                    i++;
                }
                nProd = i;
                if (i == 0) {
                    vacio(hojaTop, e, fila++, cols.length);
                } else {
                    // Si el ranking no cubre todos los productos vendidos, el total es el del ranking (y su % < 100)
                    boolean cubreTodo = sumaMonto.compareTo(montoGeneral) >= 0;
                    Row tot = hojaTop.createRow(fila);
                    combinarTexto(hojaTop, fila, 0, 3, e.totalEtiqueta, cubreTodo ? "TOTAL" : "TOTAL DEL RANKING (top " + i + ")");
                    numero(tot, 4, sumaUnidades, e.totalEntero);
                    numero(tot, 5, sumaMonto.doubleValue(), e.totalMonto);
                    numero(tot, 6, montoGeneral.signum() > 0 ? sumaMonto.doubleValue() / montoGeneral.doubleValue() : 0,
                            e.totalPorcentaje);
                    nota(hojaTop, e, fila + 2, cols.length,
                            "Ranking de los " + i + " productos con más unidades vendidas. El % del total se calcula sobre el monto de todos los "
                            + "productos vendidos en el periodo (S/ " + String.format(java.util.Locale.US, "%,.2f", montoGeneral)
                            + "). Las ventas ANULADAS no se incluyen.");
                }
                cerrarTabla(hojaTop, cols.length, primera - 1, i == 0 ? primera - 1 : fila - 1);
            }

            // ----- Hoja "Listado de ventas" -----
            // No hay método de pago en el modelo Venta, por eso no se incluye esa columna.
            {
                String[] cols = {"N°", "Fecha", "Cliente", "Comprobante", "Vendedor", "Ítems", "Total", "Estado"};
                Sheet hoja = wb.createSheet("Listado de ventas");
                int fila = abrirTabla(hoja, e, "LISTADO DE VENTAS", subtitulo, cols, new int[]{9, 19, 34, 16, 30, 10, 16, 15});
                int primera = fila;
                BigDecimal sumaVigentes = BigDecimal.ZERO;
                long sumaItems = 0;
                int i = 0;
                for (Venta v : r.getVentas()) {
                    boolean z = i++ % 2 == 1;
                    Row row = hoja.createRow(fila++);
                    long items = r.getItemsPorVenta().getOrDefault(v.getId(), 0L);
                    numero(row, 0, v.getId(), e.dato(Tipo.CENTRO, z));
                    fecha(row, 1, v.getFecha(), e.dato(Tipo.FECHA, z));
                    texto(row, 2, v.getNombreCliente(), e.dato(Tipo.TEXTO, z));
                    texto(row, 3, v.getTipoComprobante(), e.dato(Tipo.CENTRO, z));
                    texto(row, 4, v.getUsuario().getNombreCompleto(), e.dato(Tipo.TEXTO, z));
                    numero(row, 5, items, e.dato(Tipo.ENTERO, z));
                    numero(row, 6, v.getTotal().doubleValue(), e.dato(Tipo.MONTO, z));
                    texto(row, 7, v.getEstado(), v.isAnulada() ? e.estadoError : e.estadoOk);
                    if (!v.isAnulada()) {
                        sumaVigentes = sumaVigentes.add(v.getTotal());
                        sumaItems += items;
                    }
                }
                if (i == 0) {
                    vacio(hoja, e, fila++, cols.length);
                } else {
                    Row tot = hoja.createRow(fila);
                    combinarTexto(hoja, fila, 0, 4, e.totalEtiqueta, "TOTAL VENDIDO (sin anuladas)");
                    numero(tot, 5, sumaItems, e.totalEntero);
                    numero(tot, 6, sumaVigentes.doubleValue(), e.totalMonto);
                    texto(tot, 7, "", e.totalEtiqueta);
                }
                cerrarTabla(hoja, cols.length, primera - 1, i == 0 ? primera - 1 : fila - 1);
            }

            // ----- Gráficos de la hoja "Resumen" (leen los datos de las otras hojas) -----
            XSSFDrawing dibujo = resumen.createDrawingPatriarch();
            int fg = 12;
            boolean hayVend = hojaVend != null;
            boolean hayProd = nProd > 0;
            if (hayVend && hayProd) {
                graficoBarras(dibujo, "Ventas por vendedor (S/)", hojaVend, 1, 3, 5, 4 + vendedores.size(),
                        0, fg, 3, fg + 17, AZUL);
                graficoBarras(dibujo, "Productos más vendidos (unidades)", hojaTop, 2, 4, 5, 4 + nProd,
                        3, fg, 6, fg + 17, AMARILLO);
                fg += 18;
            } else if (hayVend) {
                graficoBarras(dibujo, "Ventas por vendedor (S/)", hojaVend, 1, 3, 5, 4 + vendedores.size(),
                        0, fg, 6, fg + 17, AZUL);
                fg += 18;
            } else if (hayProd) {
                graficoBarras(dibujo, "Productos más vendidos (unidades)", hojaTop, 2, 4, 5, 4 + nProd,
                        0, fg, 6, fg + 17, AMARILLO);
                fg += 18;
            }

            // Tabla + gráfico circular: ventas emitidas vs. anuladas
            long emitidas = r.getCantidadVentas();
            long anuladas = r.getCantidadAnuladas();
            long totalEstados = emitidas + anuladas;
            Row th = filaDe(resumen, fg + 2);
            th.setHeightInPoints(24);
            texto(th, 3, "Estado", e.encabezado);
            texto(th, 4, "Cantidad", e.encabezado);
            texto(th, 5, "% del total", e.encabezado);
            Row r1 = filaDe(resumen, fg + 3);
            texto(r1, 3, "Emitidas", e.dato(Tipo.TEXTO, false));
            numero(r1, 4, emitidas, e.dato(Tipo.ENTERO, false));
            numero(r1, 5, totalEstados > 0 ? (double) emitidas / totalEstados : 0, e.dato(Tipo.PORCENTAJE, false));
            Row r2 = filaDe(resumen, fg + 4);
            texto(r2, 3, "Anuladas", e.dato(Tipo.TEXTO, true));
            numero(r2, 4, anuladas, e.dato(Tipo.ENTERO, true));
            numero(r2, 5, totalEstados > 0 ? (double) anuladas / totalEstados : 0, e.dato(Tipo.PORCENTAJE, true));
            Row r3 = filaDe(resumen, fg + 5);
            texto(r3, 3, "TOTAL", e.totalEtiqueta);
            numero(r3, 4, totalEstados, e.totalEntero);
            numero(r3, 5, totalEstados > 0 ? 1 : 0, e.totalPorcentaje);
            if (totalEstados > 0) {
                graficoTorta(dibujo, "Ventas emitidas vs. anuladas", resumen, 3, 4, fg + 3, fg + 4, 0, fg, 3, fg + 17);
            }

            return aBytes(wb);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el Excel de ventas", ex);
        }
    }

    // ======================================================================
    //  REPORTE DE STOCK
    // ======================================================================
    // Misma estructura que el reporte de ventas:
    //   Resumen (tarjetas + 3 gráficos) | Por categoría (ranking) | Stock bajo | Stock actual | Movimientos
    // Los gráficos del Resumen leen los datos de las otras hojas por posición:
    //   - "Por categoría":  col. 1 = categoría, col. 3 = unidades en stock          (filas 5 en adelante)
    //   - "Movimientos":    col. 2 = producto, col. 4 = entradas, col. 5 = salidas  (filas 5 en adelante)
    //   - Resumen:          tabla de estados (OK / Stock bajo / Sin stock) para el gráfico circular

    private static final int TOP_GRAFICO = 10;

    public byte[] stockExcel(ReporteStockDTO r) {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Estilos e = new Estilos(wb);
            String subtitulo = "Movimientos: " + r.getPeriodo().getEtiqueta() + " (del " + r.getDesde().format(FECHA)
                    + " al " + r.getHasta().format(FECHA) + ")   |   Generado el " + LocalDateTime.now().format(FECHA_HORA);

            // ----- Hoja "Resumen": tarjetas (los gráficos se agregan al final, cuando ya existen los datos) -----
            XSSFSheet resumen = wb.createSheet("Resumen");
            banner(resumen, e, "REPORTE DE STOCK  ·  Ferretería Christopher", subtitulo, 6);
            anchos(resumen, 20, 20, 20, 20, 20, 20);
            int f = 4;
            tarjetaNumero(resumen, e, f, 0, "PRODUCTOS ACTIVOS", r.getTotalProductos(), e.kpiEntero);
            tarjetaNumero(resumen, e, f, 2, "UNIDADES EN STOCK", r.getUnidadesEnStock(), e.kpiEntero);
            tarjetaNumero(resumen, e, f, 4, "CON STOCK BAJO", r.getCantidadStockBajo(), e.kpiAlerta);
            f += 3;
            tarjetaNumero(resumen, e, f, 0, "SIN STOCK", r.getCantidadSinStock(), e.kpiAlerta);
            tarjetaNumero(resumen, e, f, 2, "ENTRADAS DEL PERIODO", r.getTotalEntradas(), e.kpiEntero);
            tarjetaNumero(resumen, e, f, 4, "SALIDAS DEL PERIODO", r.getTotalSalidas(), e.kpiEntero);
            f += 3;
            nota(resumen, e, f, 6, "Entradas = compras REGISTRADA; salidas = ventas EMITIDA. Las ANULADAS no se cuentan. "
                    + "Stock bajo = stock menor o igual al stock mínimo (incluye los productos sin stock).");

            // ----- Hoja "Por categoría": ranking de categorías por unidades en stock -----
            List<CategoriaStock> categorias = agruparPorCategoria(r.getStockActual());
            XSSFSheet hojaCat = null;
            if (!categorias.isEmpty()) {
                String[] cols = {"Puesto", "Categoría", "Productos", "Unidades en stock", "% del stock",
                        "Con stock bajo", "Sin stock", "Comparación"};
                hojaCat = wb.createSheet("Por categoría");
                int fila = abrirTabla(hojaCat, e, "STOCK POR CATEGORÍA", subtitulo, cols,
                        new int[]{10, 30, 14, 19, 15, 17, 14, 28});
                int primera = fila;
                long sumaProductos = 0;
                long sumaUnidades = 0;
                long sumaBajos = 0;
                long sumaSin = 0;
                long mayor = 0;
                for (CategoriaStock c : categorias) {
                    sumaProductos += c.productos;
                    sumaUnidades += c.unidades;
                    sumaBajos += c.bajos;
                    sumaSin += c.sinStock;
                    mayor = Math.max(mayor, c.unidades);
                }
                int i = 0;
                for (CategoriaStock c : categorias) {
                    boolean z = i % 2 == 1;
                    Row row = hojaCat.createRow(fila++);
                    row.setHeightInPoints(20);
                    numero(row, 0, i + 1, estiloPuesto(e, i, z));
                    texto(row, 1, c.nombre, e.dato(Tipo.TEXTO, z));
                    numero(row, 2, c.productos, e.dato(Tipo.ENTERO, z));
                    numero(row, 3, c.unidades, e.dato(Tipo.ENTERO, z));
                    numero(row, 4, sumaUnidades > 0 ? (double) c.unidades / sumaUnidades : 0, e.dato(Tipo.PORCENTAJE, z));
                    numero(row, 5, c.bajos, e.dato(Tipo.ENTERO, z));
                    numero(row, 6, c.sinStock, e.dato(Tipo.ENTERO, z));
                    // barra de comparación: la categoría con más stock llena 20 bloques, las demás en proporción
                    int bloques = mayor > 0 ? (int) Math.round((double) c.unidades / mayor * 20) : 0;
                    texto(row, 7, "█".repeat(Math.max(bloques, 0)), e.dato(Tipo.BARRA, z));
                    i++;
                }
                Row tot = hojaCat.createRow(fila);
                combinarTexto(hojaCat, fila, 0, 1, e.totalEtiqueta, "TOTAL");
                numero(tot, 2, sumaProductos, e.totalEntero);
                numero(tot, 3, sumaUnidades, e.totalEntero);
                numero(tot, 4, sumaUnidades > 0 ? 1 : 0, e.totalPorcentaje);
                numero(tot, 5, sumaBajos, e.totalEntero);
                numero(tot, 6, sumaSin, e.totalEntero);
                texto(tot, 7, "", e.totalEtiqueta);
                nota(hojaCat, e, fila + 2, cols.length,
                        "Productos activos agrupados por categoría y ordenados por unidades en stock. "
                        + "\"Con stock bajo\" incluye los productos sin stock.");
                cerrarTabla(hojaCat, cols.length, primera - 1, fila - 1);
            }

            hojaStockBajo(wb, e, subtitulo, r.getStockBajo());
            hojaStockActual(wb, e, subtitulo, r.getStockActual());

            // ----- Hoja "Movimientos" -----
            // Columnas: 0 N°, 1 Código, 2 Producto, 3 Unidad, 4 Entradas, 5 Salidas, 6 Neto, 7 Total movido
            // (el gráfico del Resumen lee la col. 2 como categoría y las col. 4 y 5 como valores)
            String[] colsMov = {"N°", "Código", "Producto", "Unidad", "Entradas", "Salidas", "Neto", "Total movido"};
            XSSFSheet mov = wb.createSheet("Movimientos");
            int fila = abrirTabla(mov, e, "MOVIMIENTO DEL PERIODO", subtitulo, colsMov,
                    new int[]{8, 14, 44, 12, 13, 13, 13, 16});
            int primera = fila;
            int nMov = 0;
            for (MovimientoStockDTO m : r.getMovimientos()) {
                boolean z = nMov % 2 == 1;
                Row row = mov.createRow(fila++);
                row.setHeightInPoints(20);
                numero(row, 0, nMov + 1, estiloPuesto(e, nMov, z));
                texto(row, 1, m.getCodigo(), e.dato(Tipo.CENTRO, z));
                texto(row, 2, m.getNombre(), e.dato(Tipo.TEXTO, z));
                texto(row, 3, m.getUnidad(), e.dato(Tipo.CENTRO, z));
                numero(row, 4, m.getEntradas(), e.dato(Tipo.ENTERO, z));
                numero(row, 5, m.getSalidas(), e.dato(Tipo.ENTERO, z));
                numero(row, 6, m.getNeto(), e.dato(Tipo.NETO, z));
                numero(row, 7, m.getTotalMovido(), e.dato(Tipo.ENTERO, z));
                nMov++;
            }
            if (nMov == 0) {
                vacioConMensaje(mov, e, fila++, colsMov.length, "No hubo entradas ni salidas de stock en este periodo");
            } else {
                Row tot = mov.createRow(fila);
                combinarTexto(mov, fila, 0, 3, e.totalEtiqueta, "TOTAL");
                numero(tot, 4, r.getTotalEntradas(), e.totalEntero);
                numero(tot, 5, r.getTotalSalidas(), e.totalEntero);
                numero(tot, 6, r.getTotalEntradas() - r.getTotalSalidas(), e.totalEntero);
                numero(tot, 7, r.getTotalEntradas() + r.getTotalSalidas(), e.totalEntero);
                nota(mov, e, fila + 2, colsMov.length,
                        "Ordenado por unidades movidas (entradas + salidas). Entradas = compras REGISTRADA; "
                        + "salidas = ventas EMITIDA. Las ANULADAS no se cuentan.");
            }
            cerrarTabla(mov, colsMov.length, primera - 1, nMov == 0 ? primera - 1 : fila - 1);

            // ----- Gráficos de la hoja "Resumen" (leen los datos de las otras hojas) -----
            XSSFDrawing dibujo = resumen.createDrawingPatriarch();
            int fg = 12;
            int nCatGraf = Math.min(categorias.size(), TOP_GRAFICO);
            int nMovGraf = Math.min(nMov, TOP_GRAFICO);
            boolean hayCat = hojaCat != null && nCatGraf > 0;
            boolean hayMov = nMovGraf > 0;
            if (hayCat && hayMov) {
                graficoBarras(dibujo, "Stock por categoría (unidades)", hojaCat, 1, 3, 5, 4 + nCatGraf,
                        0, fg, 3, fg + 17, AZUL);
                graficoEntradasSalidas(dibujo, "Productos con más movimiento (unidades)", mov, 2, 4, 5, 5, 4 + nMovGraf,
                        3, fg, 6, fg + 17);
                fg += 18;
            } else if (hayCat) {
                graficoBarras(dibujo, "Stock por categoría (unidades)", hojaCat, 1, 3, 5, 4 + nCatGraf,
                        0, fg, 6, fg + 17, AZUL);
                fg += 18;
            } else if (hayMov) {
                graficoEntradasSalidas(dibujo, "Productos con más movimiento (unidades)", mov, 2, 4, 5, 5, 4 + nMovGraf,
                        0, fg, 6, fg + 17);
                fg += 18;
            }

            // Tabla + gráfico circular: estado del inventario (OK / stock bajo / sin stock; los tres son excluyentes)
            long total = r.getTotalProductos();
            long sinStock = r.getCantidadSinStock();
            long bajoConStock = Math.max(0, r.getCantidadStockBajo() - sinStock);
            long enOrden = Math.max(0, total - r.getCantidadStockBajo());
            long totalEstados = enOrden + bajoConStock + sinStock;
            Row th = filaDe(resumen, fg + 2);
            th.setHeightInPoints(24);
            texto(th, 3, "Estado", e.encabezado);
            texto(th, 4, "Productos", e.encabezado);
            texto(th, 5, "% del total", e.encabezado);
            String[] nombresEstado = {"OK", "Stock bajo", "Sin stock"};
            long[] cantidades = {enOrden, bajoConStock, sinStock};
            for (int k = 0; k < 3; k++) {
                boolean z = k % 2 == 1;
                Row rk = filaDe(resumen, fg + 3 + k);
                texto(rk, 3, nombresEstado[k], e.dato(Tipo.TEXTO, z));
                numero(rk, 4, cantidades[k], e.dato(Tipo.ENTERO, z));
                numero(rk, 5, totalEstados > 0 ? (double) cantidades[k] / totalEstados : 0, e.dato(Tipo.PORCENTAJE, z));
            }
            Row rt = filaDe(resumen, fg + 6);
            texto(rt, 3, "TOTAL", e.totalEtiqueta);
            numero(rt, 4, totalEstados, e.totalEntero);
            numero(rt, 5, totalEstados > 0 ? 1 : 0, e.totalPorcentaje);
            if (totalEstados > 0) {
                graficoTorta(dibujo, "Estado del inventario", "Productos", resumen, 3, 4, fg + 3, fg + 5, 0, fg, 3, fg + 17);
            }

            return aBytes(wb);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el Excel de stock", ex);
        }
    }

    /** Hoja "Stock bajo": productos con stock <= mínimo, los más críticos primero (ya vienen ordenados por stock). */
    private void hojaStockBajo(XSSFWorkbook wb, Estilos e, String subtitulo, List<Producto> productos) {
        String[] cols = {"N°", "Código", "Producto", "Categoría", "Unidad", "Stock", "Stock mínimo", "Faltante",
                "Estado", "Nivel vs. mínimo"};
        Sheet hoja = wb.createSheet("Stock bajo");
        int fila = abrirTabla(hoja, e, "PRODUCTOS CON STOCK BAJO (stock <= stock mínimo)", subtitulo, cols,
                new int[]{8, 14, 42, 22, 11, 11, 15, 12, 15, 20});
        int primera = fila;
        long sumaStock = 0;
        long sumaMinimo = 0;
        long sumaFaltante = 0;
        int i = 0;
        for (Producto p : productos) {
            boolean z = i % 2 == 1;
            Row row = hoja.createRow(fila++);
            row.setHeightInPoints(20);
            int stock = stockDe(p);
            int minimo = p.getStockMinimo() != null ? p.getStockMinimo() : 0;
            int faltante = Math.max(0, minimo - stock);     // unidades que faltan para llegar al mínimo
            numero(row, 0, i + 1, e.dato(Tipo.CENTRO, z));
            texto(row, 1, p.getCodigo(), e.dato(Tipo.CENTRO, z));
            texto(row, 2, p.getNombre(), e.dato(Tipo.TEXTO, z));
            texto(row, 3, p.getCategoria().getNombre(), e.dato(Tipo.TEXTO, z));
            texto(row, 4, p.getUnidad(), e.dato(Tipo.CENTRO, z));
            numero(row, 5, stock, e.dato(Tipo.ENTERO, z));
            numero(row, 6, minimo, e.dato(Tipo.ENTERO, z));
            numero(row, 7, faltante, e.dato(Tipo.ENTERO, z));
            texto(row, 8, ReporteService.estadoStock(p), estiloEstado(e, p));
            // barra de nivel: 10 bloques = stock igual al mínimo; sin stock = barra vacía
            int bloques = minimo > 0 ? (int) Math.round(Math.min(1.0, (double) stock / minimo) * 10) : 0;
            texto(row, 9, "█".repeat(Math.max(bloques, 0)), e.dato(Tipo.BARRA, z));
            sumaStock += stock;
            sumaMinimo += minimo;
            sumaFaltante += faltante;
            i++;
        }
        if (i == 0) {
            vacioConMensaje(hoja, e, fila++, cols.length, "No hay productos con stock bajo");
        } else {
            Row tot = hoja.createRow(fila);
            combinarTexto(hoja, fila, 0, 4, e.totalEtiqueta, "TOTAL (" + i + " productos)");
            numero(tot, 5, sumaStock, e.totalEntero);
            numero(tot, 6, sumaMinimo, e.totalEntero);
            numero(tot, 7, sumaFaltante, e.totalEntero);
            texto(tot, 8, "", e.totalEtiqueta);
            texto(tot, 9, "", e.totalEtiqueta);
            nota(hoja, e, fila + 2, cols.length,
                    "Faltante = unidades que faltan para llegar al stock mínimo (0 si está justo en el mínimo). "
                    + "Orden: del producto con menos stock al que tiene más.");
        }
        cerrarTabla(hoja, cols.length, primera - 1, i == 0 ? primera - 1 : fila - 1);
    }

    /** Hoja "Stock actual": todos los productos activos con su participación en el stock total. */
    private void hojaStockActual(XSSFWorkbook wb, Estilos e, String subtitulo, List<Producto> productos) {
        String[] cols = {"N°", "Código", "Producto", "Categoría", "Unidad", "Stock", "Stock mínimo", "% del stock",
                "Estado"};
        Sheet hoja = wb.createSheet("Stock actual");
        int fila = abrirTabla(hoja, e, "STOCK ACTUAL (productos activos)", subtitulo, cols,
                new int[]{8, 14, 44, 22, 11, 11, 15, 13, 15});
        int primera = fila;
        long sumaStock = 0;
        long sumaMinimo = 0;
        for (Producto p : productos) {
            sumaStock += stockDe(p);
            sumaMinimo += p.getStockMinimo() != null ? p.getStockMinimo() : 0;
        }
        int i = 0;
        for (Producto p : productos) {
            boolean z = i % 2 == 1;
            Row row = hoja.createRow(fila++);
            row.setHeightInPoints(20);
            int stock = stockDe(p);
            numero(row, 0, i + 1, e.dato(Tipo.CENTRO, z));
            texto(row, 1, p.getCodigo(), e.dato(Tipo.CENTRO, z));
            texto(row, 2, p.getNombre(), e.dato(Tipo.TEXTO, z));
            texto(row, 3, p.getCategoria().getNombre(), e.dato(Tipo.TEXTO, z));
            texto(row, 4, p.getUnidad(), e.dato(Tipo.CENTRO, z));
            numero(row, 5, stock, e.dato(Tipo.ENTERO, z));
            numero(row, 6, p.getStockMinimo() != null ? p.getStockMinimo() : 0, e.dato(Tipo.ENTERO, z));
            numero(row, 7, sumaStock > 0 ? (double) stock / sumaStock : 0, e.dato(Tipo.PORCENTAJE, z));
            texto(row, 8, ReporteService.estadoStock(p), estiloEstado(e, p));
            i++;
        }
        if (i == 0) {
            vacioConMensaje(hoja, e, fila++, cols.length, "No hay productos activos");
        } else {
            Row tot = hoja.createRow(fila);
            combinarTexto(hoja, fila, 0, 4, e.totalEtiqueta, "TOTAL (" + i + " productos)");
            numero(tot, 5, sumaStock, e.totalEntero);
            numero(tot, 6, sumaMinimo, e.totalEntero);
            numero(tot, 7, sumaStock > 0 ? 1 : 0, e.totalPorcentaje);
            texto(tot, 8, "", e.totalEtiqueta);
        }
        cerrarTabla(hoja, cols.length, primera - 1, i == 0 ? primera - 1 : fila - 1);
    }

    // ---------- Apoyo del reporte de stock ----------

    /** Acumulado de una categoría (productos activos): cuántos hay, unidades, con stock bajo y sin stock. */
    private static final class CategoriaStock {
        final String nombre;
        long productos;
        long unidades;
        long bajos;      // stock <= mínimo (incluye los que están sin stock, igual que la tarjeta "CON STOCK BAJO")
        long sinStock;

        CategoriaStock(String nombre) {
            this.nombre = nombre;
        }
    }

    /** Agrupa los productos activos por categoría, de mayor a menor cantidad de unidades en stock. */
    private static List<CategoriaStock> agruparPorCategoria(List<Producto> productos) {
        Map<String, CategoriaStock> mapa = new LinkedHashMap<>();
        for (Producto p : productos) {
            CategoriaStock c = mapa.computeIfAbsent(p.getCategoria().getNombre(), CategoriaStock::new);
            c.productos++;
            c.unidades += stockDe(p);
            if (p.isStockBajo()) {
                c.bajos++;
            }
            if (stockDe(p) == 0) {
                c.sinStock++;
            }
        }
        List<CategoriaStock> lista = new ArrayList<>(mapa.values());
        lista.sort(Comparator.comparingLong((CategoriaStock c) -> c.unidades).reversed()
                .thenComparing(c -> c.nombre));
        return lista;
    }

    private static int stockDe(Producto p) {
        return p.getStock() != null ? p.getStock() : 0;
    }

    /** Estilo de la celda "Estado": verde OK, rojo SIN STOCK, ámbar STOCK BAJO. */
    private static CellStyle estiloEstado(Estilos e, Producto p) {
        String estado = ReporteService.estadoStock(p);
        return "OK".equals(estado) ? e.estadoOk : "SIN STOCK".equals(estado) ? e.estadoError : e.estadoAlerta;
    }

    /** Puestos 1, 2 y 3 en oro, plata y bronce (igual que en el reporte de ventas); el resto con fila normal. */
    private static CellStyle estiloPuesto(Estilos e, int indice, boolean zebra) {
        return indice == 0 ? e.puestoOro : indice == 1 ? e.puestoPlata : indice == 2 ? e.puestoBronce
                : e.dato(Tipo.CENTRO, zebra);
    }

    // ======================================================================
    //  Estructura de hojas
    // ======================================================================

    /** Banner superior: título azul, subtítulo azul con letras amarillas y una franja amarilla fina. */
    private static void banner(Sheet hoja, Estilos e, String titulo, String subtitulo, int columnas) {
        hoja.setDisplayGridlines(false);
        hoja.createRow(0).setHeightInPoints(38);
        combinarTexto(hoja, 0, 0, columnas - 1, e.banner, titulo);
        hoja.createRow(1).setHeightInPoints(22);
        combinarTexto(hoja, 1, 0, columnas - 1, e.subbanner, subtitulo);
        hoja.createRow(2).setHeightInPoints(5);
        combinarTexto(hoja, 2, 0, columnas - 1, e.franja, "");
        hoja.createRow(3).setHeightInPoints(12);
    }

    /** Dibuja banner + encabezado de columnas; devuelve la fila donde empiezan los datos. */
    private static int abrirTabla(Sheet hoja, Estilos e, String titulo, String subtitulo, String[] cols, int[] anchos) {
        banner(hoja, e, titulo, subtitulo, cols.length);
        anchos(hoja, anchos);
        Row enc = hoja.createRow(4);
        enc.setHeightInPoints(26);
        for (int i = 0; i < cols.length; i++) {
            Cell c = enc.createCell(i);
            c.setCellValue(cols[i]);
            c.setCellStyle(e.encabezado);
        }
        hoja.createFreezePane(0, 5);   // banner + encabezado quedan fijos al bajar
        return 5;
    }

    /** Filtro automático sobre el encabezado y configuración de impresión (A4 horizontal, ancho ajustado). */
    private static void cerrarTabla(Sheet hoja, int columnas, int filaEncabezado, int ultimaFilaDatos) {
        if (ultimaFilaDatos > filaEncabezado) {
            hoja.setAutoFilter(new CellRangeAddress(filaEncabezado, ultimaFilaDatos, 0, columnas - 1));
        }
        hoja.setFitToPage(true);
        PrintSetup ps = hoja.getPrintSetup();
        ps.setLandscape(true);
        ps.setPaperSize(PrintSetup.A4_PAPERSIZE);
        ps.setFitWidth((short) 1);
        ps.setFitHeight((short) 0);
    }

    private static void vacio(Sheet hoja, Estilos e, int fila, int columnas) {
        hoja.createRow(fila).setHeightInPoints(26);
        combinarTexto(hoja, fila, 0, columnas - 1, e.vacio, "No hay datos para este periodo");
    }

    /** Igual que vacio(), pero con un mensaje propio (los reportes de stock no siempre hablan de "periodo"). */
    private static void vacioConMensaje(Sheet hoja, Estilos e, int fila, int columnas, String mensaje) {
        hoja.createRow(fila).setHeightInPoints(26);
        combinarTexto(hoja, fila, 0, columnas - 1, e.vacio, mensaje);
    }

    private static void nota(Sheet hoja, Estilos e, int fila, int columnas, String texto) {
        hoja.createRow(fila).setHeightInPoints(34);
        combinarTexto(hoja, fila, 0, columnas - 1, e.nota, texto);
    }

    // ---------- Tarjetas de totales (2 columnas de ancho) ----------

    private static void tarjetaMonto(Sheet hoja, Estilos e, int fila, int col, String etiqueta, BigDecimal valor,
                                     CellStyle estiloValor) {
        tarjeta(hoja, e, fila, col, etiqueta);
        combinarNumero(hoja, fila + 1, col, col + 1, estiloValor, valor == null ? 0 : valor.doubleValue());
    }

    private static void tarjetaNumero(Sheet hoja, Estilos e, int fila, int col, String etiqueta, long valor,
                                      CellStyle estiloValor) {
        tarjeta(hoja, e, fila, col, etiqueta);
        combinarNumero(hoja, fila + 1, col, col + 1, estiloValor, valor);
    }

    private static void tarjetaTexto(Sheet hoja, Estilos e, int fila, int col, String etiqueta, String valor) {
        tarjeta(hoja, e, fila, col, etiqueta);
        combinarTexto(hoja, fila + 1, col, col + 1, e.kpiTexto, valor);
    }

    private static void tarjeta(Sheet hoja, Estilos e, int fila, int col, String etiqueta) {
        if (hoja.getRow(fila) == null) {
            hoja.createRow(fila).setHeightInPoints(22);
        }
        if (hoja.getRow(fila + 1) == null) {
            hoja.createRow(fila + 1).setHeightInPoints(40);
        }
        combinarTexto(hoja, fila, col, col + 1, e.kpiEtiqueta, etiqueta);
        if (hoja.getRow(fila + 2) == null) {
            hoja.createRow(fila + 2).setHeightInPoints(12);   // espacio entre filas de tarjetas
        }
    }

    // ======================================================================
    //  Gráficos (gráficos reales de Excel: se pueden editar y se actualizan con los datos)
    // ======================================================================

    private static Row filaDe(Sheet hoja, int indice) {
        Row row = hoja.getRow(indice);
        return row != null ? row : hoja.createRow(indice);
    }

    /** Gráfico de barras horizontales; lee categorías y valores de otra hoja (filas indicadas, base 0). */
    private static void graficoBarras(XSSFDrawing dibujo, String titulo, XSSFSheet datos, int colCategoria,
                                      int colValor, int filaIni, int filaFin,
                                      int c1, int f1, int c2, int f2, int rgb) {
        XSSFClientAnchor ancla = dibujo.createAnchor(0, 0, 0, 0, c1, f1, c2, f2);
        XSSFChart grafico = dibujo.createChart(ancla);
        grafico.setTitleText(titulo);
        grafico.setTitleOverlay(false);

        XDDFCategoryAxis ejeCat = grafico.createCategoryAxis(AxisPosition.LEFT);
        XDDFValueAxis ejeVal = grafico.createValueAxis(AxisPosition.BOTTOM);
        ejeCat.setOrientation(AxisOrientation.MAX_MIN);   // el primer puesto queda arriba
        ejeVal.setCrosses(AxisCrosses.MAX);                // y el eje de valores abajo

        XDDFDataSource<String> categorias = XDDFDataSourcesFactory.fromStringCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colCategoria, colCategoria));
        XDDFNumericalDataSource<Double> valores = XDDFDataSourcesFactory.fromNumericCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colValor, colValor));

        XDDFBarChartData barras = (XDDFBarChartData) grafico.createData(ChartTypes.BAR, ejeCat, ejeVal);
        barras.setBarDirection(BarDirection.BAR);
        barras.setVaryColors(false);
        XDDFChartData.Series serie = barras.addSeries(categorias, valores);
        serie.setTitle("Serie", new CellReference(datos.getSheetName(), filaIni - 1, colValor, true, true));
        grafico.plot(barras);

        XDDFSolidFillProperties relleno = new XDDFSolidFillProperties(
                XDDFColor.from(new byte[]{(byte) (rgb >> 16), (byte) (rgb >> 8), (byte) rgb}));
        XDDFShapeProperties propiedades = serie.getShapeProperties();
        if (propiedades == null) {
            propiedades = new XDDFShapeProperties();
        }
        propiedades.setFillProperties(relleno);
        serie.setShapeProperties(propiedades);
    }

    /** Barras horizontales agrupadas con dos series (entradas y salidas) y leyenda abajo; lee los datos de otra hoja. */
    private static void graficoEntradasSalidas(XSSFDrawing dibujo, String titulo, XSSFSheet datos, int colCategoria,
                                               int colEntradas, int colSalidas, int filaIni, int filaFin,
                                               int c1, int f1, int c2, int f2) {
        XSSFClientAnchor ancla = dibujo.createAnchor(0, 0, 0, 0, c1, f1, c2, f2);
        XSSFChart grafico = dibujo.createChart(ancla);
        grafico.setTitleText(titulo);
        grafico.setTitleOverlay(false);
        XDDFChartLegend leyenda = grafico.getOrAddLegend();
        leyenda.setPosition(LegendPosition.BOTTOM);

        XDDFCategoryAxis ejeCat = grafico.createCategoryAxis(AxisPosition.LEFT);
        XDDFValueAxis ejeVal = grafico.createValueAxis(AxisPosition.BOTTOM);
        ejeCat.setOrientation(AxisOrientation.MAX_MIN);   // el producto con más movimiento queda arriba
        ejeVal.setCrosses(AxisCrosses.MAX);                // y el eje de valores abajo

        XDDFDataSource<String> categorias = XDDFDataSourcesFactory.fromStringCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colCategoria, colCategoria));
        XDDFNumericalDataSource<Double> entradas = XDDFDataSourcesFactory.fromNumericCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colEntradas, colEntradas));
        XDDFNumericalDataSource<Double> salidas = XDDFDataSourcesFactory.fromNumericCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colSalidas, colSalidas));

        XDDFBarChartData barras = (XDDFBarChartData) grafico.createData(ChartTypes.BAR, ejeCat, ejeVal);
        barras.setBarDirection(BarDirection.BAR);
        barras.setVaryColors(false);
        XDDFChartData.Series serieEntradas = barras.addSeries(categorias, entradas);
        serieEntradas.setTitle("Entradas", new CellReference(datos.getSheetName(), filaIni - 1, colEntradas, true, true));
        XDDFChartData.Series serieSalidas = barras.addSeries(categorias, salidas);
        serieSalidas.setTitle("Salidas", new CellReference(datos.getSheetName(), filaIni - 1, colSalidas, true, true));
        grafico.plot(barras);

        pintarSerie(serieEntradas, 0x198754);   // verde: entradas (igual que en la pantalla de stock)
        pintarSerie(serieSalidas, AMARILLO);    // amarillo del sistema: salidas
    }

    private static void pintarSerie(XDDFChartData.Series serie, int rgb) {
        XDDFSolidFillProperties relleno = new XDDFSolidFillProperties(
                XDDFColor.from(new byte[]{(byte) (rgb >> 16), (byte) (rgb >> 8), (byte) rgb}));
        XDDFShapeProperties propiedades = serie.getShapeProperties();
        if (propiedades == null) {
            propiedades = new XDDFShapeProperties();
        }
        propiedades.setFillProperties(relleno);
        serie.setShapeProperties(propiedades);
    }

    /** Gráfico circular con leyenda abajo (serie "Ventas", usado por el reporte de ventas). */
    private static void graficoTorta(XSSFDrawing dibujo, String titulo, XSSFSheet datos, int colCategoria,
                                     int colValor, int filaIni, int filaFin,
                                     int c1, int f1, int c2, int f2) {
        graficoTorta(dibujo, titulo, "Ventas", datos, colCategoria, colValor, filaIni, filaFin, c1, f1, c2, f2);
    }

    /** Gráfico circular con leyenda abajo; nombreSerie es el nombre de la serie de datos. */
    private static void graficoTorta(XSSFDrawing dibujo, String titulo, String nombreSerie, XSSFSheet datos,
                                     int colCategoria, int colValor, int filaIni, int filaFin,
                                     int c1, int f1, int c2, int f2) {
        XSSFClientAnchor ancla = dibujo.createAnchor(0, 0, 0, 0, c1, f1, c2, f2);
        XSSFChart grafico = dibujo.createChart(ancla);
        grafico.setTitleText(titulo);
        grafico.setTitleOverlay(false);
        XDDFChartLegend leyenda = grafico.getOrAddLegend();
        leyenda.setPosition(LegendPosition.BOTTOM);

        XDDFDataSource<String> categorias = XDDFDataSourcesFactory.fromStringCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colCategoria, colCategoria));
        XDDFNumericalDataSource<Double> valores = XDDFDataSourcesFactory.fromNumericCellRange(
                datos, new CellRangeAddress(filaIni, filaFin, colValor, colValor));

        XDDFPieChartData torta = (XDDFPieChartData) grafico.createData(ChartTypes.PIE, null, null);
        torta.setVaryColors(true);
        XDDFChartData.Series serie = torta.addSeries(categorias, valores);
        serie.setTitle(nombreSerie, new CellReference(datos.getSheetName(), filaIni - 1, colValor, true, true));
        grafico.plot(torta);
    }

    // ======================================================================
    //  Celdas
    // ======================================================================

    private static void combinarTexto(Sheet hoja, int fila, int c1, int c2, CellStyle estilo, String valor) {
        Row row = hoja.getRow(fila) != null ? hoja.getRow(fila) : hoja.createRow(fila);
        for (int c = c1; c <= c2; c++) {
            row.createCell(c).setCellStyle(estilo);
        }
        row.getCell(c1).setCellValue(valor == null ? "" : valor);
        if (c2 > c1) {
            hoja.addMergedRegion(new CellRangeAddress(fila, fila, c1, c2));
        }
    }

    private static void combinarNumero(Sheet hoja, int fila, int c1, int c2, CellStyle estilo, double valor) {
        Row row = hoja.getRow(fila) != null ? hoja.getRow(fila) : hoja.createRow(fila);
        for (int c = c1; c <= c2; c++) {
            row.createCell(c).setCellStyle(estilo);
        }
        row.getCell(c1).setCellValue(valor);
        if (c2 > c1) {
            hoja.addMergedRegion(new CellRangeAddress(fila, fila, c1, c2));
        }
    }

    private static void texto(Row row, int col, String valor, CellStyle estilo) {
        Cell c = row.createCell(col);
        c.setCellValue(valor == null ? "" : valor);
        c.setCellStyle(estilo);
    }

    private static void numero(Row row, int col, double valor, CellStyle estilo) {
        Cell c = row.createCell(col);
        c.setCellValue(valor);
        c.setCellStyle(estilo);
    }

    private static void fecha(Row row, int col, LocalDateTime valor, CellStyle estilo) {
        Cell c = row.createCell(col);
        if (valor != null) {
            c.setCellValue(valor);
        }
        c.setCellStyle(estilo);
    }

    /** Ancho fijo por columna (en caracteres); evita autoSizeColumn, que depende de las fuentes del servidor. */
    private static void anchos(Sheet hoja, int... caracteres) {
        for (int i = 0; i < caracteres.length; i++) {
            hoja.setColumnWidth(i, caracteres[i] * 256);
        }
    }

    private static byte[] aBytes(XSSFWorkbook wb) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        return out.toByteArray();
    }

    // ======================================================================
    //  Estilos del libro
    // ======================================================================

    private static final class Estilos {
        private final XSSFWorkbook wb;
        private final Map<String, XSSFCellStyle> cache = new HashMap<>();

        final XSSFCellStyle banner;
        final XSSFCellStyle subbanner;
        final XSSFCellStyle franja;
        final XSSFCellStyle encabezado;
        final XSSFCellStyle kpiEtiqueta;
        final XSSFCellStyle kpiEntero;
        final XSSFCellStyle kpiMonto;
        final XSSFCellStyle kpiAlerta;
        final XSSFCellStyle kpiTexto;
        final XSSFCellStyle nota;
        final XSSFCellStyle vacio;
        final XSSFCellStyle totalEtiqueta;
        final XSSFCellStyle totalEntero;
        final XSSFCellStyle totalMonto;
        final XSSFCellStyle totalPorcentaje;
        final XSSFCellStyle puestoOro;
        final XSSFCellStyle puestoPlata;
        final XSSFCellStyle puestoBronce;
        final XSSFCellStyle estadoOk;
        final XSSFCellStyle estadoAlerta;
        final XSSFCellStyle estadoError;

        Estilos(XSSFWorkbook wb) {
            this.wb = wb;
            banner = crear(fuente(true, 18, BLANCO, false), AZUL, HorizontalAlignment.LEFT, null, false, false, 1);
            subbanner = crear(fuente(false, 10, AMARILLO, false), AZUL, HorizontalAlignment.LEFT, null, false, false, 1);
            franja = crear(fuente(false, 2, AMARILLO, false), AMARILLO, HorizontalAlignment.LEFT, null, false, false, 0);
            encabezado = crear(fuente(true, 11, BLANCO, false), AZUL, HorizontalAlignment.CENTER, null, true, false, 0);

            kpiEtiqueta = crear(fuente(true, 9, GRIS_TEXTO, false), GRIS_ZEBRA, HorizontalAlignment.CENTER, null, false, false, 0);
            kpiEntero = crear(fuente(true, 22, AZUL, false), GRIS_ZEBRA, HorizontalAlignment.CENTER, "#,##0", false, false, 0);
            kpiMonto = crear(fuente(true, 22, AZUL, false), GRIS_ZEBRA, HorizontalAlignment.CENTER, "\"S/\" #,##0.00", false, false, 0);
            kpiAlerta = crear(fuente(true, 22, 0xB42318, false), GRIS_ZEBRA, HorizontalAlignment.CENTER, "#,##0", false, false, 0);
            kpiTexto = crear(fuente(true, 16, AZUL, false), GRIS_ZEBRA, HorizontalAlignment.CENTER, null, false, false, 0);

            nota = crear(fuente(false, 10, GRIS_TEXTO, true), null, HorizontalAlignment.LEFT, null, false, true, 1);
            vacio = crear(fuente(false, 11, GRIS_TEXTO, true), GRIS_ZEBRA, HorizontalAlignment.CENTER, null, true, false, 0);

            totalEtiqueta = crear(fuente(true, 11, AZUL, false), AMARILLO_CLARO, HorizontalAlignment.RIGHT, null, true, false, 0);
            totalEntero = crear(fuente(true, 11, AZUL, false), AMARILLO_CLARO, HorizontalAlignment.RIGHT, "#,##0", true, false, 0);
            totalMonto = crear(fuente(true, 11, AZUL, false), AMARILLO_CLARO, HorizontalAlignment.RIGHT, "\"S/\" #,##0.00", true, false, 0);

            totalPorcentaje = crear(fuente(true, 11, AZUL, false), AMARILLO_CLARO, HorizontalAlignment.RIGHT, "0.0%", true, false, 0);
            puestoOro = crear(fuente(true, 11, AZUL, false), AMARILLO, HorizontalAlignment.CENTER, null, true, false, 0);
            puestoPlata = crear(fuente(true, 11, AZUL, false), 0xD0D5DD, HorizontalAlignment.CENTER, null, true, false, 0);
            puestoBronce = crear(fuente(true, 11, AZUL, false), 0xE8C39E, HorizontalAlignment.CENTER, null, true, false, 0);

            estadoOk = crear(fuente(true, 10, 0x067647, false), 0xDCFAE6, HorizontalAlignment.CENTER, null, true, false, 0);
            estadoAlerta = crear(fuente(true, 10, 0xB54708, false), 0xFEF0C7, HorizontalAlignment.CENTER, null, true, false, 0);
            estadoError = crear(fuente(true, 10, 0xB42318, false), 0xFEE4E2, HorizontalAlignment.CENTER, null, true, false, 0);
        }

        /** Estilo de celda de datos (con o sin fondo alterno). */
        XSSFCellStyle dato(Tipo tipo, boolean zebra) {
            String clave = tipo + "-" + zebra;
            return cache.computeIfAbsent(clave, k -> {
                HorizontalAlignment h = switch (tipo) {
                    case TEXTO, BARRA -> HorizontalAlignment.LEFT;
                    case CENTRO, FECHA -> HorizontalAlignment.CENTER;
                    default -> HorizontalAlignment.RIGHT;
                };
                String formato = switch (tipo) {
                    case ENTERO -> "#,##0";
                    case MONTO -> "\"S/\" #,##0.00";
                    case NETO -> "#,##0;[Red]-#,##0";
                    case FECHA -> "dd/mm/yyyy hh:mm";
                    case PORCENTAJE -> "0.0%";
                    default -> null;
                };
                boolean barra = tipo == Tipo.BARRA;
                return crear(fuente(barra, 10, barra ? AMARILLO : TEXTO, false), zebra ? GRIS_ZEBRA : null, h, formato, true, false, 0);
            });
        }

        private XSSFFont fuente(boolean negrita, int tamano, int rgb, boolean cursiva) {
            XSSFFont f = wb.createFont();
            f.setFontName("Calibri");
            f.setBold(negrita);
            f.setItalic(cursiva);
            f.setFontHeightInPoints((short) tamano);
            f.setColor(color(rgb));
            return f;
        }

        private XSSFCellStyle crear(XSSFFont fuente, Integer fondo, HorizontalAlignment h, String formato,
                                    boolean borde, boolean ajustarTexto, int sangria) {
            XSSFCellStyle s = wb.createCellStyle();
            s.setFont(fuente);
            if (fondo != null) {
                s.setFillForegroundColor(color(fondo));
                s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            }
            s.setAlignment(h);
            s.setVerticalAlignment(VerticalAlignment.CENTER);
            s.setWrapText(ajustarTexto);
            s.setIndention((short) sangria);
            if (formato != null) {
                s.setDataFormat(wb.createDataFormat().getFormat(formato));
            }
            if (borde) {
                s.setBorderBottom(BorderStyle.THIN);
                s.setBottomBorderColor(color(GRIS_BORDE));
            }
            return s;
        }

        private static XSSFColor color(int rgb) {
            return new XSSFColor(new byte[]{(byte) (rgb >> 16), (byte) (rgb >> 8), (byte) rgb}, null);
        }
    }
}
