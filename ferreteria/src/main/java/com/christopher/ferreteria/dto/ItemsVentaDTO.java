package com.christopher.ferreteria.dto;

/** Cantidad de ítems (líneas de detalle) de una venta; la arma una consulta JPQL con constructor. */
public class ItemsVentaDTO {

    private final Long ventaId;
    private final long items;

    public ItemsVentaDTO(Long ventaId, Long items) {
        this.ventaId = ventaId;
        this.items = items != null ? items : 0L;
    }

    public Long getVentaId() { return ventaId; }
    public long getItems() { return items; }
}
