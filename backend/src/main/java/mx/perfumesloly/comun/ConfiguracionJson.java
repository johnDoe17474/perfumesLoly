package mx.perfumesloly.comun;

import java.math.BigDecimal;

import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

@Configuration
public class ConfiguracionJson {

    /**
     * Los montos salen como texto ("1250.00") para que JavaScript no pierda precisión con decimales.
     * Al recibir, Jackson acepta tanto "1250.00" como 1250.00.
     */
    @Bean
    Jackson2ObjectMapperBuilderCustomizer montosComoTexto() {
        return builder -> builder.serializerByType(BigDecimal.class, ToStringSerializer.instance);
    }
}
