package com.christopher.ferreteria.controller;

import org.springframework.security.core.Authentication;

/**
 * Define qué ventas y proformas puede ver el usuario de la sesión:
 * el ADMIN ve todas (devuelve null) y los demás roles solo las suyas (devuelve su username).
 */
public final class AlcanceUsuario {

    private AlcanceUsuario() { }

    public static String username(Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return admin ? null : auth.getName();
    }
}
