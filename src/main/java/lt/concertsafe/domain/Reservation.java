package lt.concertsafe.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/** A customer's reservation of one or more seats of one concert. */
@Entity
@Table(name = "reservations")
public class Reservation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String tenantId;

	private String concertId;

	private String customerId;

	@Enumerated(EnumType.STRING)
	private ReservationStatus status;

	private Instant createdAt;

	// CascadeType.ALL: saving the reservation also saves its seat links.
	@OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL)
	private List<ReservationSeat> seats = new ArrayList<>();

	protected Reservation() {
		// required by JPA
	}

	public Reservation(String tenantId, String concertId, String customerId, List<Seat> reservedSeats) {
		this.tenantId = tenantId;
		this.concertId = concertId;
		this.customerId = customerId;
		this.status = ReservationStatus.RESERVED;
		this.createdAt = Instant.now();
		for (Seat seat : reservedSeats) {
			seats.add(new ReservationSeat(this, seat));
		}
	}

	/** Cancels the reservation and frees all of its seats. */
	public void cancel() {
		if (status == ReservationStatus.CANCELLED) {
			throw new IllegalStateException("Reservation " + id + " is already cancelled.");
		}
		status = ReservationStatus.CANCELLED;
		for (ReservationSeat link : seats) {
			link.deactivate();
			link.getSeat().release();
		}
	}

	public List<String> getSeatLabels() {
		List<String> labels = new ArrayList<>();
		for (ReservationSeat link : seats) {
			labels.add(link.getSeat().getLabel());
		}
		return labels;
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

	public String getCustomerId() {
		return customerId;
	}

	public ReservationStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
