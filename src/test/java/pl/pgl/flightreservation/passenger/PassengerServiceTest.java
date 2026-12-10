package pl.pgl.flightreservation.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.pgl.flightreservation.common.ConflictException;
import pl.pgl.flightreservation.reservation.ReservationRepository;

@ExtendWith(MockitoExtension.class)
class PassengerServiceTest {

    @Mock
    private PassengerRepository passengerRepository;
    @Mock
    private ReservationRepository reservationRepository;

    private PassengerService service;

    @BeforeEach
    void setUp() {
        service = new PassengerService(passengerRepository, reservationRepository);
    }

    @Test
    void normalizesInputBeforeSaving() {
        when(passengerRepository.saveAndFlush(any(Passenger.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PassengerResponse response = service.create(
                new PassengerRequest(" Jan ", "Kowalski", " Jan.Kowalski@Example.COM ", "+48 600 100 200"));

        assertThat(response.firstName()).isEqualTo("Jan");
        assertThat(response.email()).isEqualTo("jan.kowalski@example.com");
    }

    @Test
    void rejectsDuplicateEmail() {
        when(passengerRepository.existsByEmailIgnoreCase("jan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                new PassengerRequest("Jan", "Kowalski", "jan@example.com", "+48 600 100 200")))
                .isInstanceOf(ConflictException.class);
        verify(passengerRepository, never()).saveAndFlush(any());
    }

    @Test
    void deletesPassengerTogetherWithReservations() {
        Passenger passenger = new Passenger("Jan", "Kowalski", "jan@example.com", "+48 600 100 200");
        ReflectionTestUtils.setField(passenger, "id", 3L);
        when(passengerRepository.findById(3L)).thenReturn(Optional.of(passenger));

        service.delete(3L);

        InOrder order = inOrder(reservationRepository, passengerRepository);
        order.verify(reservationRepository).deleteAllByPassengerId(3L);
        order.verify(passengerRepository).delete(passenger);
    }
}
