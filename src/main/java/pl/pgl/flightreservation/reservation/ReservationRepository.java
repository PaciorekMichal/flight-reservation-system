package pl.pgl.flightreservation.reservation;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    record FlightSeat(Long flightId, Integer seatNumber) {
    }

    @Query("select r from Reservation r join fetch r.flight join fetch r.passenger order by r.createdAt, r.id")
    List<Reservation> findAllWithDetails();

    @Query("select r from Reservation r join fetch r.flight join fetch r.passenger where r.id = :id")
    Optional<Reservation> findByIdWithDetails(@Param("id") Long id);

    @Query("select r.seatNumber from Reservation r where r.flight.id = :flightId order by r.seatNumber")
    List<Integer> findSeatNumbersByFlightId(@Param("flightId") Long flightId);

    @Query("""
            select new pl.pgl.flightreservation.reservation.ReservationRepository$FlightSeat(r.flight.id, r.seatNumber)
            from Reservation r where r.flight.id in :flightIds order by r.seatNumber
            """)
    List<FlightSeat> findFlightSeats(@Param("flightIds") Collection<Long> flightIds);

    /** Zarezerwowane miejsca dla wielu lotów naraz (jedno zapytanie zamiast N). */
    default Map<Long, List<Integer>> findReservedSeatsByFlightIds(Collection<Long> flightIds) {
        if (flightIds.isEmpty()) {
            return Map.of();
        }
        return findFlightSeats(flightIds).stream()
                .collect(Collectors.groupingBy(FlightSeat::flightId,
                        Collectors.mapping(FlightSeat::seatNumber, Collectors.toList())));
    }

    boolean existsByFlightIdAndSeatNumber(Long flightId, int seatNumber);

    boolean existsByFlightIdAndSeatNumberAndIdNot(Long flightId, int seatNumber, Long id);

    boolean existsByReservationNumber(String reservationNumber);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Reservation r where r.flight.id = :flightId")
    int deleteAllByFlightId(@Param("flightId") Long flightId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Reservation r where r.passenger.id = :passengerId")
    int deleteAllByPassengerId(@Param("passengerId") Long passengerId);
}
