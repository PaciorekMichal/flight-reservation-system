package pl.pgl.flightreservation.flight;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.pgl.flightreservation.common.ConflictException;
import pl.pgl.flightreservation.common.NotFoundException;
import pl.pgl.flightreservation.reservation.Reservation;
import pl.pgl.flightreservation.reservation.ReservationRepository;

@Service
@Transactional(readOnly = true)
public class FlightService {

    private final FlightRepository flightRepository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;

    public FlightService(FlightRepository flightRepository, ReservationRepository reservationRepository, Clock clock) {
        this.flightRepository = flightRepository;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    public List<FlightResponse> findAll() {
        List<Flight> flights = flightRepository.findAllByOrderByDepartureTimeAsc();
        Map<Long, List<Integer>> reservedSeats = reservationRepository
                .findByFlightIdInOrderBySeatNumber(flights.stream().map(Flight::getId).toList()).stream()
                .collect(Collectors.groupingBy(r -> r.getFlight().getId(),
                        Collectors.mapping(Reservation::getSeatNumber, Collectors.toList())));
        LocalDateTime now = now();
        return flights.stream()
                .map(flight -> FlightResponse.from(flight, reservedSeats.getOrDefault(flight.getId(), List.of()), now))
                .toList();
    }

    public FlightResponse findById(Long id) {
        return toResponse(getFlight(id));
    }

    public List<Integer> findAvailableSeats(Long id) {
        Flight flight = getFlight(id);
        Set<Integer> reserved = new HashSet<>(reservationRepository.findSeatNumbersByFlightId(id));
        return IntStream.rangeClosed(1, flight.getSeatCount())
                .filter(seat -> !reserved.contains(seat))
                .boxed()
                .toList();
    }

    @Transactional
    public FlightResponse create(FlightRequest request) {
        if (flightRepository.existsByFlightNumber(request.flightNumber())) {
            throw duplicateFlightNumber(request.flightNumber());
        }
        Flight flight = new Flight(
                request.flightNumber(),
                request.departureAirport().trim(),
                request.arrivalAirport().trim(),
                request.durationMinutes(),
                request.tripType(),
                request.departureTime(),
                request.seatCount());
        return toResponse(flightRepository.saveAndFlush(flight));
    }

    @Transactional
    public FlightResponse update(Long id, FlightRequest request) {
        Flight flight = getFlight(id);
        if (flightRepository.existsByFlightNumberAndIdNot(request.flightNumber(), id)) {
            throw duplicateFlightNumber(request.flightNumber());
        }
        int highestReservedSeat = reservationRepository.findSeatNumbersByFlightId(id).stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        if (request.seatCount() < highestReservedSeat) {
            throw new ConflictException(
                    "Nie można zmniejszyć liczby miejsc do %d - miejsce %d jest zarezerwowane"
                            .formatted(request.seatCount(), highestReservedSeat));
        }
        flight.setFlightNumber(request.flightNumber());
        flight.setDepartureAirport(request.departureAirport().trim());
        flight.setArrivalAirport(request.arrivalAirport().trim());
        flight.setDurationMinutes(request.durationMinutes());
        flight.setTripType(request.tripType());
        flight.setDepartureTime(request.departureTime());
        flight.setSeatCount(request.seatCount());
        return toResponse(flightRepository.saveAndFlush(flight));
    }

    @Transactional
    public void delete(Long id) {
        Flight flight = getFlight(id);
        reservationRepository.deleteAllByFlightId(id);
        flightRepository.delete(flight);
    }

    private Flight getFlight(Long id) {
        return flightRepository.findById(id).orElseThrow(() -> new NotFoundException("Lot", id));
    }

    private FlightResponse toResponse(Flight flight) {
        List<Integer> reservedSeats = flight.getId() == null
                ? List.of()
                : reservationRepository.findSeatNumbersByFlightId(flight.getId());
        return FlightResponse.from(flight, reservedSeats, now());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static ConflictException duplicateFlightNumber(String flightNumber) {
        return new ConflictException("Lot o numerze %s już istnieje".formatted(flightNumber));
    }
}
