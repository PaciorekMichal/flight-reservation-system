package pl.pgl.flightreservation.notification;

import pl.pgl.flightreservation.reservation.ReservationCreatedEvent;

public interface NotificationService {

    void sendReservationConfirmation(ReservationCreatedEvent reservation);
}
