package com.christopher.ferreteria.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;

/** Datos del formulario "Nueva venta": cliente (opcional), comprobante y varias líneas. */
public class VentaForm {

    /** Opcional: si viene vacío la venta se registra como "Cliente varios". */
    private Long clienteId;

    @NotBlank(message = "Seleccione el tipo de comprobante")
    private String tipoComprobante = "BOLETA";

    @Valid
    @NotEmpty(message = "Agregue al menos un producto")
    private List<LineaVentaForm> lineas = new ArrayList<>();

    public Long getClienteId() { return clienteId; }
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
    public String getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(String tipoComprobante) { this.tipoComprobante = tipoComprobante; }
    public List<LineaVentaForm> getLineas() { return lineas; }
    public void setLineas(List<LineaVentaForm> lineas) { this.lineas = lineas; }
}
