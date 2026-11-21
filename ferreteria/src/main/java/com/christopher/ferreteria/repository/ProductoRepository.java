package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findByActivoTrueOrderByNombre();

    // Búsqueda 1: por nombre o código (contiene, sin distinguir mayúsculas)
    @Query("SELECT p FROM Producto p WHERE p.activo = true AND "
         + "(LOWER(p.nombre) LIKE LOWER(CONCAT('%', :texto, '%')) "
         + "OR LOWER(p.codigo) LIKE LOWER(CONCAT('%', :texto, '%'))) ORDER BY p.nombre")
    List<Producto> buscar(@Param("texto") String texto);

    // Búsqueda 2: por categoría
    List<Producto> findByActivoTrueAndCategoriaIdOrderByNombre(Long categoriaId);

    // Búsqueda 3: productos con stock bajo
    @Query("SELECT p FROM Producto p WHERE p.activo = true AND p.stock <= p.stockMinimo ORDER BY p.stock")
    List<Producto> buscarStockBajo();

    Optional<Producto> findByCodigo(String codigo);

    // Etapa 3: lee el producto bloqueándolo hasta terminar la transacción, para que dos ventas
    // simultáneas no descuenten el mismo stock a la vez.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdBloqueado(@Param("id") Long id);
}
