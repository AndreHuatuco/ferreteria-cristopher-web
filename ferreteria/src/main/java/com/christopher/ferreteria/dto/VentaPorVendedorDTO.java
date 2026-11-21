package com.christopher.ferreteria.dto;

import java.math.BigDecimal;

/** Fila de "ventas por vendedor" (la arma una consulta JPQL con constructor). */
public class VentaPorVendedorDTO {

    private final String vendedor;
    private final long cantidad;
    private final BigDecimal total;

    public VentaPorVendedorDTO(String vendedor, Long cantidad, BigDecimal total) {
        this.vendedor = vendedor;
        this.cantidad = cantidad != null ? cantidad : 0L;
        this.total = total != null ? total : BigDecimal.ZERO;
    }

    public String getVendedor() { return vendedor; }
    public long getCantidad() { return cantidad; }
    public BigDecimal getTotal() { return total; }
}
