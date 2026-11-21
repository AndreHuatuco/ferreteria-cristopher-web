package com.christopher.ferreteria.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

/** Datos del formulario "Nueva proforma": cliente obligatorio, vigencia en días y varias líneas. */
public class ProformaForm {

    @NotNull(message = "Seleccione un cliente")
    private Long clienteId;

    @NotNull(message = "Ingrese la vigencia en días")
    @Min(value = 1, message = "La vigencia mínima es 1 día")
    @Max(value = 90, message = "La vigencia máxima es 90 días")
    private Integer vigenciaDias = 7;

    @Valid
    @NotEmpty(message = "Agregue al menos un producto")
    private List<LineaVentaForm> lineas = new ArrayList<>();

    public Long getClienteId() { return clienteId; }
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
    public Integer getVigenciaDias() { return vigenciaDias; }
    public void setVigenciaDias(Integer vigenciaDias) { this.vigenciaDias = vigenciaDias; }
    public List<LineaVentaForm> getLineas() { return lineas; }
    public void setLineas(List<LineaVentaForm> lineas) { this.lineas = lineas; }
}
