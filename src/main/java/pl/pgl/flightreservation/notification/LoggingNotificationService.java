package pl.pgl.flightreservation.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import pl.pgl.flightreservation.reservation.ReservationCreatedEvent;

/** Domyślna implementacja - zamiast wysyłać e-mail, wypisuje jego treść do logów. */
@Service
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationService.class);

    @Override
    public void sendReservationConfirmation(ReservationCreatedEvent reservation) {
        log.info("""
                        [E-MAIL - tryb symulacji, app.mail.enabled=false]
                        Do: {}
                        Temat: {}

                        {}""",
                reservation.passengerEmail(), ReservationEmail.subject(reservation), ReservationEmail.body(reservation));
    }
}
