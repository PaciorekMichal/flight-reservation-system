package pl.pgl.flightreservation.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import pl.pgl.flightreservation.flight.Flight;
import pl.pgl.flightreservation.flight.FlightRepository;
import pl.pgl.flightreservation.flight.TripType;
import pl.pgl.flightreservation.passenger.Passenger;
import pl.pgl.flightreservation.passenger.PassengerRepository;
import pl.pgl.flightreservation.reservation.Reservation;
import pl.pgl.flightreservation.reservation.ReservationRepository;
import pl.pgl.flightreservation.reservation.ReservationRequest;
import pl.pgl.flightreservation.reservation.ReservationService;

/**
 * Dane przykładowe ładowane przy starcie aplikacji (wyłączone w profilu "test").
 * Daty lotów są liczone względem dnia uruchomienia, więc dane zawsze wyglądają aktualnie.
 */
@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;
    private final Clock clock;

    public DataInitializer(FlightRepository flightRepository, PassengerRepository passengerRepository,
                           ReservationRepository reservationRepository, ReservationService reservationService,
                           Clock clock) {
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.reservationRepository = reservationRepository;
        this.reservationService = reservationService;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (flightRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);

        Flight warsawLondon = flightRepository.save(new Flight("LO281", "Warszawa (WAW)", "Londyn (LHR)", 155,
                TripType.ROUND_TRIP, today.plusDays(7).atTime(7, 15), 30));
        Flight warsawNewYork = flightRepository.save(new Flight("LO26", "Warszawa (WAW)", "Nowy Jork (JFK)", 590,
                TripType.ONE_WAY, today.plusDays(14).atTime(16, 5), 50));
        Flight krakowGdansk = flightRepository.save(new Flight("LO3901", "Kraków (KRK)", "Gdańsk (GDN)", 65,
                TripType.ONE_WAY, today.plusDays(2).atTime(LocalTime.of(10, 40)), 20));
        Flight pastFlight = flightRepository.save(new Flight("LO135", "Warszawa (WAW)", "Paryż (CDG)", 140,
                TripType.ROUND_TRIP, today.minusDays(3).atTime(9, 0), 30));

        Passenger jan = passengerRepository.save(
                new Passenger("Jan", "Kowalski", "jan.kowalski@example.com", "+48 600 100 200"));
        Passenger anna = passengerRepository.save(
                new Passenger("Anna", "Nowak", "anna.nowak@example.com", "+48 601 200 300"));
        passengerRepository.save(
                new Passenger("Piotr", "Wiśniewski", "piotr.wisniewski@example.com", "+48 602 300 400"));

        reservationService.create(new ReservationRequest(warsawLondon.getId(), jan.getId(), 12));
        reservationService.create(new ReservationRequest(warsawNewYork.getId(), anna.getId(), 3));
        reservationService.create(new ReservationRequest(krakowGdansk.getId(), jan.getId(), 1));
        // Lot, który już się odbył, nie przyjmuje nowych rezerwacji, więc historyczną rezerwację zapisujemy bezpośrednio.
        reservationRepository.save(new Reservation("PGL-HIST0001", pastFlight, anna, 7,
                LocalDateTime.now(clock).minusDays(30)));

        log.info("Załadowano dane przykładowe: {} loty, {} pasażerów, {} rezerwacje",
                flightRepository.count(), passengerRepository.count(), reservationRepository.count());
    }
}
