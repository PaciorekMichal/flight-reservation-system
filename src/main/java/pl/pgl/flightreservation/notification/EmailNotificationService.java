package pl.pgl.flightreservation.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import pl.pgl.flightreservation.reservation.ReservationCreatedEvent;

/** Wysyła e-mail przez SMTP skonfigurowany właściwościami spring.mail.* (włączane przez app.mail.enabled=true). */
@Service
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
public class EmailNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final String from;

    public EmailNotificationService(JavaMailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void sendReservationConfirmation(ReservationCreatedEvent reservation) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(reservation.passengerEmail());
        message.setSubject(ReservationEmail.subject(reservation));
        message.setText(ReservationEmail.body(reservation));
        mailSender.send(message);
        log.info("Wysłano potwierdzenie rezerwacji {} na adres {}",
                reservation.reservationNumber(), reservation.passengerEmail());
    }
}
