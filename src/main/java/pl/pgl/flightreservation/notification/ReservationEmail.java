package pl.pgl.flightreservation.notification;

import java.time.format.DateTimeFormatter;

import pl.pgl.flightreservation.reservation.ReservationCreatedEvent;

/** Treść e-maila z potwierdzeniem rezerwacji, wspólna dla wszystkich implementacji {@link NotificationService}. */
final class ReservationEmail {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private ReservationEmail() {
    }

    static String subject(ReservationCreatedEvent reservation) {
        return "Potwierdzenie rezerwacji " + reservation.reservationNumber();
    }

    static String body(ReservationCreatedEvent reservation) {
        return """
                Dzień dobry %s,

                dziękujemy za dokonanie rezerwacji.

                Numer rezerwacji: %s
                Numer lotu:       %s
                Trasa:            %s -> %s
                Data wylotu:      %s
                Miejsce:          %d

                Życzymy udanej podróży!
                Polska Grupa Lotnicza
                """.formatted(
                reservation.passengerFullName(),
                reservation.reservationNumber(),
                reservation.flightNumber(),
                reservation.departureAirport(),
                reservation.arrivalAirport(),
                reservation.departureTime().format(DATE_FORMAT),
                reservation.seatNumber());
    }
}
