package lt.concertsafe.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import lt.concertsafe.domain.Concert;

public interface ConcertRepository extends JpaRepository<Concert, String> {

	/** True only if the concert exists AND belongs to the given tenant. */
	boolean existsByIdAndTenantId(String id, String tenantId);

}
