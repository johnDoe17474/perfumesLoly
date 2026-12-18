package mx.perfumesloly.pagos;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Valores de application.yml bajo "perfumesloly.mercado-pago". Todos llegan por variables de entorno
 * (MP_ACCESS_TOKEN, MP_WEBHOOK_SECRET, FRONTEND_URL, MP_URL_NOTIFICACIONES): el repositorio es público.
 */
@ConfigurationProperties(prefix = "perfumesloly.mercado-pago")
public record PropiedadesMercadoPago(String accessToken, String webhookSecret, String urlFrontend,
                                     String urlNotificaciones) {

    public boolean estaConfigurado() {
        return StringUtils.hasText(accessToken);
    }

    public boolean tieneSecretoWebhook() {
        return StringUtils.hasText(webhookSecret);
    }
}
