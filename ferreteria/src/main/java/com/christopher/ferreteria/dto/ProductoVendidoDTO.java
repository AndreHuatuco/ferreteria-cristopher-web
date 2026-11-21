package com.christopher.ferreteria.dto;

import java.math.BigDecimal;

/** Fila de "productos más vendidos" (la arma una consulta JPQL con constructor). */
public class ProductoVendidoDTO {

    private final String codigo;
    private final String nombre;
    private final String categoria;
    private final long unidades;
    private final BigDecimal monto;

    public ProductoVendidoDTO(String codigo, String nombre, String categoria, Long unidades, BigDecimal monto) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria != null ? categoria : "";
        this.unidades = unidades != null ? unidades : 0L;
        this.monto = monto != null ? monto : BigDecimal.ZERO;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public long getUnidades() { return unidades; }
    public BigDecimal getMonto() { return monto; }
}
