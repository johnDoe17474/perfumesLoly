package mx.perfumesloly.pagos;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Valida el encabezado x-signature que Mercado Pago pone en cada webhook, para saber que el aviso viene de
 * Mercado Pago y no de alguien que conoce la URL.
 *
 * Cómo funciona (https://www.mercadopago.com.mx/developers/es/docs/your-integrations/notifications/webhooks):
 * - x-signature trae "ts=1704908010,v1=618c85345248dd820d5fd456117c2ab2ef8eda45a0282ff693eac24131a5e839".
 * - Se arma el texto "id:{data.id};request-id:{x-request-id};ts:{ts};" (si falta un dato se omite su parte).
 * - Se calcula HMAC-SHA256 de ese texto con la clave secreta del webhook. Si da igual a v1, la firma es válida.
 */
public final class FirmaWebhook {

    private FirmaWebhook() {
    }

    public static boolean esValida(String xSignature, String xRequestId, String dataId, String secreto) {
        if (xSignature == null || secreto == null || secreto.isBlank()) {
            return false;
        }
        String ts = null;
        String v1 = null;
        for (String parte : xSignature.split(",")) {
            String[] claveValor = parte.trim().split("=", 2);
            if (claveValor.length == 2) {
                if (claveValor[0].equals("ts")) ts = claveValor[1];
                if (claveValor[0].equals("v1")) v1 = claveValor[1];
            }
        }
        if (ts == null || v1 == null) {
            return false;
        }
        String esperado = hmacHex(manifiesto(dataId, xRequestId, ts), secreto);
        // Comparación en tiempo constante: no revela cuántos caracteres coinciden.
        return MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                v1.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    /** Texto que Mercado Pago firma. El data.id alfanumérico va en minúsculas, según su documentación. */
    static String manifiesto(String dataId, String xRequestId, String ts) {
        StringBuilder texto = new StringBuilder();
        if (dataId != null && !dataId.isBlank()) texto.append("id:").append(dataId.toLowerCase()).append(';');
        if (xRequestId != null && !xRequestId.isBlank()) texto.append("request-id:").append(xRequestId).append(';');
        texto.append("ts:").append(ts).append(';');
        return texto.toString();
    }

    static String hmacHex(String texto, String secreto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 no disponible", e);
        }
    }
}
