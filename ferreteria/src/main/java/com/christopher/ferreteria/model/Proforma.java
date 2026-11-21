package com.christopher.ferreteria.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "proformas")
public class Proforma {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String CONVERTIDA = "CONVERTIDA";
    public static final String ANULADA = "ANULADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(name = "vigencia_dias", nullable = false)
    private Integer vigenciaDias = 7;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String estado = PENDIENTE;

    @OneToMany(mappedBy = "proforma", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleProforma> detalles = new ArrayList<>();

    public void agregarDetalle(DetalleProforma detalle) {
        detalle.setProforma(this);
        this.detalles.add(detalle);
    }

    public boolean isPendiente() { return PENDIENTE.equals(estado); }
    public boolean isConvertida() { return CONVERTIDA.equals(estado); }
    public boolean isAnulada() { return ANULADA.equals(estado); }

    public LocalDateTime getFechaVencimiento() { return fecha.plusDays(vigenciaDias); }

    /** Una proforma PENDIENTE está vencida cuando pasó su vigencia en días. */
    public boolean isVencida() { return isPendiente() && LocalDateTime.now().isAfter(getFechaVencimiento()); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Integer getVigenciaDias() { return vigenciaDias; }
    public void setVigenciaDias(Integer vigenciaDias) { this.vigenciaDias = vigenciaDias; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public List<DetalleProforma> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleProforma> detalles) { this.detalles = detalles; }
}
