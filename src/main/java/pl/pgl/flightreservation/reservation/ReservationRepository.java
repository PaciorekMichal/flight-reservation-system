package pl.pgl.flightreservation.reservation;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("select r from Reservation r join fetch r.flight join fetch r.passenger order by r.createdAt, r.id")
    List<Reservation> findAllWithDetails();

    @Query("select r from Reservation r join fetch r.flight join fetch r.passenger where r.id = :id")
    Optional<Reservation> findByIdWithDetails(@Param("id") Long id);

    @Query("select r.seatNumber from Reservation r where r.flight.id = :flightId order by r.seatNumber")
    List<Integer> findSeatNumbersByFlightId(@Param("flightId") Long flightId);

    List<Reservation> findByFlightIdInOrderBySeatNumber(Collection<Long> flightIds);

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
