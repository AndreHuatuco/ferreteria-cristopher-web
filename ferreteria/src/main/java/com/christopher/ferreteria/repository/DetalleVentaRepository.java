package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.dto.CantidadMovidaDTO;
import com.christopher.ferreteria.dto.ItemsVentaDTO;
import com.christopher.ferreteria.dto.ProductoVendidoDTO;
import com.christopher.ferreteria.model.DetalleVenta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Long> {

    // Productos más vendidos del periodo [desde, hasta). Solo ventas EMITIDA (las ANULADAS nunca cuentan).
    // username null = todos los vendedores. El Pageable limita el ranking (ej. los 10 primeros).
    @Query("SELECT new com.christopher.ferreteria.dto.ProductoVendidoDTO(p.codigo, p.nombre, c.nombre, "
         + "SUM(d.cantidad), SUM(d.subtotal)) "
         + "FROM DetalleVenta d JOIN d.venta v JOIN d.producto p JOIN p.categoria c "
         + "WHERE v.estado = 'EMITIDA' AND v.fecha >= :desde AND v.fecha < :hasta "
         + "AND (:username IS NULL OR v.usuario.username = :username) "
         + "GROUP BY p.id, p.codigo, p.nombre, c.nombre "
         + "ORDER BY SUM(d.cantidad) DESC, SUM(d.subtotal) DESC")
    List<ProductoVendidoDTO> masVendidos(@Param("desde") LocalDateTime desde,
                                         @Param("hasta") LocalDateTime hasta,
                                         @Param("username") String username,
                                         Pageable pageable);

    // Monto de TODOS los productos vendidos del periodo (no solo el top 10). Solo ventas EMITIDA.
    // Es la base del "% del total" del ranking. Devuelve null si no hay ventas.
    @Query("SELECT SUM(d.subtotal) "
         + "FROM DetalleVenta d JOIN d.venta v "
         + "WHERE v.estado = 'EMITIDA' AND v.fecha >= :desde AND v.fecha < :hasta "
         + "AND (:username IS NULL OR v.usuario.username = :username)")
    BigDecimal montoTotalProductos(@Param("desde") LocalDateTime desde,
                                   @Param("hasta") LocalDateTime hasta,
                                   @Param("username") String username);

    // Cantidad de ítems (líneas de detalle) de cada venta del periodo [desde, hasta), incluidas las
    // ANULADAS (el listado las muestra marcadas, pero nunca suman en los totales).
    @Query("SELECT new com.christopher.ferreteria.dto.ItemsVentaDTO(v.id, COUNT(d)) "
         + "FROM DetalleVenta d JOIN d.venta v "
         + "WHERE v.fecha >= :desde AND v.fecha < :hasta "
         + "AND (:username IS NULL OR v.usuario.username = :username) "
         + "GROUP BY v.id")
    List<ItemsVentaDTO> itemsPorVenta(@Param("desde") LocalDateTime desde,
                                      @Param("hasta") LocalDateTime hasta,
                                      @Param("username") String username);

    // Etapa 4 - Parte B: salidas de stock del periodo [desde, hasta): unidades vendidas por producto
    // de TODOS los vendedores. Solo ventas EMITIDA (las ANULADAS no cuentan).
    @Query("SELECT new com.christopher.ferreteria.dto.CantidadMovidaDTO(p.id, p.codigo, p.nombre, p.unidad, "
         + "SUM(d.cantidad)) "
         + "FROM DetalleVenta d JOIN d.venta v JOIN d.producto p "
         + "WHERE v.estado = 'EMITIDA' AND v.fecha >= :desde AND v.fecha < :hasta "
         + "GROUP BY p.id, p.codigo, p.nombre, p.unidad")
    List<CantidadMovidaDTO> salidasEntre(@Param("desde") LocalDateTime desde,
                                         @Param("hasta") LocalDateTime hasta);
}
