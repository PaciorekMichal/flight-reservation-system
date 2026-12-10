package pl.pgl.flightreservation.reservation;

import java.time.LocalDateTime;

/** Publikowane po utworzeniu rezerwacji; na jego podstawie wysyłany jest e-mail do pasażera. */
public record ReservationCreatedEvent(
        String reservationNumber,
        String flightNumber,
        String departureAirport,
        String arrivalAirport,
        LocalDateTime departureTime,
        int seatNumber,
        String passengerFullName,
        String passengerEmail
) {

    static ReservationCreatedEvent from(Reservation reservation) {
        return new ReservationCreatedEvent(
                reservation.getReservationNumber(),
                reservation.getFlight().getFlightNumber(),
                reservation.getFlight().getDepartureAirport(),
                reservation.getFlight().getArrivalAirport(),
                reservation.getFlight().getDepartureTime(),
                reservation.getSeatNumber(),
                reservation.getPassenger().getFullName(),
                reservation.getPassenger().getEmail());
    }
}
