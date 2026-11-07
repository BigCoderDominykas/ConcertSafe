package lt.concertsafe.service;

/** The concert, seat or reservation does not exist in the caller's tenant. Mapped to HTTP 404. */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String message) {
		super(message);
	}

}
