package com.christopher.ferreteria.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

/** Datos que llegan desde el formulario "Registrar compra" (proveedor + varias líneas). */
public class CompraForm {

    @NotNull(message = "Seleccione un proveedor")
    private Long proveedorId;

    @Valid
    @NotEmpty(message = "Agregue al menos un producto")
    private List<LineaCompraForm> lineas = new ArrayList<>();

    public Long getProveedorId() { return proveedorId; }
    public void setProveedorId(Long proveedorId) { this.proveedorId = proveedorId; }
    public List<LineaCompraForm> getLineas() { return lineas; }
    public void setLineas(List<LineaCompraForm> lineas) { this.lineas = lineas; }
}
