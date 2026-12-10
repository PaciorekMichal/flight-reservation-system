package pl.pgl.flightreservation.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Powiadomienia e-mail są wysyłane asynchronicznie, żeby wolny serwer SMTP nie spowalniał API. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
