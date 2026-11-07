package lt.concertsafe.service;

/** A requested seat is already taken (or the reservation is already cancelled). Mapped to HTTP 409. */
public class SeatConflictException extends RuntimeException {

	public SeatConflictException(String message) {
		super(message);
	}

}
