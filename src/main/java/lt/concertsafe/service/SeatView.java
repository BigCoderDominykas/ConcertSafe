package lt.concertsafe.service;

import lt.concertsafe.domain.Seat;
import lt.concertsafe.domain.SeatStatus;

/** One row of the seat list returned by GET /concerts/{id}/seats. */
public record SeatView(String seatId, SeatStatus status) {

	public static SeatView from(Seat seat) {
		return new SeatView(seat.getLabel(), seat.getStatus());
	}

}
