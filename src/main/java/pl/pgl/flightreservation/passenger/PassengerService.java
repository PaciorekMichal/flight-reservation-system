package pl.pgl.flightreservation.passenger;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.pgl.flightreservation.common.ConflictException;
import pl.pgl.flightreservation.common.NotFoundException;
import pl.pgl.flightreservation.reservation.ReservationRepository;

@Service
@Transactional(readOnly = true)
public class PassengerService {

    private final PassengerRepository passengerRepository;
    private final ReservationRepository reservationRepository;

    public PassengerService(PassengerRepository passengerRepository, ReservationRepository reservationRepository) {
        this.passengerRepository = passengerRepository;
        this.reservationRepository = reservationRepository;
    }

    public List<PassengerResponse> findAll() {
        return passengerRepository.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .map(PassengerResponse::from)
                .toList();
    }

    public PassengerResponse findById(Long id) {
        return PassengerResponse.from(getPassenger(id));
    }

    @Transactional
    public PassengerResponse create(PassengerRequest request) {
        String email = normalizeEmail(request.email());
        if (passengerRepository.existsByEmailIgnoreCase(email)) {
            throw duplicateEmail(email);
        }
        Passenger passenger = new Passenger(
                request.firstName().trim(),
                request.lastName().trim(),
                email,
                request.phoneNumber().trim());
        return PassengerResponse.from(passengerRepository.saveAndFlush(passenger));
    }

    @Transactional
    public PassengerResponse update(Long id, PassengerRequest request) {
        Passenger passenger = getPassenger(id);
        String email = normalizeEmail(request.email());
        if (passengerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw duplicateEmail(email);
        }
        passenger.setFirstName(request.firstName().trim());
        passenger.setLastName(request.lastName().trim());
        passenger.setEmail(email);
        passenger.setPhoneNumber(request.phoneNumber().trim());
        return PassengerResponse.from(passengerRepository.saveAndFlush(passenger));
    }

    /** Usuwa pasażera razem ze wszystkimi jego rezerwacjami. */
    @Transactional
    public void delete(Long id) {
        Passenger passenger = getPassenger(id);
        reservationRepository.deleteAllByPassengerId(id);
        passengerRepository.delete(passenger);
    }

    private Passenger getPassenger(Long id) {
        return passengerRepository.findById(id).orElseThrow(() -> new NotFoundException("Pasażer", id));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static ConflictException duplicateEmail(String email) {
        return new ConflictException("Pasażer z adresem email %s już istnieje".formatted(email));
    }
}
