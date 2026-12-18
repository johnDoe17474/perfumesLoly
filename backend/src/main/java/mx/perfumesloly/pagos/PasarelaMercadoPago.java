package mx.perfumesloly.pagos;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;

/**
 * Implementación real de {@link PasarelaPagos} con el SDK oficial de Java (Checkout Pro).
 * Documentación: https://www.mercadopago.com.mx/developers/es/docs/checkout-pro/landing
 */
@Component
public class PasarelaMercadoPago implements PasarelaPagos {

    private static final Logger log = LoggerFactory.getLogger(PasarelaMercadoPago.class);
    private static final String MONEDA = "MXN";

    private final PropiedadesMercadoPago config;
    private final PreferenceClient preferencias = new PreferenceClient();
    private final PaymentClient pagos = new PaymentClient();

    public PasarelaMercadoPago(PropiedadesMercadoPago config) {
        this.config = config;
        if (!config.estaConfigurado()) {
            log.warn("MP_ACCESS_TOKEN no está definido: el pago en línea con Mercado Pago está desactivado.");
        }
        if (!config.tieneSecretoWebhook()) {
            log.warn("MP_WEBHOOK_SECRET no está definido: los webhooks no validarán la firma "
                    + "(el estado del pago se sigue confirmando consultando la API).");
        }
    }

    @Override
    public Preferencia crearPreferencia(SolicitudPreferencia solicitud) {
        List<PreferenceItemRequest> articulos = solicitud.articulos().stream()
                .map(a -> PreferenceItemRequest.builder()
                        .id(a.productoId())
                        .title(a.titulo())
                        .quantity(a.cantidad())
                        .unitPrice(a.precioUnitario())
                        .currencyId(MONEDA)
                        .build())
                .toList();

        // Al terminar (bien, mal o pendiente) Mercado Pago regresa al cliente a la página del pedido,
        // que consulta el estado real al backend. Agrega ?payment_id=...&status=... a la URL.
        String regreso = config.urlFrontend() + "/pedido/" + solicitud.pedidoId();
        PreferenceRequest.PreferenceRequestBuilder peticion = PreferenceRequest.builder()
                .items(articulos)
                .externalReference(String.valueOf(solicitud.pedidoId())) // así sabemos de qué venta es cada pago
                .backUrls(PreferenceBackUrlsRequest.builder()
                        .success(regreso).pending(regreso).failure(regreso).build())
                .statementDescriptor("PERFUMES LOLY");

        // auto_return (regresar solo, sin que el cliente pulse "Volver al sitio") únicamente funciona con
        // direcciones https; con http://localhost Mercado Pago rechaza la preferencia.
        if (regreso.startsWith("https://")) {
            peticion.autoReturn("approved");
        }
        // El webhook necesita una URL pública. En local solo existe con un túnel; si no hay, el pago se
        // confirma cuando el cliente regresa a la página del pedido (ver CheckoutService.estado).
        // source_news=webhooks: que avise solo con el formato nuevo (firmado), no también con el antiguo (IPN).
        if (StringUtils.hasText(config.urlNotificaciones())) {
            String url = config.urlNotificaciones();
            peticion.notificationUrl(url + (url.contains("?") ? "&" : "?") + "source_news=webhooks");
        }

        try {
            Preference creada = preferencias.create(peticion.build(), opciones());
            return new Preferencia(creada.getId(), creada.getInitPoint());
        } catch (MPApiException e) {
            log.error("Mercado Pago rechazó la preferencia ({}): {}", e.getStatusCode(),
                    e.getApiResponse() == null ? e.getMessage() : e.getApiResponse().getContent());
            throw new PasarelaNoDisponibleException("No pudimos iniciar el pago con Mercado Pago.", e);
        } catch (MPException e) {
            log.error("No se pudo contactar a Mercado Pago", e);
            throw new PasarelaNoDisponibleException("No pudimos iniciar el pago con Mercado Pago.", e);
        }
    }

    @Override
    public PagoConsultado consultarPago(String paymentId) {
        try {
            Payment pago = pagos.get(Long.valueOf(paymentId), opciones());
            return new PagoConsultado(String.valueOf(pago.getId()), pago.getStatus(), pago.getExternalReference(),
                    pago.getTransactionAmount(), pago.getCurrencyId());
        } catch (MPApiException e) {
            log.error("Mercado Pago no devolvió el pago {} ({})", paymentId, e.getStatusCode());
            throw new PasarelaNoDisponibleException("No pudimos consultar el pago en Mercado Pago.", e);
        } catch (MPException e) {
            log.error("No se pudo contactar a Mercado Pago", e);
            throw new PasarelaNoDisponibleException("No pudimos consultar el pago en Mercado Pago.", e);
        }
    }

    /** El token viaja en cada petición (en lugar de la configuración global estática del SDK). */
    private MPRequestOptions opciones() {
        if (!config.estaConfigurado()) {
            throw new PasarelaNoDisponibleException("El pago en línea todavía no está disponible.");
        }
        return MPRequestOptions.builder().accessToken(config.accessToken()).build();
    }
}
