package pl.pgl.flightreservation.flight;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@DifferentAirports
public record FlightRequest(
        @NotBlank(message = "Numer lotu jest wymagany")
        @Pattern(regexp = "^([A-Z0-9]{2}[0-9]{1,4})?$",
                message = "Numer lotu musi mieć format: 2-znakowy kod linii + 1-4 cyfry, np. LO123")
        String flightNumber,

        @NotBlank(message = "Miejsce wylotu jest wymagane")
        @Size(max = 100, message = "Miejsce wylotu może mieć maksymalnie 100 znaków")
        String departureAirport,

        @NotBlank(message = "Miejsce przylotu jest wymagane")
        @Size(max = 100, message = "Miejsce przylotu może mieć maksymalnie 100 znaków")
        String arrivalAirport,

        @NotNull(message = "Czas trwania lotu jest wymagany")
        @Min(value = 1, message = "Czas trwania lotu musi wynosić co najmniej 1 minutę")
        @Max(value = 1440, message = "Czas trwania lotu nie może przekraczać 1440 minut")
        Integer durationMinutes,

        @NotNull(message = "Typ podróży jest wymagany (ONE_WAY lub ROUND_TRIP)")
        TripType tripType,

        @NotNull(message = "Data i godzina wylotu są wymagane")
        LocalDateTime departureTime,

        @NotNull(message = "Liczba miejsc jest wymagana")
        @Min(value = 1, message = "Lot musi mieć co najmniej 1 miejsce")
        @Max(value = 1000, message = "Lot może mieć maksymalnie 1000 miejsc")
        Integer seatCount
) {
}
