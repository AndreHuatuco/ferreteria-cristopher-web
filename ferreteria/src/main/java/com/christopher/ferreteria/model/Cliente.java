package com.christopher.ferreteria.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "clientes")
public class Cliente {

    public static final String DNI = "DNI";
    public static final String RUC = "RUC";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Seleccione el tipo de documento")
    @Pattern(regexp = "^$|DNI|RUC", message = "Tipo de documento no válido")
    @Column(name = "tipo_documento", nullable = false, length = 10)
    private String tipoDocumento = DNI;

    @NotBlank(message = "El número de documento es obligatorio")
    @Pattern(regexp = "^$|\\d{8}|\\d{11}", message = "El documento debe tener 8 dígitos (DNI) u 11 dígitos (RUC)")
    @Column(name = "numero_documento", nullable = false, unique = true, length = 11)
    private String numeroDocumento;

    @NotBlank(message = "El nombre o razón social es obligatorio")
    @Size(max = 120, message = "Máximo 120 caracteres")
    @Column(nullable = false, length = 120)
    private String nombre;

    @Pattern(regexp = "^$|\\d{7,9}", message = "Teléfono de 7 a 9 dígitos")
    @Column(length = 15)
    private String telefono;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(length = 150)
    private String direccion;

    @Column(nullable = false)
    private boolean activo = true;

    public boolean isRuc() { return RUC.equals(tipoDocumento); }

    /** Texto para listas desplegables: "Juan Pérez (DNI 12345678)". */
    public String getEtiqueta() { return nombre + " (" + tipoDocumento + " " + numeroDocumento + ")"; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public void setNumeroDocumento(String numeroDocumento) { this.numeroDocumento = numeroDocumento; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
