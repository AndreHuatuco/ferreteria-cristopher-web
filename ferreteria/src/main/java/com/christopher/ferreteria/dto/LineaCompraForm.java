package com.christopher.ferreteria.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Una fila de la tabla de productos del formulario "Registrar compra". */
public class LineaCompraForm {

    @NotNull(message = "Seleccione un producto")
    private Long productoId;

    @NotNull(message = "Ingrese la cantidad")
    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    @Max(value = 1000000, message = "Cantidad demasiado grande")
    private Integer cantidad;

    @NotNull(message = "Ingrese el precio unitario")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0")
    @Digits(integer = 8, fraction = 2, message = "Máximo 2 decimales")
    private BigDecimal precioUnitario;

    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
}
