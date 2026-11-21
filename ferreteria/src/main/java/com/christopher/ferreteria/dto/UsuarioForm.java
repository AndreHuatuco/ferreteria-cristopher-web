package com.christopher.ferreteria.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formulario del administrador para crear o editar un usuario. */
public class UsuarioForm {

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombreCompleto;

    @NotBlank(message = "El usuario es obligatorio")
    @Size(min = 3, max = 50, message = "El usuario debe tener entre 3 y 50 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9._-]*$",
             message = "Use solo letras, números, punto, guion y guion bajo (sin espacios)")
    private String username;

    @Email(message = "Ingrese un correo válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String email;

    @Pattern(regexp = "^$|^[0-9+\\- ]{7,15}$",
             message = "Ingrese un teléfono válido (7 a 15 caracteres: números, +, - o espacios)")
    private String telefono;

    @NotNull(message = "Seleccione un rol")
    private Long rolId;

    // Solo se usan al CREAR un usuario (se validan en el controlador)
    private String password;
    private String confirmacion;

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public Long getRolId() { return rolId; }
    public void setRolId(Long rolId) { this.rolId = rolId; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
