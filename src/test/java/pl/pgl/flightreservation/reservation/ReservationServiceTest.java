package pl.pgl.flightreservation.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import pl.pgl.flightreservation.common.ConflictException;
import pl.pgl.flightreservation.common.InvalidRequestException;
import pl.pgl.flightreservation.common.NotFoundException;
import pl.pgl.flightreservation.flight.Flight;
import pl.pgl.flightreservation.flight.FlightRepository;
import pl.pgl.flightreservation.flight.TripType;
import pl.pgl.flightreservation.passenger.Passenger;
import pl.pgl.flightreservation.passenger.PassengerRepository;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 12, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.atZone(ZoneId.of("Europe/Warsaw")).toInstant(),
            ZoneId.of("Europe/Warsaw"));

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private FlightRepository flightRepository;
    @Mock
    private PassengerRepository passengerRepository;
    @Mock
    private ReservationNumberGenerator numberGenerator;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ReservationService service;
    private Flight futureFlight;
    private Flight departedFlight;
    private Passenger passenger;

    @BeforeEach
    void setUp() {
        service = new ReservationService(reservationRepository, flightRepository, passengerRepository,
                numberGenerator, eventPublisher, CLOCK);
        futureFlight = withId(new Flight("LO281", "Warszawa", "Londyn", 155, TripType.ONE_WAY,
                NOW.plusDays(5), 30), 1L);
        departedFlight = withId(new Flight("LO135", "Warszawa", "Paryż", 140, TripType.ROUND_TRIP,
                NOW.minusHours(1), 30), 2L);
        passenger = withId(new Passenger("Jan", "Kowalski", "jan@example.com", "+48 600 100 200"), 10L);
    }

    @Test
    void createsReservationAndPublishesNotificationEvent() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 12)).thenReturn(false);
        when(numberGenerator.generate()).thenReturn("PGL-ABCDEFGH");
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> withId(invocation.getArgument(0), 100L));

        ReservationResponse response = service.create(new ReservationRequest(1L, 10L, 12));

        assertThat(response.reservationNumber()).isEqualTo("PGL-ABCDEFGH");
        assertThat(response.flightNumber()).isEqualTo("LO281");
        assertThat(response.seatNumber()).isEqualTo(12);
        assertThat(response.passengerFullName()).isEqualTo("Jan Kowalski");
        assertThat(response.departed()).isFalse();

        ArgumentCaptor<ReservationCreatedEvent> event = ArgumentCaptor.forClass(ReservationCreatedEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue().reservationNumber()).isEqualTo("PGL-ABCDEFGH");
        assertThat(event.getValue().flightNumber()).isEqualTo("LO281");
        assertThat(event.getValue().departureTime()).isEqualTo(NOW.plusDays(5));
        assertThat(event.getValue().passengerEmail()).isEqualTo("jan@example.com");
    }

    @Test
    void regeneratesReservationNumberWhenAlreadyUsed() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));
        when(numberGenerator.generate()).thenReturn("PGL-TAKEN111", "PGL-FREE2222");
        when(reservationRepository.existsByReservationNumber("PGL-TAKEN111")).thenReturn(true);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> withId(invocation.getArgument(0), 100L));

        ReservationResponse response = service.create(new ReservationRequest(1L, 10L, 12));

        assertThat(response.reservationNumber()).isEqualTo("PGL-FREE2222");
    }

    @Test
    void rejectsAlreadyReservedSeat() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 12)).thenReturn(true);

        assertThatThrownBy(() -> service.create(new ReservationRequest(1L, 10L, 12)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Miejsce 12");
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void rejectsSeatOutsideFlightCapacity() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));

        assertThatThrownBy(() -> service.create(new ReservationRequest(1L, 10L, 31)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("od 1 do 30");
    }

    @Test
    void rejectsNonExistentFlight() {
        when(flightRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new ReservationRequest(99L, 10L, 1)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Lot o identyfikatorze 99");
    }

    @Test
    void rejectsNonExistentPassenger() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new ReservationRequest(1L, 99L, 1)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Pasażer o identyfikatorze 99");
    }

    @Test
    void rejectsReservationForDepartedFlight() {
        when(flightRepository.findById(2L)).thenReturn(Optional.of(departedFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));

        assertThatThrownBy(() -> service.create(new ReservationRequest(2L, 10L, 1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("już się odbył");
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void updateAllowsKeepingOwnSeat() {
        Reservation reservation = withId(new Reservation("PGL-ABCDEFGH", futureFlight, passenger, 12, NOW), 100L);
        when(reservationRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(reservation));
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumberAndIdNot(1L, 12, 100L)).thenReturn(false);
        when(reservationRepository.saveAndFlush(reservation)).thenReturn(reservation);

        ReservationResponse response = service.update(100L, new ReservationRequest(1L, 10L, 12));

        assertThat(response.seatNumber()).isEqualTo(12);
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void updateRejectsSeatTakenByAnotherReservation() {
        Reservation reservation = withId(new Reservation("PGL-ABCDEFGH", futureFlight, passenger, 12, NOW), 100L);
        when(reservationRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(reservation));
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight));
        when(passengerRepository.findById(10L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumberAndIdNot(1L, 5, 100L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(100L, new ReservationRequest(1L, 10L, 5)))
                .isInstanceOf(ConflictException.class);
        assertThat(reservation.getSeatNumber()).isEqualTo(12);
    }

    @Test
    void updateRejectsReservationOfDepartedFlight() {
        Reservation reservation = withId(new Reservation("PGL-ABCDEFGH", departedFlight, passenger, 3, NOW), 100L);
        when(reservationRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.update(100L, new ReservationRequest(1L, 10L, 4)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("już się odbył");
    }

    @Test
    void marksReservationAsDepartedWhenFlightDeparted() {
        Reservation reservation = withId(new Reservation("PGL-ABCDEFGH", departedFlight, passenger, 3, NOW), 100L);
        when(reservationRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(reservation));

        assertThat(service.findById(100L).departed()).isTrue();
    }

    @Test
    void deleteOfMissingReservationThrowsNotFound() {
        when(reservationRepository.findByIdWithDetails(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5L)).isInstanceOf(NotFoundException.class);
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
