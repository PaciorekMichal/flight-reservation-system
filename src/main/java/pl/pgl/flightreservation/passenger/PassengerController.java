package pl.pgl.flightreservation.passenger;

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
@RequestMapping("/api/passengers")
@Tag(name = "Pasażerowie")
public class PassengerController {

    private final PassengerService passengerService;

    public PassengerController(PassengerService passengerService) {
        this.passengerService = passengerService;
    }

    @GetMapping
    @Operation(summary = "Lista pasażerów")
    public List<PassengerResponse> findAll() {
        return passengerService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Dane pasażera")
    public PassengerResponse findById(@PathVariable Long id) {
        return passengerService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Dodanie pasażera")
    public ResponseEntity<PassengerResponse> create(@Valid @RequestBody PassengerRequest request) {
        PassengerResponse created = passengerService.create(request);
        return ResponseEntity.created(URI.create("/api/passengers/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modyfikacja danych pasażera")
    public PassengerResponse update(@PathVariable Long id, @Valid @RequestBody PassengerRequest request) {
        return passengerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Usunięcie pasażera wraz z jego rezerwacjami")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        passengerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
