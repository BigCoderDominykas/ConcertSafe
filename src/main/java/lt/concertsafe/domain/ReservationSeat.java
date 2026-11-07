package lt.concertsafe.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Link between a reservation and one of its seats.
 * "active" becomes false when the reservation is cancelled, so the history is kept
 * while the database unique index only counts active links.
 */
@Entity
@Table(name = "reservation_seats")
public class ReservationSeat {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne
	@JoinColumn(name = "reservation_id")
	private Reservation reservation;

	@ManyToOne
	@JoinColumn(name = "seat_id")
	private Seat seat;

	private boolean active;

	protected ReservationSeat() {
		// required by JPA
	}

	ReservationSeat(Reservation reservation, Seat seat) {
		this.reservation = reservation;
		this.seat = seat;
		this.active = true;
	}

	void deactivate() {
		active = false;
	}

	public Seat getSeat() {
		return seat;
	}

	public boolean isActive() {
		return active;
	}

}
