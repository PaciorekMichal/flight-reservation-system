package pl.pgl.flightreservation.common;

/** Zasób o podanym identyfikatorze nie istnieje (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource, Object id) {
        super("%s o identyfikatorze %s nie istnieje".formatted(resource, id));
    }
}
