package mx.perfumesloly.pagos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Compra en línea de punta a punta (flujos.md §1) con una pasarela FALSA: nada sale a internet y podemos
 * decidir qué "responde" Mercado Pago en cada caso.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PagoEnLineaTest.ConfiguracionPrueba.class)
class PagoEnLineaTest {

    /** Mismo valor que perfumesloly.mercado-pago.webhook-secret en application-test.yml. */
    static final String SECRETO = "secreto-webhook-de-prueba";

    /** Imita a Mercado Pago: guarda los pagos que "existen" en su API. */
    static class PasarelaFalsa implements PasarelaPagos {
        final Map<String, PagoConsultado> pagosEnMercadoPago = new ConcurrentHashMap<>();
        final AtomicInteger consultas = new AtomicInteger();

        @Override
        public Preferencia crearPreferencia(SolicitudPreferencia solicitud) {
            return new Preferencia("pref-" + solicitud.pedidoId(), "https://mp.test/pagar/" + solicitud.pedidoId());
        }

        @Override
        public PagoConsultado consultarPago(String paymentId) {
            consultas.incrementAndGet();
            PagoConsultado pago = pagosEnMercadoPago.get(paymentId);
            if (pago == null) throw new PasarelaNoDisponibleException("No existe el pago " + paymentId);
            return pago;
        }
    }

    @TestConfiguration
    static class ConfiguracionPrueba {
        @Bean
        @Primary
        PasarelaFalsa pasarelaFalsa() {
            return new PasarelaFalsa();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasarelaFalsa mercadoPago;

    String admin;

    @BeforeEach
    void iniciarSesion() throws Exception {
        String respuesta = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@prueba.test\",\"password\":\"admin12345\"}"))
                .andReturn().getResponse().getContentAsString();
        admin = json.readTree(respuesta).get("token").asText();
    }

