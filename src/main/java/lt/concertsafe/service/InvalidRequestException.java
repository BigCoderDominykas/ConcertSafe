package lt.concertsafe.service;

/** The request breaks a basic input rule, e.g. the same seat listed twice. Mapped to HTTP 400. */
public class InvalidRequestException extends RuntimeException {

	public InvalidRequestException(String message) {
		super(message);
	}

}
