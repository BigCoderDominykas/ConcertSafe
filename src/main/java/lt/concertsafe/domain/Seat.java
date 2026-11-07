package lt.concertsafe.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One seat of a concert, e.g. "A1". Its status says whether it can still be reserved. */
@Entity
@Table(name = "seats")
public class Seat {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String tenantId;

	private String concertId;

	private String label;

	@Enumerated(EnumType.STRING)
	private SeatStatus status;

	protected Seat() {
		// required by JPA
	}

	public boolean isAvailable() {
		return status == SeatStatus.AVAILABLE;
	}

	public void reserve() {
		if (!isAvailable()) {
			throw new IllegalStateException("Seat " + label + " is already reserved.");
		}
		status = SeatStatus.RESERVED;
	}

	public void release() {
		status = SeatStatus.AVAILABLE;
	}

	public Long getId() {
		return id;
	}

	public String getTenantId() {
		return tenantId;
	}

	public String getConcertId() {
		return concertId;
	}

	public String getLabel() {
		return label;
	}

	public SeatStatus getStatus() {
		return status;
	}

}
