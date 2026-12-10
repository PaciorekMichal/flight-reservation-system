package pl.pgl.flightreservation.common;

/** Operacja jest sprzeczna z bieżącym stanem danych, np. zajęte miejsce (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
