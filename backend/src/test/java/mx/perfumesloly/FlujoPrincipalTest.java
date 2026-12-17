package mx.perfumesloly;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Prueba de punta a punta de los flujos principales contra una base H2 (modo MySQL) creada con las
 * mismas migraciones Flyway que producción.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FlujoPrincipalTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    String admin;

    @BeforeEach
    void iniciarSesion() throws Exception {
        admin = login("admin@prueba.test", "admin12345");
    }

    @Test
    void sinTokenResponde401YVendedorNoPuedeCrearProductos() throws Exception {
        mvc.perform(get("/api/v1/productos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@prueba.test\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"));

        enviar(post("/api/v1/usuarios"), admin, """
                {"nombre":"Vendedora","email":"vende@prueba.test","password":"vende12345","rol":"VENDEDOR"}""");
        String vendedor = login("vende@prueba.test", "vende12345");

        mvc.perform(conJson(post("/api/v1/productos"), vendedor, producto("Prohibido", null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
        mvc.perform(get("/api/v1/auth/yo").header("Authorization", "Bearer " + vendedor))
                .andExpect(jsonPath("$.rol").value("VENDEDOR"));
    }

    @Test
    void ventaACreditoConAbonosStockYAlertas() throws Exception {
        long productoId = enviar(post("/api/v1/productos"), admin, producto("Bleu Test", 5)).get("id").asLong();
        enviar(post("/api/v1/lotes"), admin, """
                {"productoId":%d,"cantidad":10,"costoUnitario":"800.00","fechaIngreso":"2026-12-01"}"""
                .formatted(productoId));

        // El catálogo público muestra "disponible" pero no el stock exacto.
        mvc.perform(get("/api/v1/publico/productos/" + productoId))
                .andExpect(jsonPath("$.disponible").value(true))
                .andExpect(jsonPath("$.stock").doesNotExist())
                .andExpect(jsonPath("$.precio").value("1500.00"));

        long clienteId = enviar(post("/api/v1/clientes"), admin,
                "{\"nombre\":\"Ana\",\"telefono\":\"55 1111-2222\"}").get("id").asLong();

        // Venta a crédito: 3 x 1500 = 4500, abono inicial 500 → saldo 4000.
        JsonNode venta = enviar(post("/api/v1/ventas"), admin, """
                {"clienteId":%d,"tipoPago":"CREDITO","metodoPago":"EFECTIVO","abonoInicial":"500.00",
                 "items":[{"productoId":%d,"cantidad":3}]}""".formatted(clienteId, productoId));
        long ventaId = venta.get("id").asLong();
        org.assertj.core.api.Assertions.assertThat(venta.get("saldo").asText()).isEqualTo("4000.00");
        org.assertj.core.api.Assertions.assertThat(venta.get("estado").asText()).isEqualTo("PENDIENTE_PAGO");

        mvc.perform(get("/api/v1/cobranza/deudores").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$[?(@.clienteId == %d)].totalAdeudado".formatted(clienteId)).value("4000.00"));
        mvc.perform(get("/api/v1/clientes/" + clienteId).header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.saldo").value("4000.00"));

        // No se puede abonar más que el saldo.
        mvc.perform(conJson(post("/api/v1/ventas/" + ventaId + "/abonos"), admin,
                        "{\"monto\":\"5000.00\",\"metodo\":\"TRANSFERENCIA\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ABONO_MAYOR_A_SALDO"));

        enviar(post("/api/v1/ventas/" + ventaId + "/abonos"), admin,
                "{\"monto\":\"4000.00\",\"metodo\":\"TRANSFERENCIA\",\"referencia\":\"FOLIO-1\"}");
        mvc.perform(get("/api/v1/ventas/" + ventaId).header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.estado").value("PAGADA"))
                .andExpect(jsonPath("$.saldo").value("0.00"));

        // Sin stock suficiente no se guarda nada (la transacción se revierte).
        mvc.perform(conJson(post("/api/v1/ventas"), admin, """
                        {"clienteId":%d,"tipoPago":"CONTADO","metodoPago":"EFECTIVO",
                         "items":[{"productoId":%d,"cantidad":100}]}""".formatted(clienteId, productoId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("STOCK_INSUFICIENTE"));

        // Quedan 7 piezas; tras una muestra de 3 quedan 4 ≤ mínimo 5 → alerta de stock bajo.
        enviar(post("/api/v1/inventario/muestras"), admin,
                "{\"productoId\":%d,\"cantidad\":3,\"motivo\":\"Decants de prueba\"}".formatted(productoId));
        mvc.perform(get("/api/v1/productos/" + productoId).header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.stock").value(4));
        mvc.perform(get("/api/v1/alertas").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$[?(@.tipo == 'STOCK_BAJO')].referenciaId", hasItem((int) productoId)));
    }

    @Test
    void telefonoSeNormalizaYNoSeRepite() throws Exception {
        enviar(post("/api/v1/clientes"), admin, "{\"nombre\":\"Luis\",\"telefono\":\"(55) 3333 4444\"}");
        mvc.perform(conJson(post("/api/v1/clientes"), admin, "{\"nombre\":\"Otro\",\"telefono\":\"5533334444\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("TELEFONO_DUPLICADO"));
        mvc.perform(conJson(post("/api/v1/clientes"), admin, "{\"nombre\":\"Corto\",\"telefono\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[0].campo").value("telefono"));
    }

    // ---- utilidades ----

    private String login(String email, String password) throws Exception {
        String respuesta = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("token").asText();
    }

    @Test
    void galeriaDeFotosConCompatibilidadDeImagenUrl() throws Exception {
        // Cliente anterior: solo manda imagenUrl -> queda como única foto de la galería.
        String soloUrl = producto("Con foto", null).replace("}", ",\"imagenUrl\":\"https://fotos.test/a.jpg\"}");
        long id = enviar(post("/api/v1/productos"), admin, soloUrl).get("id").asLong();
        mvc.perform(get("/api/v1/publico/productos/" + id))
                .andExpect(jsonPath("$.imagenUrl").value("https://fotos.test/a.jpg"))
                .andExpect(jsonPath("$.imagenes", contains("https://fotos.test/a.jpg")));

        // Cliente nuevo: manda la galería en orden; la primera pasa a ser la principal y se quitan repetidas.
        String conGaleria = producto("Con foto", null).replace("}",
                ",\"imagenes\":[\"https://fotos.test/b.jpg\",\"https://fotos.test/c.jpg\",\"https://fotos.test/b.jpg\"]}");
        enviar(put("/api/v1/productos/" + id), admin, conGaleria);
        mvc.perform(get("/api/v1/publico/productos/" + id))
                .andExpect(jsonPath("$.imagenUrl").value("https://fotos.test/b.jpg"))
                .andExpect(jsonPath("$.imagenes", contains("https://fotos.test/b.jpg", "https://fotos.test/c.jpg")));

        // Galería vacía: el producto se queda sin foto.
        enviar(put("/api/v1/productos/" + id), admin, producto("Con foto", null).replace("}", ",\"imagenes\":[]}"));
        mvc.perform(get("/api/v1/productos/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.imagenUrl").value(nullValue()))
                .andExpect(jsonPath("$.imagenes", empty()));
    }

    @Test
    void fichaOlfativaSoloAceptaValoresDelCatalogo() throws Exception {
        mvc.perform(get("/api/v1/publico/productos/opciones-ficha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familias", hasItem("Amaderada")))
                .andExpect(jsonPath("$.temporadas", hasItem("Todo el año")));

        // "noche, Día" se guarda escrito como en el catálogo y en su orden.
        long id = enviar(post("/api/v1/productos"), admin, producto("Con ficha", null)).get("id").asLong();
        mvc.perform(get("/api/v1/publico/productos/" + id))
                .andExpect(jsonPath("$.familiaOlfativa").value("Amaderada"))
                .andExpect(jsonPath("$.ocasion").value("Día, Noche"));

        // Un valor que no está en el catálogo se rechaza.
        mvc.perform(conJson(put("/api/v1/productos/" + id), admin,
                        producto("Con ficha", null).replace("\"Amaderada\"", "\"Marina\"")))
                .andExpect(status().isBadRequest());
    }

    private MockHttpServletRequestBuilder conJson(MockHttpServletRequestBuilder peticion, String token, String cuerpo) {
        return peticion.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    /** Envía la petición y exige un 2xx; devuelve el JSON de respuesta. */
    private JsonNode enviar(MockHttpServletRequestBuilder peticion, String token, String cuerpo) throws Exception {
        String respuesta = mvc.perform(conJson(peticion, token, cuerpo))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta);
    }

    private static String producto(String nombre, Integer stockMinimo) {
        return """
                {"nombre":"%s","marca":"Marca","tipo":"ORIGINAL","presentacionMl":100,"precio":"1500.00",
                 "stockMinimo":%s,"familiaOlfativa":"Amaderada","ocasion":"noche, Día"}"""
                .formatted(nombre, stockMinimo);
    }
}
