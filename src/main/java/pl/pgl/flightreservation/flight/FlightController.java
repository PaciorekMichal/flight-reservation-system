package pl.pgl.flightreservation.flight;

import java.net.URI;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flights")
@Tag(name = "Loty")
public class FlightController {

    private final FlightService flightService;

    public FlightController(FlightService flightService) {
        this.flightService = flightService;
    }

    @GetMapping
    @Operation(summary = "Lista lotów posortowana po dacie wylotu")
    public List<FlightResponse> findAll() {
        return flightService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Szczegóły lotu")
    public FlightResponse findById(@PathVariable Long id) {
        return flightService.findById(id);
    }

    @GetMapping("/{id}/available-seats")
    @Operation(summary = "Numery wolnych miejsc w locie")
    public List<Integer> findAvailableSeats(@PathVariable Long id) {
        return flightService.findAvailableSeats(id);
    }

    @PostMapping
    @Operation(summary = "Dodanie lotu")
    public ResponseEntity<FlightResponse> create(@Valid @RequestBody FlightRequest request) {
        FlightResponse created = flightService.create(request);
        return ResponseEntity.created(URI.create("/api/flights/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modyfikacja lotu")
    public FlightResponse update(@PathVariable Long id, @Valid @RequestBody FlightRequest request) {
        return flightService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Usunięcie lotu wraz z jego rezerwacjami")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        flightService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
