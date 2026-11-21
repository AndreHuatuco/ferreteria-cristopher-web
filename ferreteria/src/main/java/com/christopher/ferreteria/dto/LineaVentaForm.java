package com.christopher.ferreteria.dto;

import jakarta.validation.constraints.*;

/** Una fila de la tabla de productos de "Nueva venta" y "Nueva proforma". El precio lo pone el servidor. */
public class LineaVentaForm {

    @NotNull(message = "Seleccione un producto")
    private Long productoId;

    @NotNull(message = "Ingrese la cantidad")
    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    @Max(value = 1000000, message = "Cantidad demasiado grande")
    private Integer cantidad;

    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
}
