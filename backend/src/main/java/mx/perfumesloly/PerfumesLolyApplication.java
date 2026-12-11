package mx.perfumesloly;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PerfumesLolyApplication {

    public static void main(String[] args) {
        SpringApplication.run(PerfumesLolyApplication.class, args);
    }
}
