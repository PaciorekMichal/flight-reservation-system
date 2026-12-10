package pl.pgl.flightreservation.reservation;

import java.time.LocalDateTime;

import pl.pgl.flightreservation.flight.Flight;
import pl.pgl.flightreservation.passenger.Passenger;

/**
 * @param departed czy wylot już się odbył (wyliczane z daty wylotu)
 */
public record ReservationResponse(
        Long id,
        String reservationNumber,
        Long flightId,
        String flightNumber,
        String departureAirport,
        String arrivalAirport,
        LocalDateTime departureTime,
        int seatNumber,
        Long passengerId,
        String passengerFullName,
        String passengerEmail,
        String passengerPhoneNumber,
        LocalDateTime createdAt,
        boolean departed
) {

    static ReservationResponse from(Reservation reservation, LocalDateTime now) {
        Flight flight = reservation.getFlight();
        Passenger passenger = reservation.getPassenger();
        return new ReservationResponse(
                reservation.getId(),
                reservation.getReservationNumber(),
                flight.getId(),
                flight.getFlightNumber(),
                flight.getDepartureAirport(),
                flight.getArrivalAirport(),
                flight.getDepartureTime(),
                reservation.getSeatNumber(),
                passenger.getId(),
                passenger.getFullName(),
                passenger.getEmail(),
                passenger.getPhoneNumber(),
                reservation.getCreatedAt(),
                flight.hasDeparted(now));
    }
}
