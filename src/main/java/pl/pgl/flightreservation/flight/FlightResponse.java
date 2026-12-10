package pl.pgl.flightreservation.flight;

import java.time.LocalDateTime;
import java.util.List;

public record FlightResponse(
        Long id,
        String flightNumber,
        String departureAirport,
        String arrivalAirport,
        int durationMinutes,
        TripType tripType,
        LocalDateTime departureTime,
        int seatCount,
        List<Integer> reservedSeats,
        int availableSeatCount,
        boolean departed
) {

    static FlightResponse from(Flight flight, List<Integer> reservedSeats, LocalDateTime now) {
        return new FlightResponse(
                flight.getId(),
                flight.getFlightNumber(),
                flight.getDepartureAirport(),
                flight.getArrivalAirport(),
                flight.getDurationMinutes(),
                flight.getTripType(),
                flight.getDepartureTime(),
                flight.getSeatCount(),
                reservedSeats,
                flight.getSeatCount() - reservedSeats.size(),
                flight.hasDeparted(now));
    }
}
