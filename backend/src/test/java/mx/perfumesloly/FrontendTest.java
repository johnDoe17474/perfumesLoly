package mx.perfumesloly;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * La app Angular se sirve desde el mismo servidor que el API (ver ConfiguracionFrontend).
 * En las pruebas, src/test/resources/static/index.html hace el papel del build de Angular.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FrontendTest {

    @Autowired
    MockMvc mvc;

    @Test
    void lasRutasDeAngularDevuelvenLaAppSinIniciarSesion() throws Exception {
        // "/" lo resuelve Spring Boot reenviando a index.html (página de bienvenida).
        mvc.perform(get("/")).andExpect(status().isOk());
        // Recargar una pantalla interna de Angular también debe abrir la app.
        mvc.perform(get("/cobranza/clientes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("app-angular-de-prueba")));
    }

    @Test
    void unaRutaDelApiQueNoExisteNoDevuelveLaApp() throws Exception {
        mvc.perform(get("/api/v1/publico/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }
}
