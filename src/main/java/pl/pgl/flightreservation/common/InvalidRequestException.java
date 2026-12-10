package pl.pgl.flightreservation.common;

/** Żądanie jest poprawne składniowo, ale narusza regułę biznesową, np. miejsce spoza zakresu (HTTP 400). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
