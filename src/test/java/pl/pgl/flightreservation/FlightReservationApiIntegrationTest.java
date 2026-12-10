package pl.pgl.flightreservation;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pl.pgl.flightreservation.flight.FlightRepository;
import pl.pgl.flightreservation.notification.NotificationService;
import pl.pgl.flightreservation.passenger.PassengerRepository;
import pl.pgl.flightreservation.reservation.ReservationRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FlightReservationApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private FlightRepository flightRepository;
    @Autowired
    private PassengerRepository passengerRepository;

    @MockitoBean
    private NotificationService notificationService;

    @BeforeEach
    void cleanDatabase() {
        reservationRepository.deleteAll();
        flightRepository.deleteAll();
        passengerRepository.deleteAll();
    }

    @Test
    void fullReservationFlow() throws Exception {
        long flightId = createFlight("LO281", LocalDateTime.now().plusDays(7), 10);
        long passengerId = createPassenger("jan.kowalski@example.com");

        String reservationJson = postJson("/api/reservations", reservation(flightId, passengerId, 5))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("/api/reservations/\\d+")))
                .andExpect(jsonPath("$.reservationNumber", matchesPattern("PGL-[A-Z0-9]{8}")))
                .andExpect(jsonPath("$.flightNumber").value("LO281"))
                .andExpect(jsonPath("$.seatNumber").value(5))
                .andExpect(jsonPath("$.passengerFullName").value("Jan Kowalski"))
                .andExpect(jsonPath("$.passengerEmail").value("jan.kowalski@example.com"))
                .andExpect(jsonPath("$.passengerPhoneNumber").value("+48 600 100 200"))
                .andExpect(jsonPath("$.departed").value(false))
                .andReturn().getResponse().getContentAsString();
        String reservationNumber = JsonPath.read(reservationJson, "$.reservationNumber");
        long reservationId = ((Number) JsonPath.read(reservationJson, "$.id")).longValue();

        verify(notificationService, timeout(2000)).sendReservationConfirmation(
                argThat(event -> event.reservationNumber().equals(reservationNumber)
                        && event.flightNumber().equals("LO281")
                        && event.passengerEmail().equals("jan.kowalski@example.com")));

        mockMvc.perform(get("/api/flights/{id}/available-seats", flightId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath("$", not(hasItem(5))));
        mockMvc.perform(get("/api/flights/{id}", flightId))
                .andExpect(jsonPath("$.reservedSeats[0]").value(5))
                .andExpect(jsonPath("$.availableSeatCount").value(9));

        putJson("/api/reservations/" + reservationId, reservation(flightId, passengerId, 6))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatNumber").value(6))
                .andExpect(jsonPath("$.reservationNumber").value(reservationNumber));

        mockMvc.perform(delete("/api/reservations/{id}", reservationId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reservations/{id}", reservationId)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsAlreadyReservedSeatWithConflict() throws Exception {
        long flightId = createFlight("LO281", LocalDateTime.now().plusDays(7), 10);
        long first = createPassenger("jan@example.com");
        long second = createPassenger("anna@example.com");
        postJson("/api/reservations", reservation(flightId, first, 3)).andExpect(status().isCreated());

        postJson("/api/reservations", reservation(flightId, second, 3))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail", containsString("jest już zarezerwowane")));
    }

    @Test
    void rejectsSeatOutsideCapacity() throws Exception {
        long flightId = createFlight("LO281", LocalDateTime.now().plusDays(7), 10);
        long passengerId = createPassenger("jan@example.com");

        postJson("/api/reservations", reservation(flightId, passengerId, 11))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("od 1 do 10")));
    }

    @Test
    void rejectsReservationForDepartedFlight() throws Exception {
        long flightId = createFlight("LO135", LocalDateTime.now().minusDays(1), 10);
        long passengerId = createPassenger("jan@example.com");

        mockMvc.perform(get("/api/flights/{id}", flightId)).andExpect(jsonPath("$.departed").value(true));
        postJson("/api/reservations", reservation(flightId, passengerId, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("już się odbył")));
    }

    @Test
    void returnsNotFoundForMissingResources() throws Exception {
        mockMvc.perform(get("/api/flights/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Lot o identyfikatorze 999 nie istnieje"));
        mockMvc.perform(get("/api/passengers/999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/reservations/999")).andExpect(status().isNotFound());
        long passengerId = createPassenger("jan@example.com");
        postJson("/api/reservations", reservation(999, passengerId, 1)).andExpect(status().isNotFound());
    }

    @Test
    void validatesFlightInput() throws Exception {
        String invalidFlight = """
                {"flightNumber":"123LOT","departureAirport":"Warszawa","arrivalAirport":" warszawa ",
                 "durationMinutes":0,"tripType":"ONE_WAY","departureTime":"2030-01-01T10:00:00","seatCount":10}
                """;
        postJson("/api/flights", invalidFlight)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(
                        containsInAnyOrder("arrivalAirport", "durationMinutes", "flightNumber")));
    }

    @Test
    void validatesPassengerInput() throws Exception {
        postJson("/api/passengers", """
                {"firstName":"","lastName":"Kowalski","email":"to-nie-email","phoneNumber":"abc"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(
                        hasItems("firstName", "email", "phoneNumber")));
    }

    @Test
    void rejectsMalformedJsonAndUnknownEnum() throws Exception {
        postJson("/api/flights", """
                {"flightNumber":"LO1","departureAirport":"A","arrivalAirport":"B","durationMinutes":10,
                 "tripType":"ONE_DIRECTION","departureTime":"2030-01-01T10:00:00","seatCount":10}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsDuplicateFlightNumberAndPassengerEmail() throws Exception {
        createFlight("LO281", LocalDateTime.now().plusDays(1), 10);
        postJson("/api/flights", flight("LO281", LocalDateTime.now().plusDays(2), 10))
                .andExpect(status().isConflict());

        createPassenger("jan@example.com");
        postJson("/api/passengers", passenger("JAN@example.com")).andExpect(status().isConflict());
    }

    @Test
    void deletingFlightOrPassengerRemovesTheirReservations() throws Exception {
        long flightId = createFlight("LO281", LocalDateTime.now().plusDays(7), 10);
        long otherFlightId = createFlight("LO282", LocalDateTime.now().plusDays(8), 10);
        long passengerId = createPassenger("jan@example.com");
        postJson("/api/reservations", reservation(flightId, passengerId, 1)).andExpect(status().isCreated());
        postJson("/api/reservations", reservation(otherFlightId, passengerId, 1)).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/flights/{id}", flightId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reservations")).andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/passengers/{id}", passengerId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reservations")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/flights")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void updatesFlightAndPassenger() throws Exception {
        long flightId = createFlight("LO281", LocalDateTime.now().plusDays(7), 10);
        long passengerId = createPassenger("jan@example.com");

        putJson("/api/flights/" + flightId, flight("LO999", LocalDateTime.now().plusDays(9), 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flightNumber").value("LO999"))
                .andExpect(jsonPath("$.seatCount").value(20));
        putJson("/api/passengers/" + passengerId, """
                {"firstName":"Janusz","lastName":"Kowalski","email":"janusz@example.com","phoneNumber":"600100200"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Janusz"))
                .andExpect(jsonPath("$.email").value("janusz@example.com"));
    }

    private long createFlight(String flightNumber, LocalDateTime departureTime, int seatCount) throws Exception {
        String json = postJson("/api/flights", flight(flightNumber, departureTime, seatCount))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private long createPassenger(String email) throws Exception {
        String json = postJson("/api/passengers", passenger(email))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String url, String body) throws Exception {
        return mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String flight(String flightNumber, LocalDateTime departureTime, int seatCount) {
        return """
                {"flightNumber":"%s","departureAirport":"Warszawa (WAW)","arrivalAirport":"Londyn (LHR)",
                 "durationMinutes":155,"tripType":"ROUND_TRIP","departureTime":"%s","seatCount":%d}
                """.formatted(flightNumber, departureTime.truncatedTo(ChronoUnit.MINUTES), seatCount);
    }

    private static String passenger(String email) {
        return """
                {"firstName":"Jan","lastName":"Kowalski","email":"%s","phoneNumber":"+48 600 100 200"}
                """.formatted(email);
    }

    private static String reservation(long flightId, long passengerId, int seatNumber) {
        return """
                {"flightId":%d,"passengerId":%d,"seatNumber":%d}
                """.formatted(flightId, passengerId, seatNumber);
    }
}
