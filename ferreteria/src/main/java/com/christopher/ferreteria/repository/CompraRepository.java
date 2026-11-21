package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.model.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    List<Compra> findAllByOrderByFechaDesc();

    // Filtro por proveedor (también sirve para el historial del proveedor)
    List<Compra> findByProveedorIdOrderByFechaDesc(Long proveedorId);

    // Una compra con su detalle y productos cargados en una sola consulta
    @Query("SELECT DISTINCT c FROM Compra c LEFT JOIN FETCH c.detalles d LEFT JOIN FETCH d.producto "
         + "WHERE c.id = :id")
    Optional<Compra> findConDetalle(@Param("id") Long id);

    // Suma de las compras vigentes (las anuladas no cuentan). Devuelve null si no hay ninguna.
    @Query("SELECT SUM(c.total) FROM Compra c WHERE c.estado = 'REGISTRADA'")
    BigDecimal sumaTotalRegistradas();

    long countByEstado(String estado);
}
