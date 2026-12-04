package lt.concertsafe.service;

import java.util.List;

import lt.concertsafe.domain.Reservation;
import lt.concertsafe.domain.ReservationStatus;

/** What the API returns after reserving or cancelling. */
public record ReservationResult(Long reservationId, ReservationStatus status, String customerId, List<String> seatIds) {

	public static ReservationResult from(Reservation reservation) {
		return new ReservationResult(reservation.getId(), reservation.getStatus(), reservation.getCustomerId(),
				reservation.getSeatLabels());
	}

}
