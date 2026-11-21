package com.christopher.ferreteria.dto;

/** Fila intermedia: unidades movidas de un producto en el periodo (la arma una consulta JPQL con constructor). */
public class CantidadMovidaDTO {

    private final Long productoId;
    private final String codigo;
    private final String nombre;
    private final String unidad;
    private final long cantidad;

    public CantidadMovidaDTO(Long productoId, String codigo, String nombre, String unidad, Long cantidad) {
        this.productoId = productoId;
        this.codigo = codigo;
        this.nombre = nombre;
        this.unidad = unidad;
        this.cantidad = cantidad != null ? cantidad : 0L;
    }

    public Long getProductoId() { return productoId; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getUnidad() { return unidad; }
    public long getCantidad() { return cantidad; }
}
