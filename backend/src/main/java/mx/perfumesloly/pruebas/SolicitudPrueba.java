package mx.perfumesloly.pruebas;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.*;
import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.clientes.Cliente;

/** Solicitud "quiero olerlo": un cliente pide probar uno o varios perfumes en persona. */
@Entity
@Table(name = "solicitud_prueba")
public class SolicitudPrueba {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    @Column(name = "fecha_visita")
    private LocalDate fechaVisita;

    private String notas;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    @ManyToMany
    @JoinTable(name = "solicitud_prueba_producto",
            joinColumns = @JoinColumn(name = "solicitud_prueba_id"),
            inverseJoinColumns = @JoinColumn(name = "producto_id"))
    private Set<Producto> productos = new LinkedHashSet<>();

    protected SolicitudPrueba() {
    }

    public SolicitudPrueba(Cliente cliente, Set<Producto> productos, String notas) {
        this.cliente = cliente;
        this.productos = productos;
        this.notas = notas;
    }

    public Long getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }
    public LocalDate getFechaVisita() { return fechaVisita; }
    public void setFechaVisita(LocalDate fechaVisita) { this.fechaVisita = fechaVisita; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
    public Instant getCreadoEn() { return creadoEn; }
    public Set<Producto> getProductos() { return productos; }
}
