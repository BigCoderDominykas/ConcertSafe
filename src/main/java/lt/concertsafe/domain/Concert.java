package lt.concertsafe.domain;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A concert owned by one tenant (organizer). Concerts are created by the seed data, not by the API. */
@Entity
@Table(name = "concerts")
public class Concert {

	@Id
	private String id;

	private String tenantId;

	private String name;

	private Instant startsAt;

	protected Concert() {
		// required by JPA
	}

	public String getId() {
		return id;
	}

	public String getTenantId() {
		return tenantId;
	}

	public String getName() {
		return name;
	}

	public Instant getStartsAt() {
		return startsAt;
	}

}
