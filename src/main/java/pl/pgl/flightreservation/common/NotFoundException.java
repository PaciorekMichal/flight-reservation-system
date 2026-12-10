package pl.pgl.flightreservation.common;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource, Object id) {
        super("%s o identyfikatorze %s nie istnieje".formatted(resource, id));
    }
}
