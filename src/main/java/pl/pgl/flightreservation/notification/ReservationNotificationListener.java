package pl.pgl.flightreservation.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.pgl.flightreservation.reservation.ReservationCreatedEvent;

/**
 * Wysyła potwierdzenie dopiero po zatwierdzeniu transakcji - jeśli zapis rezerwacji się nie powiedzie,
 * pasażer nie dostanie maila. Błąd wysyłki nie wycofuje rezerwacji, jest tylko logowany.
 */
@Component
public class ReservationNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationNotificationListener.class);

    private final NotificationService notificationService;

    public ReservationNotificationListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservationCreated(ReservationCreatedEvent event) {
        try {
            notificationService.sendReservationConfirmation(event);
        } catch (RuntimeException ex) {
            log.error("Nie udało się wysłać potwierdzenia rezerwacji {} na adres {}",
                    event.reservationNumber(), event.passengerEmail(), ex);
        }
    }
}
