package mx.perfumesloly.comun;

/** Utilidad para guardar los teléfonos siempre igual: solo dígitos, 10 dígitos de México. */
public final class Telefonos {

    private Telefonos() {
    }

    /** "55 1234-5678" → "5512345678". Lanza VALIDACION (400) si no quedan exactamente 10 dígitos. */
    public static String normalizar(String telefono) {
        String digitos = telefono == null ? "" : telefono.replaceAll("\\D", "");
        if (digitos.length() != 10) {
            throw new DatoInvalidoException("telefono", "debe tener 10 dígitos");
        }
        return digitos;
    }
}
