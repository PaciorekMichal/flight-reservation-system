package pl.pgl.flightreservation.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.pgl.flightreservation.reservation.ReservationCreatedEvent;

@ExtendWith(MockitoExtension.class)
class ReservationNotificationListenerTest {

    private static final ReservationCreatedEvent EVENT = new ReservationCreatedEvent("PGL-ABCDEFGH", "LO281",
            "Warszawa", "Londyn", LocalDateTime.of(2026, 12, 24, 7, 15), 12, "Jan Kowalski", "jan@example.com");

    @Mock
    private NotificationService notificationService;

    @Test
    void sendsConfirmation() {
        new ReservationNotificationListener(notificationService).onReservationCreated(EVENT);

        verify(notificationService).sendReservationConfirmation(EVENT);
    }

    @Test
    void sendingFailureDoesNotPropagate() {
        doThrow(new IllegalStateException("SMTP niedostępny")).when(notificationService).sendReservationConfirmation(EVENT);

        assertThatCode(() -> new ReservationNotificationListener(notificationService).onReservationCreated(EVENT))
                .doesNotThrowAnyException();
    }

    @Test
    void emailContainsRequiredInformation() {
        String body = ReservationEmail.body(EVENT);

        assertThat(ReservationEmail.subject(EVENT)).contains("PGL-ABCDEFGH");
        assertThat(body).contains("PGL-ABCDEFGH", "LO281", "24.12.2026 07:15");
    }
}