    @Test
    void pagoAprobadoPorWebhookMarcaPagadaYDescuentaStockUnaSolaVez() throws Exception {
        long productoId = productoConStock("Pago Web Uno", 5);

        // 1. Checkout: el mismo producto dos veces se junta (2 + 1 = 3 piezas x 1500 = 4500).
        JsonNode pedido = enviar(post("/api/v1/publico/checkout"), """
                {"nombre":"Lucía","telefono":"55 3000-0001",
                 "items":[{"productoId":%d,"cantidad":2},{"productoId":%d,"cantidad":1}]}"""
                .formatted(productoId, productoId));
        long pedidoId = pedido.get("pedidoId").asLong();
        assertThat(pedido.get("initPoint").asText()).isEqualTo("https://mp.test/pagar/" + pedidoId);

        // Aún no paga: el stock NO baja y el pedido está pendiente.
        assertThat(stock(productoId)).isEqualTo(5);
        mvc.perform(get("/api/v1/publico/pedidos/" + pedidoId + "/estado"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.total").value("4500.00"))
                .andExpect(jsonPath("$.estadoPago").doesNotExist())
                .andExpect(jsonPath("$.clienteNombre").doesNotExist());

        // 2. Mercado Pago aprueba el pago y avisa por webhook (dos veces, como suele pasar).
        mercadoPago.pagosEnMercadoPago.put("9001",
                new PasarelaPagos.PagoConsultado("9001", "approved", String.valueOf(pedidoId), new BigDecimal("4500.00"), "MXN"));
        webhookFirmado("9001").andExpect(status().isOk());
        webhookFirmado("9001").andExpect(status().isOk());

        // 3. Pedido pagado, un solo abono MERCADO_PAGO y el stock bajó una sola vez.
        mvc.perform(get("/api/v1/publico/pedidos/" + pedidoId + "/estado"))
                .andExpect(jsonPath("$.estado").value("PAGADA"))
                .andExpect(jsonPath("$.estadoPago").value("approved"));
        assertThat(stock(productoId)).isEqualTo(2);
        mvc.perform(get("/api/v1/ventas/" + pedidoId).header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.canal").value("WEB"))
                .andExpect(jsonPath("$.saldo").value("0.00"))
                .andExpect(jsonPath("$.abonos.length()").value(1))
                .andExpect(jsonPath("$.abonos[0].metodo").value("MERCADO_PAGO"))
                .andExpect(jsonPath("$.abonos[0].referencia").value("9001"));
    }

    @Test
    void paginaDeRegresoConfirmaElPagoSinWebhookYRechazadoNoPaga() throws Exception {
        long productoId = productoConStock("Pago Web Dos", 3);
        long pedidoId = checkout(productoId, 1);

        // Primero un intento rechazado: sigue pendiente y se informa al cliente.
        mercadoPago.pagosEnMercadoPago.put("9101",
                new PasarelaPagos.PagoConsultado("9101", "rejected", String.valueOf(pedidoId), new BigDecimal("1500.00"), "MXN"));
        mvc.perform(get("/api/v1/publico/pedidos/" + pedidoId + "/estado").param("pagoId", "9101"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.estadoPago").value("rejected"));

        // Reintenta con otra tarjeta y vuelve a la página de regreso: ahora sí queda pagado.
        mercadoPago.pagosEnMercadoPago.put("9102",
                new PasarelaPagos.PagoConsultado("9102", "approved", String.valueOf(pedidoId), new BigDecimal("1500.00"), "MXN"));
        mvc.perform(get("/api/v1/publico/pedidos/" + pedidoId + "/estado").param("pagoId", "9102"))
                .andExpect(jsonPath("$.estado").value("PAGADA"));
        assertThat(stock(productoId)).isEqualTo(2);
    }

    @Test
    void noSeAceptaUnPagoDeOtroPedidoNiPorOtroMontoNiUnWebhookSinFirma() throws Exception {
        long productoId = productoConStock("Pago Web Tres", 3);
        long pedidoId = checkout(productoId, 1);
        long otroPedido = checkout(productoId, 1);

        // Un pago real... pero de OTRO pedido: la página de regreso de este pedido no lo aplica.
        mercadoPago.pagosEnMercadoPago.put("9201",
                new PasarelaPagos.PagoConsultado("9201", "approved", String.valueOf(otroPedido), new BigDecimal("1500.00"), "MXN"));
        mvc.perform(get("/api/v1/publico/pedidos/" + pedidoId + "/estado").param("pagoId", "9201"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"));

        // Un pago aprobado por menos dinero no marca el pedido como pagado.
        mercadoPago.pagosEnMercadoPago.put("9202",
                new PasarelaPagos.PagoConsultado("9202", "approved", String.valueOf(pedidoId), new BigDecimal("1.00"), "MXN"));
        webhookFirmado("9202").andExpect(status().isOk());
        mvc.perform(get("/api/v1/publico/pedidos/" + pedidoId + "/estado"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"));

        // Webhook con firma falsa: 401 y ni siquiera se consulta a Mercado Pago.
        int consultasAntes = mercadoPago.consultas.get();
        mvc.perform(post("/api/v1/publico/webhooks/mercado-pago").param("data.id", "9201").param("type", "payment")
                        .header("x-signature", "ts=1,v1=firmafalsa").header("x-request-id", "abc")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"payment\",\"data\":{\"id\":\"9201\"}}"))
                .andExpect(status().isUnauthorized());
        assertThat(mercadoPago.consultas.get()).isEqualTo(consultasAntes);
        assertThat(stock(productoId)).isEqualTo(3);
    }

    @Test
    void checkoutValidaStockYPedidoPagadoSinPiezasGeneraAlerta() throws Exception {
        long productoId = productoConStock("Pago Web Cuatro", 1);

        // No se puede pedir más de lo que hay.
        mvc.perform(post("/api/v1/publico/checkout").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Lucía","telefono":"5530000001","items":[{"productoId":%d,"cantidad":2}]}"""
                        .formatted(productoId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("STOCK_INSUFICIENTE"));

        // Dos personas piden la última pieza; las dos pagan. La segunda queda pagada pero con alerta.
        long primero = checkout(productoId, 1);
        long segundo = checkout(productoId, 1);
        aprobar("9301", primero);
        aprobar("9302", segundo);
        assertThat(stock(productoId)).isZero();
        mvc.perform(get("/api/v1/alertas").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$[?(@.tipo == 'PEDIDO_SIN_STOCK' && @.referenciaId == %d)]".formatted(segundo)).exists())
                .andExpect(jsonPath("$[?(@.tipo == 'PEDIDO_SIN_STOCK' && @.referenciaId == %d)]".formatted(primero)).doesNotExist());
    }

    @Test
    void firmaSeCalculaComoLaDocumentaMercadoPago() {
        String manifiesto = FirmaWebhook.manifiesto("ABC123", "req-1", "1704908010");
        assertThat(manifiesto).isEqualTo("id:abc123;request-id:req-1;ts:1704908010;");
        String v1 = FirmaWebhook.hmacHex(manifiesto, SECRETO);
        assertThat(FirmaWebhook.esValida("ts=1704908010,v1=" + v1, "req-1", "ABC123", SECRETO)).isTrue();
        assertThat(FirmaWebhook.esValida("ts=1704908011,v1=" + v1, "req-1", "ABC123", SECRETO)).isFalse();
        assertThat(FirmaWebhook.esValida(null, "req-1", "ABC123", SECRETO)).isFalse();
    }

    // --- ayudantes ---

    private void aprobar(String paymentId, long pedidoId) throws Exception {
        mercadoPago.pagosEnMercadoPago.put(paymentId,
                new PasarelaPagos.PagoConsultado(paymentId, "approved", String.valueOf(pedidoId), new BigDecimal("1500.00"), "MXN"));
        webhookFirmado(paymentId).andExpect(status().isOk());
    }

    /** Webhook con la misma firma que pondría Mercado Pago. */
    private org.springframework.test.web.servlet.ResultActions webhookFirmado(String paymentId) throws Exception {
        String ts = "1704908010";
        String v1 = FirmaWebhook.hmacHex(FirmaWebhook.manifiesto(paymentId, "req-" + paymentId, ts), SECRETO);
        return mvc.perform(post("/api/v1/publico/webhooks/mercado-pago")
                .param("data.id", paymentId).param("type", "payment")
                .header("x-signature", "ts=" + ts + ",v1=" + v1).header("x-request-id", "req-" + paymentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"payment.updated\",\"type\":\"payment\",\"data\":{\"id\":\"" + paymentId + "\"}}"));
    }

    private long checkout(long productoId, int cantidad) throws Exception {
        return enviar(post("/api/v1/publico/checkout"), """
                {"nombre":"Lucía","telefono":"5530000001","items":[{"productoId":%d,"cantidad":%d}]}"""
                .formatted(productoId, cantidad)).get("pedidoId").asLong();
    }

    private long productoConStock(String nombre, int piezas) throws Exception {
        long id = enviarComoAdmin(post("/api/v1/productos"), """
                {"nombre":"%s","marca":"Marca","tipo":"ORIGINAL","presentacionMl":100,"precio":"1500.00",
                 "stockMinimo":0}""".formatted(nombre)).get("id").asLong();
        enviarComoAdmin(post("/api/v1/lotes"), """
                {"productoId":%d,"cantidad":%d,"costoUnitario":"800.00","fechaIngreso":"2026-12-01"}"""
                .formatted(id, piezas));
        return id;
    }

    private int stock(long productoId) throws Exception {
        String respuesta = mvc.perform(get("/api/v1/productos/" + productoId).header("Authorization", "Bearer " + admin))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("stock").asInt();
    }

    private JsonNode enviar(MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
        String respuesta = mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta);
    }

    private JsonNode enviarComoAdmin(MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
        return enviar(peticion.header("Authorization", "Bearer " + admin), cuerpo);
    }
}
