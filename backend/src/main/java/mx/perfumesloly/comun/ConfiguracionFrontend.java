package mx.perfumesloly.comun;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Sirve la app Angular (PWA) desde el mismo servidor que el API.
 *
 * <p>Por qué: en producción la imagen Docker copia el build de Angular a {@code classpath:/static/}.
 * Así frontend y API comparten dominio, el frontend usa {@code /api/v1} sin CORS y hay un solo
 * servicio que desplegar (gratis hoy, igual en el VPS de Hostinger mañana).
 *
 * <p>Angular maneja sus propias rutas ({@code /catalogo}, {@code /cobranza}...). Si alguien abre o
 * recarga una de esas direcciones, no existe un archivo con ese nombre: devolvemos {@code index.html}
 * y Angular dibuja la pantalla correcta. Las rutas {@code /api/} nunca caen aquí.
 *
 * <p>En desarrollo local no hay {@code static/index.html} (Angular corre aparte con {@code npm start}),
 * así que esta clase no cambia nada.
 */
@Configuration
public class ConfiguracionFrontend implements WebMvcConfigurer {

    private static final String CARPETA_FRONTEND = "/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        registro.addResourceHandler("/**")
                .addResourceLocations("classpath:" + CARPETA_FRONTEND)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String ruta, Resource ubicacion) throws IOException {
                        Resource archivo = ubicacion.createRelative(ruta);
                        if (archivo.exists() && archivo.isReadable()) {
                            return archivo;
                        }
                        if (ruta.startsWith("api/")) {
                            return null; // Un endpoint inexistente debe responder 404, no la app.
                        }
                        Resource indice = new ClassPathResource(CARPETA_FRONTEND + "index.html");
                        return indice.exists() ? indice : null;
                    }
                });
    }
}
