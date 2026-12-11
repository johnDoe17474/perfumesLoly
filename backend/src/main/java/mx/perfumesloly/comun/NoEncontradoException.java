package mx.perfumesloly.comun;

/** El recurso pedido no existe. Se responde con HTTP 404. */
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String recurso, Long id) {
        super(recurso + " con id " + id + " no existe.");
    }
}
