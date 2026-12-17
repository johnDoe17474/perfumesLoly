package mx.perfumesloly.catalogo;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.util.StringUtils;

import mx.perfumesloly.comun.DatoInvalidoException;

/**
 * Catálogo fijo de la ficha olfativa (ADR-015): familia, ocasión y temporada se eligen de estas listas en vez de
 * escribirse a mano. Viven en código (no en una tabla) porque casi nunca cambian; agregar una opción es una línea aquí
 * y en docs/tecnico/modelo-de-datos.md.
 *
 * <p>Familia es un solo valor. Ocasión y temporada admiten varios y se guardan juntos separados por coma
 * ("Día, Noche"), así el filtro del catálogo (LIKE) sigue funcionando sin tablas extra.
 */
public final class OpcionesFicha {

    public static final List<String> FAMILIAS = List.of(
            "Amaderada", "Floral", "Oriental", "Cítrica", "Fresca", "Frutal", "Gourmand", "Aromática");
    public static final List<String> OCASIONES = List.of("Día", "Noche", "Oficina", "Fiesta", "Cita", "Casual");
    public static final List<String> TEMPORADAS = List.of("Primavera-verano", "Otoño-invierno", "Todo el año");

    /** Lo que recibe el panel para pintar los selectores. */
    public record OpcionesFichaResponse(List<String> familias, List<String> ocasiones, List<String> temporadas) {
        public static OpcionesFichaResponse actuales() {
            return new OpcionesFichaResponse(FAMILIAS, OCASIONES, TEMPORADAS);
        }
    }

    private OpcionesFicha() {
    }

    /** Familia elegida, escrita como en el catálogo; null si viene vacía. */
    static String familia(String valor) {
        return StringUtils.hasText(valor) ? canonica("familiaOlfativa", valor, FAMILIAS) : null;
    }

    static String ocasiones(String valor) {
        return varias("ocasion", valor, OCASIONES);
    }

    static String temporadas(String valor) {
        return varias("temporada", valor, TEMPORADAS);
    }

    /** "noche,  día" -> "Día, Noche": valida cada parte y las ordena como en el catálogo, sin repetidas. */
    private static String varias(String campo, String valor, List<String> opciones) {
        if (!StringUtils.hasText(valor)) {
            return null;
        }
        List<String> elegidas = Arrays.stream(valor.split(","))
                .filter(StringUtils::hasText)
                .map(parte -> canonica(campo, parte, opciones))
                .distinct()
                .sorted((a, b) -> opciones.indexOf(a) - opciones.indexOf(b))
                .toList();
        return elegidas.isEmpty() ? null : String.join(", ", elegidas);
    }

    /** Acepta mayúsculas/minúsculas distintas, pero solo valores del catálogo. */
    private static String canonica(String campo, String valor, List<String> opciones) {
        Optional<String> encontrada = opciones.stream().filter(o -> o.equalsIgnoreCase(valor.trim())).findFirst();
        return encontrada.orElseThrow(() -> new DatoInvalidoException(campo,
                "'" + valor.trim() + "' no está en el catálogo. Opciones: " + String.join(", ", opciones)));
    }
}
