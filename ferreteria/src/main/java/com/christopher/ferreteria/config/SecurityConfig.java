package com.christopher.ferreteria.config;

import com.christopher.ferreteria.service.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           CustomUserDetailsService userDetailsService) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/img/**").permitAll()
                // Solo ADMIN y ALMACENERO modifican productos
                .requestMatchers("/productos/nuevo", "/productos/guardar",
                                 "/productos/editar/**", "/productos/eliminar/**",
                                 "/productos/*/stock").hasAnyRole("ADMIN", "ALMACENERO")
                // Compras: solo ADMIN y ALMACENERO (Etapa 2)
                .requestMatchers("/compras/**").hasAnyRole("ADMIN", "ALMACENERO")
                // Clientes, ventas y proformas: ADMIN y VENDEDOR (el ALMACENERO no vende) (Etapa 3)
                .requestMatchers("/clientes/**", "/ventas/**", "/proformas/**").hasAnyRole("ADMIN", "VENDEDOR")
                // Reportes (Etapa 4): ventas para ADMIN y VENDEDOR (el VENDEDOR solo ve las suyas, lo filtra el servicio)
                .requestMatchers("/reportes/ventas/**").hasAnyRole("ADMIN", "VENDEDOR")
                // Reportes (Etapa 4 - Parte B): stock para ADMIN y ALMACENERO (el VENDEDOR no entra)
                .requestMatchers("/reportes/stock/**").hasAnyRole("ADMIN", "ALMACENERO")
                // Cualquier otra ruta de /reportes queda solo para ADMIN hasta que se habilite
                .requestMatchers("/reportes/**").hasRole("ADMIN")
                // Administración de usuarios y roles: solo ADMIN
                .requestMatchers("/usuarios/**").hasRole("ADMIN")
                // Proveedores: solo ADMIN
                .requestMatchers("/proveedores/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll()
            )
            // Casilla "Recordarme" del login: mantiene la sesión 7 días
            .rememberMe(remember -> remember
                .key("ferreteria-christopher-recordarme")
                .userDetailsService(userDetailsService)
                .tokenValiditySeconds(7 * 24 * 60 * 60)
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));

        return http.build();
    }
}
