package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.model.Proforma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProformaRepository extends JpaRepository<Proforma, Long> {

    @Query("SELECT DISTINCT p FROM Proforma p LEFT JOIN FETCH p.detalles d LEFT JOIN FETCH d.producto "
         + "WHERE p.id = :id")
    Optional<Proforma> findConDetalle(@Param("id") Long id);

    // Listado con filtros opcionales: cliente, estado y vendedor (null = todos)
    @Query("SELECT p FROM Proforma p WHERE (:clienteId IS NULL OR p.cliente.id = :clienteId) "
         + "AND (:estado IS NULL OR p.estado = :estado) "
         + "AND (:username IS NULL OR p.usuario.username = :username) "
         + "ORDER BY p.fecha DESC")
    List<Proforma> filtrar(@Param("clienteId") Long clienteId,
                           @Param("estado") String estado,
                           @Param("username") String username);

    @Query("SELECT COUNT(p) FROM Proforma p WHERE p.estado = :estado "
         + "AND (:username IS NULL OR p.usuario.username = :username)")
    long contarPorEstado(@Param("estado") String estado, @Param("username") String username);
}
