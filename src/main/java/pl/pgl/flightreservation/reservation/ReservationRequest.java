package pl.pgl.flightreservation.reservation;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationRequest(
        @NotNull(message = "Identyfikator lotu jest wymagany")
        Long flightId,

        @NotNull(message = "Identyfikator pasażera jest wymagany")
        Long passengerId,

        @NotNull(message = "Numer miejsca jest wymagany")
        @Positive(message = "Numer miejsca musi być liczbą dodatnią")
        Integer seatNumber
) {
}
