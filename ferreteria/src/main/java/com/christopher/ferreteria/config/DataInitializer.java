package com.christopher.ferreteria.config;

import com.christopher.ferreteria.model.Categoria;
import com.christopher.ferreteria.model.Rol;
import com.christopher.ferreteria.model.Usuario;
import com.christopher.ferreteria.repository.CategoriaRepository;
import com.christopher.ferreteria.repository.RolRepository;
import com.christopher.ferreteria.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.List;

/** Crea roles, categorías y usuarios de prueba la primera vez que se ejecuta. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RolRepository rolRepository, UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository, PasswordEncoder passwordEncoder) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        for (String nombre : List.of("ROLE_ADMIN", "ROLE_ALMACENERO", "ROLE_VENDEDOR")) {
            if (rolRepository.findByNombre(nombre).isEmpty()) {
                rolRepository.save(new Rol(nombre));
            }
        }

        for (String nombre : List.of("Herramientas", "Materiales de construcción", "Electricidad",
                                     "Plomería", "Pintura", "Ferretería general")) {
            if (categoriaRepository.findByNombre(nombre).isEmpty()) {
                categoriaRepository.save(new Categoria(nombre));
            }
        }

        crearUsuario("Administrador", "admin", "admin123", "ROLE_ADMIN");
        crearUsuario("Almacenero", "almacen", "almacen123", "ROLE_ALMACENERO");
        crearUsuario("Vendedor", "vendedor", "vendedor123", "ROLE_VENDEDOR");
    }

    private void crearUsuario(String nombreCompleto, String username, String clave, String rol) {
        if (usuarioRepository.findByUsername(username).isPresent()) {
            return;
        }
        Usuario u = new Usuario();
        u.setNombreCompleto(nombreCompleto);
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(clave));   // BCrypt
        u.setRol(rolRepository.findByNombre(rol).orElseThrow());
        usuarioRepository.save(u);
    }
}
