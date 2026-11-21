package com.christopher.ferreteria.dto;

/** Movimiento de un producto en el periodo: entradas (compras) y salidas (ventas). */
public class MovimientoStockDTO {

    private final String codigo;
    private final String nombre;
    private final String unidad;
    private long entradas;
    private long salidas;

    public MovimientoStockDTO(String codigo, String nombre, String unidad) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.unidad = unidad;
    }

    /** Entradas menos salidas del periodo (puede ser negativo). */
    public long getNeto() { return entradas - salidas; }

    /** Total de unidades que se movieron (sirve para ordenar y para el gráfico). */
    public long getTotalMovido() { return entradas + salidas; }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getUnidad() { return unidad; }
    public long getEntradas() { return entradas; }
    public void setEntradas(long entradas) { this.entradas = entradas; }
    public long getSalidas() { return salidas; }
    public void setSalidas(long salidas) { this.salidas = salidas; }
}
