package mx.perfumesloly.comun;

/** Un dato de entrada no cumple el formato esperado. Se responde con HTTP 400 y código VALIDACION. */
public class DatoInvalidoException extends RuntimeException {

    private final String campo;

    public DatoInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
