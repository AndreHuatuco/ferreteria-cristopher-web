package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.dto.CantidadMovidaDTO;
import com.christopher.ferreteria.model.DetalleCompra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface DetalleCompraRepository extends JpaRepository<DetalleCompra, Long> {

    // Entradas de stock del periodo [desde, hasta): unidades compradas por producto.
    // Solo compras REGISTRADA (las ANULADAS no cuentan).
    @Query("SELECT new com.christopher.ferreteria.dto.CantidadMovidaDTO(p.id, p.codigo, p.nombre, p.unidad, "
         + "SUM(d.cantidad)) "
         + "FROM DetalleCompra d JOIN d.compra c JOIN d.producto p "
         + "WHERE c.estado = 'REGISTRADA' AND c.fecha >= :desde AND c.fecha < :hasta "
         + "GROUP BY p.id, p.codigo, p.nombre, p.unidad")
    List<CantidadMovidaDTO> entradasEntre(@Param("desde") LocalDateTime desde,
                                          @Param("hasta") LocalDateTime hasta);
}
