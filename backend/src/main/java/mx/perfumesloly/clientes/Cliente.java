package mx.perfumesloly.clientes;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import mx.perfumesloly.comun.EntidadBase;

/** Cliente sin cuenta: se identifica por su teléfono (único, solo 10 dígitos). */
@Entity
@Table(name = "cliente")
public class Cliente extends EntidadBase {

    private String nombre;
    private String telefono;
    private String notas;

    protected Cliente() {
    }

    public Cliente(String nombre, String telefono, String notas) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.notas = notas;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
}
