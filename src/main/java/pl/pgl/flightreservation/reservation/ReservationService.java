package pl.pgl.flightreservation.reservation;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.pgl.flightreservation.common.ConflictException;
import pl.pgl.flightreservation.common.InvalidRequestException;
import pl.pgl.flightreservation.common.NotFoundException;
import pl.pgl.flightreservation.flight.Flight;
import pl.pgl.flightreservation.flight.FlightRepository;
import pl.pgl.flightreservation.passenger.Passenger;
import pl.pgl.flightreservation.passenger.PassengerRepository;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final ReservationNumberGenerator numberGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ReservationService(ReservationRepository reservationRepository, FlightRepository flightRepository,
                              PassengerRepository passengerRepository, ReservationNumberGenerator numberGenerator,
                              ApplicationEventPublisher eventPublisher, Clock clock) {
        this.reservationRepository = reservationRepository;
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.numberGenerator = numberGenerator;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public List<ReservationResponse> findAll() {
        LocalDateTime now = now();
        return reservationRepository.findAllWithDetails().stream()
                .map(reservation -> ReservationResponse.from(reservation, now))
                .toList();
    }

    public ReservationResponse findById(Long id) {
        return ReservationResponse.from(getReservation(id), now());
    }

    /**
     * Tworzy rezerwację po sprawdzeniu, że lot się jeszcze nie odbył, a miejsce istnieje i jest wolne.
     * E-mail z potwierdzeniem jest wysyłany dopiero po zatwierdzeniu transakcji.
     */
    @Transactional
    public ReservationResponse create(ReservationRequest request) {
        Flight flight = getFlight(request.flightId());
        Passenger passenger = getPassenger(request.passengerId());
        LocalDateTime now = now();
        validateSeat(flight, request.seatNumber(), null, now);

        Reservation reservation = new Reservation(
                generateUniqueNumber(), flight, passenger, request.seatNumber(), now);
        reservation = reservationRepository.saveAndFlush(reservation);

        eventPublisher.publishEvent(ReservationCreatedEvent.from(reservation));
        return ReservationResponse.from(reservation, now);
    }

    @Transactional
    public ReservationResponse update(Long id, ReservationRequest request) {
        Reservation reservation = getReservation(id);
        LocalDateTime now = now();
        if (reservation.getFlight().hasDeparted(now)) {
            throw new ConflictException("Nie można zmienić rezerwacji %s - lot %s już się odbył"
                    .formatted(reservation.getReservationNumber(), reservation.getFlight().getFlightNumber()));
        }
        Flight flight = getFlight(request.flightId());
        Passenger passenger = getPassenger(request.passengerId());
        validateSeat(flight, request.seatNumber(), id, now);

        reservation.setFlight(flight);
        reservation.setPassenger(passenger);
        reservation.setSeatNumber(request.seatNumber());
        return ReservationResponse.from(reservationRepository.saveAndFlush(reservation), now);
    }

    @Transactional
    public void delete(Long id) {
        reservationRepository.delete(getReservation(id));
    }

    private void validateSeat(Flight flight, int seatNumber, Long reservationId, LocalDateTime now) {
        if (flight.hasDeparted(now)) {
            throw new ConflictException("Lot %s już się odbył - nie można rezerwować na niego miejsc"
                    .formatted(flight.getFlightNumber()));
        }
        if (!flight.hasSeat(seatNumber)) {
            throw new InvalidRequestException("Miejsce %d nie istnieje - lot %s ma miejsca od 1 do %d"
                    .formatted(seatNumber, flight.getFlightNumber(), flight.getSeatCount()));
        }
        boolean taken = reservationId == null
                ? reservationRepository.existsByFlightIdAndSeatNumber(flight.getId(), seatNumber)
                : reservationRepository.existsByFlightIdAndSeatNumberAndIdNot(flight.getId(), seatNumber, reservationId);
        if (taken) {
            throw new ConflictException("Miejsce %d w locie %s jest już zarezerwowane"
                    .formatted(seatNumber, flight.getFlightNumber()));
        }
    }

    private String generateUniqueNumber() {
        String number;
        do {
            number = numberGenerator.generate();
        } while (reservationRepository.existsByReservationNumber(number));
        return number;
    }

    private Reservation getReservation(Long id) {
        return reservationRepository.findByIdWithDetails(id).orElseThrow(() -> new NotFoundException("Rezerwacja", id));
    }

    private Flight getFlight(Long id) {
        return flightRepository.findById(id).orElseThrow(() -> new NotFoundException("Lot", id));
    }

    private Passenger getPassenger(Long id) {
        return passengerRepository.findById(id).orElseThrow(() -> new NotFoundException("Pasażer", id));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
