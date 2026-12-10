package pl.pgl.flightreservation.reservation;

import java.time.LocalDateTime;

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
