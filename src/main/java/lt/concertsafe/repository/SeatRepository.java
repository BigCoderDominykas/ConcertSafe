package lt.concertsafe.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import lt.concertsafe.domain.Seat;

public interface SeatRepository extends JpaRepository<Seat, Long> {

	List<Seat> findByTenantIdAndConcertIdOrderById(String tenantId, String concertId);

	/**
	 * Loads the requested seats and locks their rows (SELECT ... FOR UPDATE) until the transaction ends.
	 * Another transaction asking for the same rows waits here, then sees the updated status.
	 * ORDER BY id makes every transaction lock rows in the same order, which prevents deadlocks
	 * when two requests share some seats (e.g. [A4, A5] and [A5, A6]).
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT s FROM Seat s
			WHERE s.tenantId = :tenantId
			  AND s.concertId = :concertId
			  AND s.label IN :labels
			ORDER BY s.id
			""")
	List<Seat> findAndLockSeats(@Param("tenantId") String tenantId, @Param("concertId") String concertId,
			@Param("labels") List<String> labels);

}
