package com.christopher.ferreteria.controller;

import com.christopher.ferreteria.dto.PeriodoReporte;
import com.christopher.ferreteria.dto.ReporteStockDTO;
import com.christopher.ferreteria.dto.ReporteVentasDTO;
import com.christopher.ferreteria.service.ExcelReporteService;
import com.christopher.ferreteria.service.ReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Reportes (Etapa 4). Parte A: reporte de ventas para ADMIN y VENDEDOR.
 * El alcance lo decide AlcanceUsuario: el ADMIN ve todo y el VENDEDOR solo sus ventas.
 * Parte B: reporte de stock para ADMIN y ALMACENERO (SecurityConfig bloquea al VENDEDOR).
 */
@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReporteService reporteService;
    private final ExcelReporteService excelService;

    public ReporteController(ReporteService reporteService, ExcelReporteService excelService) {
        this.reporteService = reporteService;
        this.excelService = excelService;
    }

    // ---------- Reporte de ventas (pantalla) ----------
    @GetMapping("/ventas")
    public String ventas(@RequestParam(defaultValue = "dia") String periodo,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         Authentication auth, Model model) {
        PeriodoReporte p;
        try {
            p = PeriodoReporte.desdeCodigo(periodo);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            p = PeriodoReporte.DIA;
        }
        LocalDate referencia = fecha != null ? fecha : LocalDate.now();

        model.addAttribute("reporte", reporteService.reporteVentas(p, referencia, AlcanceUsuario.username(auth)));
        model.addAttribute("periodos", PeriodoReporte.values());
        model.addAttribute("generado", LocalDateTime.now());
        return "reportes/ventas";
    }

    // ---------- Reporte de ventas (descarga Excel) ----------
    @GetMapping("/ventas/excel")
    public ResponseEntity<byte[]> ventasExcel(@RequestParam(defaultValue = "dia") String periodo,
                                              @RequestParam(required = false)
                                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                              Authentication auth) {
        PeriodoReporte p;
        try {
            p = PeriodoReporte.desdeCodigo(periodo);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }
        LocalDate referencia = fecha != null ? fecha : LocalDate.now();
        ReporteVentasDTO reporte = reporteService.reporteVentas(p, referencia, AlcanceUsuario.username(auth));

        byte[] contenido = excelService.ventasExcel(reporte);
        String nombre = "reporte-ventas-" + p.getCodigo() + "-" + reporte.getDesde() + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre).build().toString())
                .contentType(XLSX)
                .body(contenido);
    }

    // ---------- Reporte de stock (pantalla) - Parte B ----------
    @GetMapping("/stock")
    public String stock(@RequestParam(defaultValue = "dia") String periodo,
                        @RequestParam(required = false)
                        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                        Model model) {
        PeriodoReporte p;
        try {
            p = PeriodoReporte.desdeCodigo(periodo);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            p = PeriodoReporte.DIA;
        }
        LocalDate referencia = fecha != null ? fecha : LocalDate.now();

        model.addAttribute("reporte", reporteService.reporteStock(p, referencia));
        model.addAttribute("periodos", PeriodoReporte.values());
        model.addAttribute("generado", LocalDateTime.now());
        return "reportes/stock";
    }

    // ---------- Reporte de stock (descarga Excel) - Parte B ----------
    @GetMapping("/stock/excel")
    public ResponseEntity<byte[]> stockExcel(@RequestParam(defaultValue = "dia") String periodo,
                                             @RequestParam(required = false)
                                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        PeriodoReporte p;
        try {
            p = PeriodoReporte.desdeCodigo(periodo);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }
        LocalDate referencia = fecha != null ? fecha : LocalDate.now();
        ReporteStockDTO reporte = reporteService.reporteStock(p, referencia);

        byte[] contenido = excelService.stockExcel(reporte);
        String nombre = "reporte-stock-" + p.getCodigo() + "-" + reporte.getDesde() + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre).build().toString())
                .contentType(XLSX)
                .body(contenido);
    }
}
