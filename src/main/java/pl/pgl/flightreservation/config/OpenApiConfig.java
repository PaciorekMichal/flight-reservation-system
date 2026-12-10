package pl.pgl.flightreservation.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI flightReservationOpenApi() {
        return new OpenAPI().info(new Info()
                .title("PGL - System rezerwacji lotów")
                .description("CRUD lotów, pasażerów i rezerwacji")
                .version("1.0"));
    }
}
