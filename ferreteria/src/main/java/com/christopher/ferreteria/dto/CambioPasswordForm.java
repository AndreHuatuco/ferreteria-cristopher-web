package com.christopher.ferreteria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del formulario "Cambiar contraseña" de la pantalla Mi perfil. */
public class CambioPasswordForm {

    @NotBlank(message = "Ingrese su contraseña actual")
    private String passwordActual;

    @NotBlank(message = "Ingrese la nueva contraseña")
    @Size(min = 6, max = 50, message = "La nueva contraseña debe tener entre 6 y 50 caracteres")
    private String passwordNueva;

    @NotBlank(message = "Confirme la nueva contraseña")
    private String confirmacion;

    public String getPasswordActual() { return passwordActual; }
    public void setPasswordActual(String passwordActual) { this.passwordActual = passwordActual; }
    public String getPasswordNueva() { return passwordNueva; }
    public void setPasswordNueva(String passwordNueva) { this.passwordNueva = passwordNueva; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
