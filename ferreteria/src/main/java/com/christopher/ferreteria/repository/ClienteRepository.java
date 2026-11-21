package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    List<Cliente> findByActivoTrueOrderByNombre();

    // Búsqueda por nombre o número de documento
    @Query("SELECT c FROM Cliente c WHERE c.activo = true AND "
         + "(LOWER(c.nombre) LIKE LOWER(CONCAT('%', :texto, '%')) "
         + "OR c.numeroDocumento LIKE CONCAT('%', :texto, '%')) ORDER BY c.nombre")
    List<Cliente> buscar(@Param("texto") String texto);

    Optional<Cliente> findByNumeroDocumento(String numeroDocumento);
}
