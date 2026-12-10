package pl.pgl.flightreservation.reservation;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/** Generuje numery rezerwacji w formacie PGL-XXXXXXXX (bez łatwych do pomylenia znaków 0/O, 1/I). */
@Component
public class ReservationNumberGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder number = new StringBuilder("PGL-");
        for (int i = 0; i < LENGTH; i++) {
            number.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return number.toString();
    }
}
