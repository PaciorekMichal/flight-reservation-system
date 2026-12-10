package pl.pgl.flightreservation.flight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.pgl.flightreservation.common.ConflictException;
import pl.pgl.flightreservation.common.NotFoundException;
import pl.pgl.flightreservation.reservation.ReservationRepository;

@ExtendWith(MockitoExtension.class)
class FlightServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 12, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.atZone(ZoneId.of("Europe/Warsaw")).toInstant(),
            ZoneId.of("Europe/Warsaw"));

    @Mock
    private FlightRepository flightRepository;
    @Mock
    private ReservationRepository reservationRepository;

    private FlightService service;
    private Flight flight;

    @BeforeEach
    void setUp() {
        service = new FlightService(flightRepository, reservationRepository, CLOCK);
        flight = new Flight("LO281", "Warszawa", "Londyn", 155, TripType.ONE_WAY, NOW.plusDays(1), 5);
        ReflectionTestUtils.setField(flight, "id", 1L);
    }

    @Test
    void rejectsDuplicateFlightNumber() {
        when(flightRepository.existsByFlightNumber("LO281")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("LO281", 30)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("LO281");
        verify(flightRepository, never()).saveAndFlush(any());
    }

    @Test
    void returnsOnlyFreeSeats() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.findSeatNumbersByFlightId(1L)).thenReturn(List.of(2, 4));

        assertThat(service.findAvailableSeats(1L)).containsExactly(1, 3, 5);
    }

    @Test
    void responseContainsReservedSeatsAndDepartureState() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.findSeatNumbersByFlightId(1L)).thenReturn(List.of(2, 4));

        FlightResponse response = service.findById(1L);

        assertThat(response.reservedSeats()).containsExactly(2, 4);
        assertThat(response.availableSeatCount()).isEqualTo(3);
        assertThat(response.departed()).isFalse();
    }

    @Test
    void cannotShrinkSeatCountBelowReservedSeat() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.findSeatNumbersByFlightId(1L)).thenReturn(List.of(2, 4));

        assertThatThrownBy(() -> service.update(1L, request("LO281", 3)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("miejsce 4");
        assertThat(flight.getSeatCount()).isEqualTo(5);
    }

    @Test
    void deletesFlightTogetherWithReservations() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));

        service.delete(1L);

        InOrder order = inOrder(reservationRepository, flightRepository);
        order.verify(reservationRepository).deleteAllByFlightId(1L);
        order.verify(flightRepository).delete(flight);
    }

    @Test
    void missingFlightThrowsNotFound() {
        when(flightRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(7L)).isInstanceOf(NotFoundException.class);
    }

    private static FlightRequest request(String flightNumber, int seatCount) {
        return new FlightRequest(flightNumber, "Warszawa", "Londyn", 155, TripType.ONE_WAY,
                NOW.plusDays(1), seatCount);
    }
}
