package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    List<Proveedor> findByActivoTrueOrderByRazonSocial();

    @Query("SELECT p FROM Proveedor p WHERE p.activo = true AND "
         + "(LOWER(p.razonSocial) LIKE LOWER(CONCAT('%', :texto, '%')) "
         + "OR p.ruc LIKE CONCAT('%', :texto, '%')) ORDER BY p.razonSocial")
    List<Proveedor> buscar(@Param("texto") String texto);

    Optional<Proveedor> findByRuc(String ruc);
}
