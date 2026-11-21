package com.christopher.ferreteria.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos personales que el usuario puede editar en Mi perfil (el usuario y el rol NO se editan). */
public class ActualizarPerfilForm {

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombreCompleto;

    @Email(message = "Ingrese un correo válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String email;

    @Pattern(regexp = "^$|^[0-9+\\- ]{7,15}$",
             message = "Ingrese un teléfono válido (7 a 15 caracteres: números, +, - o espacios)")
    private String telefono;

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
}
