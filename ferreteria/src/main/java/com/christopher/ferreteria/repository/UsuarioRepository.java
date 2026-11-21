package com.christopher.ferreteria.repository;

import com.christopher.ferreteria.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    // Para validar que no se repita el usuario aunque cambien mayúsculas/minúsculas
    Optional<Usuario> findByUsernameIgnoreCase(String username);

    List<Usuario> findAllByOrderByNombreCompletoAsc();

    // Cuántos usuarios ACTIVOS tienen un rol (para no quedarnos sin administradores)
    long countByRolNombreAndActivoTrue(String nombreRol);
}
