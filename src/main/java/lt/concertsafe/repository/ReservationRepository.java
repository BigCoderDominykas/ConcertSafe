package lt.concertsafe.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;
import lt.concertsafe.domain.Reservation;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

	/** Finds a reservation only inside the given tenant, locking it so two cancels cannot overlap. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Reservation> findByIdAndTenantId(Long id, String tenantId);

	List<Reservation> findByTenantIdOrderById(String tenantId);

}
