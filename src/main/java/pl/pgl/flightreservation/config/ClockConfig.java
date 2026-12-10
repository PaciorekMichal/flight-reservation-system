package pl.pgl.flightreservation.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Zegar wstrzykiwany do serwisów, dzięki czemu logikę zależną od czasu można testować. */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
