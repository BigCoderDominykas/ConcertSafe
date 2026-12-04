package lt.concertsafe.security;

/** Wrong username or password. Mapped to HTTP 401. */
public class LoginFailedException extends RuntimeException {

	public LoginFailedException(String message) {
		super(message);
	}

}
