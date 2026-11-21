package com.christopher.ferreteria.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Periodo de un reporte: día, semana (lunes a domingo) o mes calendario.
 * A partir de una fecha de referencia calcula el primer y el último día del periodo.
 */
public enum PeriodoReporte {

    DIA("dia", "Día"),
    SEMANA("semana", "Semana"),
    MES("mes", "Mes");

    private final String codigo;
    private final String etiqueta;

    PeriodoReporte(String codigo, String etiqueta) {
        this.codigo = codigo;
        this.etiqueta = etiqueta;
    }

    public String getCodigo() { return codigo; }
    public String getEtiqueta() { return etiqueta; }

    /** Convierte el parámetro de la URL ("dia", "semana", "mes"). Vacío = día. */
    public static PeriodoReporte desdeCodigo(String texto) {
        if (texto == null || texto.isBlank()) {
            return DIA;
        }
        for (PeriodoReporte p : values()) {
            if (p.codigo.equalsIgnoreCase(texto.trim())) {
                return p;
            }
        }
        throw new IllegalArgumentException("Periodo no válido. Elija día, semana o mes.");
    }

    /** Primer día del periodo que contiene a la fecha de referencia. */
    public LocalDate inicio(LocalDate ref) {
        return switch (this) {
            case DIA -> ref;
            case SEMANA -> ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MES -> ref.withDayOfMonth(1);
        };
    }

    /** Último día del periodo (incluido). */
    public LocalDate fin(LocalDate ref) {
        return switch (this) {
            case DIA -> ref;
            case SEMANA -> inicio(ref).plusDays(6);
            case MES -> ref.withDayOfMonth(ref.lengthOfMonth());
        };
    }

    /** Fecha de referencia del periodo anterior. */
    public LocalDate anterior(LocalDate ref) {
        return switch (this) {
            case DIA -> ref.minusDays(1);
            case SEMANA -> ref.minusWeeks(1);
            case MES -> ref.minusMonths(1);
        };
    }

    /** Fecha de referencia del periodo siguiente. */
    public LocalDate siguiente(LocalDate ref) {
        return switch (this) {
            case DIA -> ref.plusDays(1);
            case SEMANA -> ref.plusWeeks(1);
            case MES -> ref.plusMonths(1);
        };
    }
}
