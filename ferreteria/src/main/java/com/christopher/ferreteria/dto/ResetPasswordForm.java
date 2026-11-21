package com.christopher.ferreteria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El administrador asigna una nueva contraseña a otro usuario. */
public class ResetPasswordForm {

    @NotBlank(message = "Ingrese la nueva contraseña")
    @Size(min = 6, max = 50, message = "La contraseña debe tener entre 6 y 50 caracteres")
    private String passwordNueva;

    @NotBlank(message = "Confirme la nueva contraseña")
    private String confirmacion;

    public String getPasswordNueva() { return passwordNueva; }
    public void setPasswordNueva(String passwordNueva) { this.passwordNueva = passwordNueva; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
