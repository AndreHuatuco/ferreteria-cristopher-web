package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.dto.VentaPorVendedorDTO;
import com.christopher.ferreteria.model.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    // Una venta con su detalle y productos cargados en una sola consulta
    @Query("SELECT DISTINCT v FROM Venta v LEFT JOIN FETCH v.detalles d LEFT JOIN FETCH d.producto "
         + "WHERE v.id = :id")
    Optional<Venta> findConDetalle(@Param("id") Long id);

    // Listado con filtros opcionales: cliente, rango de fechas [desde, hasta) y vendedor (null = todos)
    @Query("SELECT v FROM Venta v LEFT JOIN v.cliente c WHERE "
         + "(:clienteId IS NULL OR c.id = :clienteId) "
         + "AND v.fecha >= :desde AND v.fecha < :hasta "
         + "AND (:username IS NULL OR v.usuario.username = :username) "
         + "ORDER BY v.fecha DESC")
    List<Venta> filtrar(@Param("clienteId") Long clienteId,
                        @Param("desde") LocalDateTime desde,
                        @Param("hasta") LocalDateTime hasta,
                        @Param("username") String username);

    // Las ventas anuladas no cuentan en los totales. sumaEmitidas devuelve null si no hay ninguna.
    @Query("SELECT SUM(v.total) FROM Venta v WHERE v.estado = 'EMITIDA' "
         + "AND (:username IS NULL OR v.usuario.username = :username)")
    BigDecimal sumaEmitidas(@Param("username") String username);

    @Query("SELECT COUNT(v) FROM Venta v WHERE v.estado = 'EMITIDA' "
         + "AND (:username IS NULL OR v.usuario.username = :username)")
    long contarEmitidas(@Param("username") String username);

    @Query("SELECT COUNT(v) FROM Venta v WHERE v.estado = 'EMITIDA' "
         + "AND v.fecha >= :desde AND v.fecha < :hasta "
         + "AND (:username IS NULL OR v.usuario.username = :username)")
    long contarEmitidasEntre(@Param("desde") LocalDateTime desde,
                             @Param("hasta") LocalDateTime hasta,
                             @Param("username") String username);

    // ---------- Reportes (Etapa 4) ----------

    // Total vendido en [desde, hasta). Excluye SIEMPRE las ANULADAS. Devuelve null si no hay ventas.
    @Query("SELECT SUM(v.total) FROM Venta v WHERE v.estado = 'EMITIDA' "
         + "AND v.fecha >= :desde AND v.fecha < :hasta "
         + "AND (:username IS NULL OR v.usuario.username = :username)")
    BigDecimal sumaEmitidasEntre(@Param("desde") LocalDateTime desde,
                                 @Param("hasta") LocalDateTime hasta,
                                 @Param("username") String username);

    // Cantidad y monto por vendedor (solo EMITIDA), de mayor a menor monto
    @Query("SELECT new com.christopher.ferreteria.dto.VentaPorVendedorDTO(u.nombreCompleto, COUNT(v), SUM(v.total)) "
         + "FROM Venta v JOIN v.usuario u "
         + "WHERE v.estado = 'EMITIDA' AND v.fecha >= :desde AND v.fecha < :hasta "
         + "GROUP BY u.id, u.nombreCompleto "
         + "ORDER BY SUM(v.total) DESC")
    List<VentaPorVendedorDTO> totalesPorVendedor(@Param("desde") LocalDateTime desde,
                                                 @Param("hasta") LocalDateTime hasta);
}
