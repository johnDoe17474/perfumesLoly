package mx.perfumesloly.pagos;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import mx.perfumesloly.pagos.dto.PagoDtos.*;

/** Endpoints públicos del pago en línea (docs/tecnico/api.md, "Tienda pública"). */
@RestController
@RequestMapping("/api/v1/publico")
public class PagoController {

    private static final Logger log = LoggerFactory.getLogger(PagoController.class);

    private final CheckoutService checkout;
    private final PropiedadesMercadoPago config;

    public PagoController(CheckoutService checkout, PropiedadesMercadoPago config) {
        this.checkout = checkout;
        this.config = config;
    }

    /** Carrito + nombre + teléfono → pedido y dirección de pago de Mercado Pago. */
    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest datos) {
        return checkout.crearPedido(datos);
    }

    /** pagoId (opcional) es el payment_id que Mercado Pago agrega a la URL de regreso. */
    @GetMapping("/pedidos/{id}/estado")
    public EstadoPedidoResponse estado(@PathVariable Long id, @RequestParam(required = false) String pagoId) {
        return checkout.estado(id, soloDigitos(pagoId));
    }

    /**
     * Aviso de Mercado Pago (webhook). Llega como POST ?data.id=123&type=payment con un JSON parecido a
     * {"type":"payment","data":{"id":"123"}}. Respondemos 200 rápido; si respondemos otra cosa, Mercado Pago
     * lo reintenta más tarde.
     */
    @PostMapping("/webhooks/mercado-pago")
    public ResponseEntity<Void> webhook(@RequestParam(name = "data.id", required = false) String dataIdUrl,
                                        @RequestParam(required = false) String type,
                                        @RequestHeader(name = "x-signature", required = false) String firma,
                                        @RequestHeader(name = "x-request-id", required = false) String requestId,
                                        @RequestBody(required = false) Map<String, Object> cuerpo) {
        String tipo = type != null ? type : texto(cuerpo, "type");
        String dataId = dataIdUrl != null ? dataIdUrl : idDelCuerpo(cuerpo);

        if (config.tieneSecretoWebhook() && !FirmaWebhook.esValida(firma, requestId, dataId, config.webhookSecret())) {
            log.warn("Webhook de Mercado Pago con firma inválida (data.id={}). Se ignora.", dataId);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        // Solo nos interesan los pagos. Otros avisos (merchant_order, etc.) se contestan 200 y se ignoran.
        String paymentId = soloDigitos(dataId);
        if ("payment".equals(tipo) && paymentId != null) {
            checkout.procesarAviso(paymentId);
        }
        return ResponseEntity.ok().build();
    }

    /** Los ids de pago de Mercado Pago son números; cualquier otra cosa (p. ej. "null") se descarta. */
    private static String soloDigitos(String valor) {
        return valor != null && valor.matches("\\d{1,20}") ? valor : null;
    }

    private static String texto(Map<String, Object> cuerpo, String clave) {
        Object valor = cuerpo == null ? null : cuerpo.get(clave);
        return valor == null ? null : String.valueOf(valor);
    }

    private static String idDelCuerpo(Map<String, Object> cuerpo) {
        return cuerpo != null && cuerpo.get("data") instanceof Map<?, ?> data && data.get("id") != null
                ? String.valueOf(data.get("id"))
                : null;
    }
}
