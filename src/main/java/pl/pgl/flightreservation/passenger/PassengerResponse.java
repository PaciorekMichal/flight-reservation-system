package pl.pgl.flightreservation.passenger;

public record PassengerResponse(Long id, String firstName, String lastName, String email, String phoneNumber) {

    static PassengerResponse from(Passenger passenger) {
        return new PassengerResponse(
                passenger.getId(),
                passenger.getFirstName(),
                passenger.getLastName(),
                passenger.getEmail(),
                passenger.getPhoneNumber());
    }
}
